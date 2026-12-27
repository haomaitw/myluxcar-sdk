package app.myluxcar.tools;

import app.myluxcar.render.ManifestCheck;
import app.myluxcar.render.Problem;
import app.myluxcar.sdk.Spec;

import java.io.File;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Enumeration;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/** 檢查編譯好的 APK：與清單檔一致、權限、目標版本、動態載入。只看檔案，不執行內容。 */
final class ApkCheck {
    static boolean run(File project, File apk) throws Exception {
        List<Problem> p = new ArrayList<>();
        String w = "APK";
        File mf = new File(project, "assets/" + Spec.MANIFEST_ASSET);
        if (!mf.isFile()) mf = new File(project, "src/main/assets/" + Spec.MANIFEST_ASSET);
        String want = Mlc.read(mf);
        ManifestCheck m = ManifestCheck.parse(want, p);
        try (ZipFile z = new ZipFile(apk)) {
            ZipEntry e = z.getEntry("assets/" + Spec.MANIFEST_ASSET);
            if (e == null) AndroidManifestCheck.err(p, w, "缺少 assets/" + Spec.MANIFEST_ASSET);
            else if (!new String(bytes(z, e), StandardCharsets.UTF_8).equals(want)) AndroidManifestCheck.err(p, w, "APK 內的清單檔與專案不同");
            boolean lib = false, arm = false;
            for (Enumeration<? extends ZipEntry> en = z.entries(); en.hasMoreElements(); ) {
                ZipEntry x = en.nextElement(); String n = x.getName();
                if (n.startsWith("lib/")) { lib = true; arm |= n.startsWith("lib/arm64-v8a/"); }
                if (n.startsWith("assets/") && n.matches(".*\\.(dex|jar|apk|sh|so)")) AndroidManifestCheck.err(p, w, "不可內含可執行檔 " + n);
                if (!n.matches("classes[0-9]*\\.dex")) continue;
                String dex = new String(bytes(z, x), StandardCharsets.ISO_8859_1);
                for (String s : new String[]{"Ldalvik/system/DexClassLoader;", "Ldalvik/system/InMemoryDexClassLoader;", "Ldalvik/system/PathClassLoader;"}) if (dex.contains(s)) AndroidManifestCheck.err(p, w, "不可在執行時載入程式（" + s + "）");
                if (dex.contains("Ljava/lang/ProcessBuilder;") || (dex.contains("Ljava/lang/Runtime;") && dex.contains("exec"))) AndroidManifestCheck.warn(p, w, "含有執行外部指令的程式，送審時必須說明");
            }
            if (lib && !arm) AndroidManifestCheck.err(p, w, "原生程式庫必須包含 arm64-v8a");
        }
        String b = aapt(apk);
        if (b == null) AndroidManifestCheck.err(p, w, "找不到 aapt2，請設定 AAPT2 或 ANDROID_HOME");
        else {
            String pkg = one(b, "package: name='([^']+)'"), target = one(b, "targetSdkVersion:'([0-9]+)'");
            if (!String.valueOf(m.pkg).equals(pkg)) AndroidManifestCheck.err(p, w, "套件名稱是 " + pkg + "，與清單檔不同");
            if (target == null || Integer.parseInt(target) < 33) AndroidManifestCheck.err(p, w, "targetSdkVersion 必須是 33 以上");
            if (b.contains("application-debuggable")) AndroidManifestCheck.warn(p, w, "這是可除錯版本，送審請提供正式版本");
            List<String> perms = new ArrayList<>();
            Matcher q = Pattern.compile("uses-permission(?:-sdk-23)?: name='([^']+)'").matcher(b);
            while (q.find()) perms.add(q.group(1));
            AndroidManifestCheck.permissions(perms, m, p);
            String x = run(tool("aapt2"), "dump", "xmltree", "--file", "AndroidManifest.xml", apk.getPath());
            if (x == null) AndroidManifestCheck.err(p, w, "無法讀取 APK 內的 AndroidManifest");
            else tree(x, m, p);
            if (m.activity != null) {                                         // 車機以 App 主畫面開啟，兩者必須是同一個
                String main = one(b, "launchable-activity: name='([^']+)'"), act = m.activity.startsWith(".") ? m.pkg + m.activity : m.activity;
                if (!act.equals(main)) AndroidManifestCheck.err(p, w, "app.activity 必須是 App 的主畫面（MAIN／LAUNCHER），目前是 " + main);
            }
        }
        for (Problem x : p) System.out.println(x);
        boolean ok = !Problem.anyError(p);
        System.out.println(apk.getName() + "：" + (ok ? "通過" : "未通過") + "（" + apk.length() / 1024 + " KB）");
        return ok;
    }
    /** 讀編譯後的 AndroidManifest：程式庫合併進來的宣告只有在這裡才看得到。 */
    private static void tree(String x, ManifestCheck m, List<Problem> p) {
        String tag = "", svc = "", want = m.service == null ? null : m.service.startsWith(".") ? m.pkg + m.service : m.service;
        boolean widget = false;
        Pattern el = Pattern.compile("^\\s*E: ([\\w-]+)"), nm = Pattern.compile("^\\s*A: \\S*:name\\(0x01010003\\)=\"([^\"]*)\"");
        for (String l : x.split("\n")) {
            Matcher e = el.matcher(l);
            if (e.find()) { tag = e.group(1); if (tag.matches("activity|activity-alias|receiver|provider|service")) svc = ""; continue; }
            Matcher n = nm.matcher(l); if (!n.find()) continue;
            String v = n.group(1);
            if (tag.equals("service")) svc = v.startsWith(".") ? m.pkg + v : v.contains(".") ? v : m.pkg + "." + v;
            else if (tag.equals("action") && svc.equals(want) && v.equals(AndroidManifestCheck.ACTION_WIDGET)) widget = true;
            else for (String t : AndroidManifestCheck.DEFINES) if (t.equals(tag)) AndroidManifestCheck.defines(tag, v, p);
        }
        if (want != null && !widget) AndroidManifestCheck.err(p, "APK", "widgetService 必須在 intent-filter 宣告 " + AndroidManifestCheck.ACTION_WIDGET);
    }
    private static byte[] bytes(ZipFile z, ZipEntry e) throws Exception { try (InputStream i = z.getInputStream(e)) { return i.readAllBytes(); } }
    private static String one(String s, String re) { Matcher m = Pattern.compile(re).matcher(s); return m.find() ? m.group(1) : null; }
    /** 送審必須是正式版本，並以開發者自己的金鑰簽署。 */
    static boolean release(File apk) throws Exception {
        String b = aapt(apk), c = run(tool("apksigner"), "verify", "--print-certs", apk.getPath()), e = null;
        if (b == null || b.contains("application-debuggable")) e = "這是可除錯版本，請提供正式版本";
        else if (c == null) e = "簽章無效";
        else if (Pattern.compile("CN=[^,\\n]*Debug").matcher(c).find()) e = "這是測試簽章，請使用自己的金鑰（見開發指引「正式簽章」）";
        else if (cert(apk) == null) e = "必須只有一個簽署者";
        if (e != null) System.out.println("錯誤  APK：" + e);
        return e == null;
    }
    static long version(File apk) throws Exception { return Long.parseLong(one(aapt(apk), "versionCode='([0-9]+)'")); }
    /** 簽署憑證的 SHA-256；多個簽署者時為 null。 */
    static String cert(File apk) throws Exception {
        Matcher m = Pattern.compile("certificate SHA-256 digest: ([0-9a-f]{64})").matcher(String.valueOf(run(tool("apksigner"), "verify", "--print-certs", apk.getPath())));
        java.util.Set<String> s = new java.util.HashSet<>(); while (m.find()) s.add(m.group(1));
        return s.size() == 1 ? s.iterator().next() : null;
    }
    private static String tool(String n) {
        String h = System.getenv("ANDROID_HOME"), r = null;
        if (h != null) { File[] v = new File(h, "build-tools").listFiles(); if (v != null) { java.util.Arrays.sort(v); for (File x : v) if (new File(x, n).canExecute()) r = new File(x, n).getPath(); } }
        return r;
    }
    private static String aapt(File apk) throws Exception { String a = System.getenv("AAPT2"); return run(a != null ? a : tool("aapt2"), "dump", "badging", apk.getPath()); }
    private static String run(String... c) throws Exception {
        if (c[0] == null) return null;
        Process q = new ProcessBuilder(c).redirectErrorStream(true).start();
        String s = new String(q.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
        return q.waitFor() == 0 ? s : null;
    }
}
