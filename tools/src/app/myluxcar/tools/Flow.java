package app.myluxcar.tools;

import app.myluxcar.render.ManifestCheck;
import app.myluxcar.render.Problem;
import app.myluxcar.render.Terms;
import app.myluxcar.sdk.Json;
import app.myluxcar.sdk.Spec;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.InputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/** 開發流程：建立專案、比較更新、產生送審檔。全部只在本機執行，不連線。 */
final class Flow {
    private Flow() {}

    private static boolean fail(String s) { System.out.println("錯誤  " + s); return false; }

    // ---------- 建立專案 ----------
    static boolean create(File dir, String pkg, String name, String surface) throws Exception {
        if (dir.exists()) return fail(dir + " 已存在，請換一個資料夾名稱");
        boolean cluster = surface.equals("cluster");
        if (!cluster && !surface.equals("center")) return fail("位置必須是 center（中控）或 cluster（儀表）");
        if (name.matches(".*[\"<>&\\\\'\\p{Cntrl}].*")) return fail("名稱不可包含引號、< > & 或反斜線");
        String[][] v = {{"{{PKG}}", pkg}, {"{{NAME}}", name}, {"{{SURFACE}}", surface}, {"{{SIZES}}", cluster ? "\"c1x3\", \"c2x3\"" : "\"1x1\", \"2x1\""}, {"{{TAP}}", cluster ? "none" : "open"}};
        String json = fill("myluxcar.json", v);
        List<Problem> p = new ArrayList<>();
        ManifestCheck.parse(json, p);                                          // 名稱或套件不合規則時，什麼都不建立
        if (Problem.anyError(p)) { p.forEach(System.out::println); return false; }
        String src = "src/" + pkg.replace('.', '/') + "/";
        write(dir, "assets/" + Spec.MANIFEST_ASSET, json);
        write(dir, "AndroidManifest.xml", fill("AndroidManifest.xml", v)); write(dir, "PreviewMain.java", fill("PreviewMain.java", v)); write(dir, "res/drawable/ic_app.xml", fill("ic_app.xml", v));
        for (String n : new String[]{"MainContent.java", "Widgets.java", "MainActivity.java"}) write(dir, src + n, fill("src/" + n, v));
        System.out.println("已建立 " + dir + "\n下一步：./build-app.sh " + dir);
        return true;
    }
    private static String fill(String n, String[][] v) throws Exception {
        try (InputStream i = Flow.class.getResourceAsStream("/template/" + n)) { String s = new String(i.readAllBytes(), StandardCharsets.UTF_8); for (String[] r : v) s = s.replace(r[0], r[1]); return s; }
    }
    private static void write(File dir, String n, String s) throws Exception { Path f = new File(dir, n).toPath(); Files.createDirectories(f.getParent()); Files.write(f, s.getBytes(StandardCharsets.UTF_8)); }

    // ---------- 更新前後比較 ----------
    static boolean diff(File old, File now) throws Exception {
        String a = manifest(old), b = manifest(now);
        List<Problem> p = new ArrayList<>(); ManifestCheck x = ManifestCheck.parse(a, p), y = ManifestCheck.parse(b, p);
        if (Problem.anyError(p)) { p.forEach(System.out::println); return false; }
        if (!x.pkg.equals(y.pkg)) return fail("套件名稱不同，會視為另一個 App");
        Set<String> add = Terms.of(b); add.removeAll(Terms.of(a));
        for (String s : add) { String[] f = s.split("/", 4); System.out.println("新增  " + (f[0].equals("host") ? "連線網站 " + f[1] : "資料 " + f[1] + (f[2].equals("true") ? "（傳出車機）" : "") + "：" + f[3])); }
        for (ManifestCheck.Widget w : x.widgets) {
            ManifestCheck.Widget n = null; for (ManifestCheck.Widget k : y.widgets) if (k.id.equals(w.id)) n = k;
            if (n == null) System.out.println("提醒  移除了小工具「" + w.title + "」，使用者已放置的卡片會顯示「暫時無法更新」");
            else if (!n.sizes.containsAll(w.sizes)) System.out.println("提醒  「" + w.title + "」減少了尺寸，使用該尺寸的卡片會顯示「暫時無法更新」");
        }
        System.out.println(add.isEmpty() ? "使用者不需要重新同意" : "使用者更新後必須重新同意，同意前小工具不會更新");
        return true;
    }
    private static String manifest(File f) throws Exception {
        if (f.isFile()) return Mlc.read(f);
        for (String n : new String[]{"assets/", "src/main/assets/"}) { File x = new File(f, n + Spec.MANIFEST_ASSET); if (x.isFile()) return Mlc.read(x); }
        throw new java.io.FileNotFoundException(f + " 沒有清單檔");
    }

    // ---------- 產生送審檔 ----------
    static boolean submit(File dir, File apk) throws Exception {
        File notes = new File(dir, "release-notes.txt");
        if (!notes.isFile()) return fail("缺少 " + notes + "，請以一到四行說明這一版的內容");
        List<String> lines = Files.readAllLines(notes.toPath()).stream().filter(s -> !s.trim().isEmpty()).collect(Collectors.toList());
        if (lines.isEmpty() || lines.size() > 4) return fail("release-notes.txt 必須是一到四行");
        PrintStream out = System.out; ByteArrayOutputStream log = new ByteArrayOutputStream(); boolean ok;
        System.setOut(new PrintStream(log, true, "UTF-8"));
        try { ok = Mlc.check(dir.getPath()); ok &= ApkCheck.run(dir, apk); ok &= ApkCheck.release(apk); } finally { System.setOut(out); }
        System.out.print(log.toString("UTF-8"));
        if (!ok) return fail("檢查未通過，沒有產生送審檔");

        String json = manifest(dir); ManifestCheck m = ManifestCheck.parse(json, new ArrayList<>()); byte[] bin = Files.readAllBytes(apk.toPath());
        Map<String, Object> info = new LinkedHashMap<>();
        info.put("package", m.pkg); info.put("version", ApkCheck.version(apk)); info.put("spec", m.spec); info.put("apk", sha(bin)); info.put("manifest", sha(json.getBytes(StandardCharsets.UTF_8))); info.put("cert", ApkCheck.cert(apk));
        File zip = new File(m.pkg + "-" + info.get("version") + "-送審.zip"); Path img = Files.createTempDirectory("mlc");
        int skipped = 0;
        try (ZipOutputStream z = new ZipOutputStream(Files.newOutputStream(zip.toPath()))) {
            add(z, "submission.json", Json.write(info).getBytes(StandardCharsets.UTF_8)); add(z, "app.apk", bin); add(z, "check.txt", log.toByteArray()); add(z, "release-notes.txt", Files.readAllBytes(notes.toPath()));
            System.setOut(new PrintStream(new ByteArrayOutputStream())); try { Mlc.main(new String[]{"render", dir.getPath(), img.toString()}); } finally { System.setOut(out); }
            for (Path f : files(img)) add(z, "preview/" + img.relativize(f), Files.readAllBytes(f));
            for (Path f : files(dir.toPath())) {
                String n = dir.toPath().relativize(f).toString().replace(File.separatorChar, '/');
                if (secret(n) || Files.isSymbolicLink(f)) { System.out.println("略過  " + n); skipped++; } else if (!n.matches("(.*/)?(build|out|\\.git|\\.gradle|\\.idea)/.*") && !n.endsWith(".apk")) add(z, "source/" + n, Files.readAllBytes(f));
            }
        }
        for (Path f : files(img)) Files.delete(f);
        Files.deleteIfExists(img);
        System.out.println("已產生 " + zip + "（" + zip.length() / 1024 + " KB" + (skipped > 0 ? "，略過 " + skipped + " 個可能含金鑰的檔案" : "") + "）\n檔案只存在這台電腦，尚未送出。請依維護者提供的方式交付。");
        return true;
    }
    /** 金鑰與本機設定不可離開開發者的電腦。 */
    static boolean secret(String n) { return n.toLowerCase(java.util.Locale.ROOT).matches("(.*/)?(.*\\.(jks|keystore|ks|bks|p12|pfx|pem|key|der)|local\\.properties|(keystore|signing|secrets?|credentials?)[^/]*|\\.env.*|google-services\\.json|id_[a-z0-9]+)"); }
    private static List<Path> files(Path d) throws Exception { try (Stream<Path> s = Files.walk(d)) { return s.filter(f -> !Files.isDirectory(f)).sorted().collect(Collectors.toList()); } }
    private static void add(ZipOutputStream z, String n, byte[] b) throws Exception { ZipEntry e = new ZipEntry(n); e.setTime(315532800000L); z.putNextEntry(e); z.write(b); z.closeEntry(); }
    private static String sha(byte[] b) throws Exception { StringBuilder s = new StringBuilder(); for (byte x : MessageDigest.getInstance("SHA-256").digest(b)) s.append(String.format("%02x", x)); return s.toString(); }
}
