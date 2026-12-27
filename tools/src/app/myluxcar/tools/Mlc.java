package app.myluxcar.tools;

import app.myluxcar.render.CardRenderer;
import app.myluxcar.render.CardRenderer.State;
import app.myluxcar.render.Content;
import app.myluxcar.render.ManifestCheck;
import app.myluxcar.render.Painter;
import app.myluxcar.render.Problem;
import app.myluxcar.sdk.CarField;
import app.myluxcar.sdk.Json;
import app.myluxcar.sdk.Spec;
import app.myluxcar.sdk.WidgetSize;

import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import javax.imageio.ImageIO;

/** 命令列工具：new、check、render、scene、apk、diff、submit。 */
public final class Mlc {
    /** 一份預覽資料：preview/<小工具>.<尺寸>.<情境>.json，內容為 {"now": epoch 秒, "content": {…}}。 */
    private static final class Fixture { String widget, scenario, file, json; WidgetSize size; long now; Content content; }

    private static final class Project {
        File dir; String manifestText; ManifestCheck m;
        final List<Problem> problems = new ArrayList<>();
        final List<Fixture> fixtures = new ArrayList<>();
        void err(String w, String t) { problems.add(new Problem(Problem.Level.ERROR, w, t)); }
        void warn(String w, String t) { problems.add(new Problem(Problem.Level.WARN, w, t)); }
        ManifestCheck.Widget widget(String id) { if (m != null) for (ManifestCheck.Widget w : m.widgets) if (w.id.equals(id)) return w; return null; }
        File first(String... names) { for (String n : names) { File f = new File(dir, n); if (f.isFile()) return f; } return null; }
    }

    public static void main(String[] a) throws Exception {
        System.setProperty("java.awt.headless", "true");
        if (a.length >= 2 && a[0].equals("check")) System.exit(check(a[1]) ? 0 : 1);
        if (a.length == 3 && a[0].equals("render")) { render(load(new File(a[1])), new File(a[2])); return; }
        if (a.length >= 3 && a[0].equals("scene")) { scene(new File(a[1]), Arrays.asList(a).subList(2, a.length)); return; }
        if (a.length == 3 && a[0].equals("apk")) System.exit(ApkCheck.run(new File(a[1]), new File(a[2])) ? 0 : 1);
        if ((a.length == 4 || a.length == 5) && a[0].equals("new")) System.exit(Flow.create(new File(a[1]), a[2], a[3], a.length == 5 ? a[4] : "center") ? 0 : 1);
        if (a.length == 3 && a[0].equals("diff")) System.exit(Flow.diff(new File(a[1]), new File(a[2])) ? 0 : 1);
        if (a.length == 3 && a[0].equals("submit")) System.exit(Flow.submit(new File(a[1]), new File(a[2])) ? 0 : 1);
        System.out.println("用法：\n  mlc new    <資料夾> <套件名稱> <名稱> [center|cluster]\n  mlc check  <專案資料夾>\n  mlc render <專案資料夾> <輸出資料夾>\n  mlc scene  <輸出資料夾> <專案資料夾>…\n  mlc apk    <專案資料夾> <檔案.apk>\n  mlc diff   <舊專案或清單檔> <新專案或清單檔>\n  mlc submit <專案資料夾> <檔案.apk>");
        System.exit(2);
    }

    static String read(File f) throws Exception { return new String(Files.readAllBytes(f.toPath()), StandardCharsets.UTF_8); }

    private static Project load(File dir) throws Exception {
        Project p = new Project(); p.dir = dir;
        File mf = p.first("assets/" + Spec.MANIFEST_ASSET, "src/main/assets/" + Spec.MANIFEST_ASSET);
        if (mf == null) { p.err("清單檔", "找不到 assets/" + Spec.MANIFEST_ASSET); return p; }
        p.manifestText = read(mf);
        p.m = ManifestCheck.parse(p.manifestText, p.problems);
        File[] fs = new File(dir, "preview").listFiles((d, n) -> n.endsWith(".json"));
        if (fs == null) return p;
        Arrays.sort(fs);
        for (File f : fs) {
            String[] n = f.getName().split("\\.");
            String w = "preview/" + f.getName();
            if (n.length != 4) { p.err(w, "檔名必須是 <小工具>.<尺寸>.<情境>.json"); continue; }
            Fixture x = new Fixture(); x.widget = n[0]; x.size = WidgetSize.of(n[1]); x.scenario = n[2]; x.file = f.getName();
            ManifestCheck.Widget wd = p.widget(x.widget);
            if (wd == null || x.size == null || !wd.sizes.contains(x.size)) { p.err(w, "清單檔沒有這個小工具或尺寸"); continue; }
            try {
                Map<String, Object> o = Json.parseObject(read(f));
                x.now = (Long) o.get("now"); x.json = Json.write(o.get("content"));
            } catch (Exception e) { p.err(w, "格式錯誤：" + e.getMessage()); continue; }
            x.content = Content.parse(x.json, x.size, w, p.problems);
            p.fixtures.add(x);
        }
        return p;
    }

    static boolean check(String path) throws Exception {
        Project p = load(new File(path));
        int cards = 0;
        double minContrast = 99; float minPx = 999;
        if (p.m != null) {
            AndroidManifestCheck.run(p.first("AndroidManifest.xml", "src/main/AndroidManifest.xml"), p.m, p.problems);
            for (ManifestCheck.Widget w : p.m.widgets) for (WidgetSize z : w.sizes) {
                boolean normal = false, noData = false;
                for (Fixture f : p.fixtures) if (f.widget.equals(w.id) && f.size == z) { normal |= f.scenario.equals("normal"); noData |= f.scenario.equals("nodata"); }
                if (!normal) p.err("預覽 " + w.id + " " + z.id, "缺少 normal 情境");
                if (!noData && !p.m.data.isEmpty()) p.err("預覽 " + w.id + " " + z.id, "有申請車輛資料時必須提供 nodata 情境（使用者未同意或讀不到）");
            }
        }
        for (Fixture f : p.fixtures) {
            if (f.content == null) continue;
            for (boolean dark : new boolean[]{true, false}) for (State st : new State[]{State.NORMAL, State.STALE}) {
                BufferedImage im = new BufferedImage(f.size.w, f.size.h, BufferedImage.TYPE_INT_ARGB);
                AwtPainter g = new AwtPainter(im.createGraphics());
                List<String> cut = new ArrayList<>();
                CardRenderer.draw(g, f.size, dark, st, f.content, p.widget(f.widget).title, f.now, cut::add);
                CardRenderer.Colors k = CardRenderer.colors(f.size.cluster, dark);
                String w = "預覽 " + f.file + (dark ? " 深色" : " 淺色") + (st == State.STALE ? " 過期" : "");
                if (dark) for (String c : cut) p.err(w, "「" + c + "」放不下，會被截斷");
                for (AwtPainter.TextOp o : g.texts) {
                    minPx = Math.min(minPx, o.px);
                    double c = AwtPainter.contrast(o.color, k.bg);
                    minContrast = Math.min(minContrast, c);
                    if (o.px < Spec.MIN_TEXT_PX) p.err(w, "「" + o.s + "」字級 " + o.px + " px，低於 " + Spec.MIN_TEXT_PX);
                    if (c < 4.5) p.err(w, String.format("「%s」對比 %.1f:1，低於 4.5:1", o.s, c));
                    if (o.x < 0 || o.x + o.w > f.size.w || o.y > f.size.h - 8 || o.y - o.px * 0.75 < 0) p.err(w, "「" + o.s + "」超出卡片範圍");
                }
                overlap(g.texts, w, p);
                cards++;
            }
        }
        if (cards > 0) for (String n : AwtPainter.fontNotes) p.warn("字型", n);
        int e = 0, wn = 0;
        for (Problem x : p.problems) { System.out.println(x); if (x.level == Problem.Level.ERROR) e++; else wn++; }
        String name = p.m == null || p.m.name == null ? path : p.m.name;
        if (cards > 0) System.out.printf("%s：檢查 %d 張卡片，最小字級 %.0f px，最低對比 %.1f:1%n", name, cards, minPx, minContrast);
        System.out.println(name + "：" + (e == 0 ? "通過" : "未通過") + "（錯誤 " + e + "，提醒 " + wn + "）");
        return e == 0;
    }

    private static void overlap(List<AwtPainter.TextOp> t, String w, Project p) {
        for (int i = 0; i < t.size(); i++) for (int j = i + 1; j < t.size(); j++) {
            AwtPainter.TextOp a = t.get(i), b = t.get(j);
            if (a.x < b.x + b.w - 1 && b.x < a.x + a.w - 1 && a.y - a.px * 0.75f < b.y - 1 && b.y - b.px * 0.75f < a.y - 1) p.err(w, "「" + a.s + "」與「" + b.s + "」重疊");
        }
    }

    // ---------- 出圖 ----------
    private static BufferedImage card(Project p, ManifestCheck.Widget w, WidgetSize z, Content c, long now, boolean dark, State st, int margin) {
        BufferedImage im = new BufferedImage(z.w + margin * 2, z.h + margin * 2, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = im.createGraphics();
        g.setColor(new Color(dark ? 0x0B0E13 : 0xE3E7EC)); g.fillRect(0, 0, im.getWidth(), im.getHeight());
        g.translate(margin, margin);
        CardRenderer.draw(new AwtPainter(g), z, dark, st, c, w.title, now, null);
        return im;
    }

    private static void render(Project p, File out) throws Exception {
        if (p.m == null) { p.problems.forEach(System.out::println); System.exit(1); }
        out.mkdirs();
        StringBuilder b = new StringBuilder("<!DOCTYPE html><html lang=\"zh-Hant\"><meta charset=\"utf-8\"><title>" + esc(p.m.name) + " 預覽</title><style>body{font:16px/1.6 system-ui;margin:32px;background:#11151c;color:#f2f2f5}h2{margin:32px 0 8px;font-size:20px}.r{display:flex;flex-wrap:wrap;gap:16px}figure{margin:0}figcaption{color:#bdbcc5;font-size:14px}img{display:block;border-radius:8px}</style><h1>" + esc(p.m.name) + "</h1>");
        for (ManifestCheck.Widget w : p.m.widgets) for (WidgetSize z : w.sizes) {
            b.append("<h2>").append(esc(w.title)).append("，").append(w.cluster ? "儀表 " : "中控 ").append(z.id).append("</h2><div class=r>");
            Map<String, Object[]> cs = new TreeMap<>();
            Fixture base = null;
            for (Fixture f : p.fixtures) if (f.widget.equals(w.id) && f.size == z && f.content != null) { cs.put("1 " + f.scenario, new Object[]{f, State.NORMAL}); if (f.scenario.equals("normal")) base = f; }
            if (base != null) { cs.put("2 過期", new Object[]{base, State.STALE}); if (!w.cluster) cs.put("3 無法更新", new Object[]{base, State.UNAVAILABLE}); if (w.hideWhenDriving) cs.put("4 行駛中", new Object[]{base, State.PARK_ONLY}); }
            for (Map.Entry<String, Object[]> e : cs.entrySet()) for (boolean dark : new boolean[]{true, false}) {
                Fixture f = (Fixture) e.getValue()[0];
                String label = e.getKey().substring(2), n = w.id + "-" + z.id + "-" + label + (dark ? "-深色" : "-淺色") + ".png";
                ImageIO.write(card(p, w, z, f.content, f.now, dark, (State) e.getValue()[1], 16), "png", new File(out, n));
                b.append("<figure><img src=\"").append(n).append("\"><figcaption>").append(label).append(dark ? "，深色" : "，淺色").append("</figcaption></figure>");
            }
            b.append("</div>");
            if (w.cluster) b.append("<p>逾時或出錯時，儀表小工具自動收掉，不顯示卡片。</p>");
        }
        Files.write(new File(out, "index.html").toPath(), b.toString().getBytes(StandardCharsets.UTF_8));
        System.out.println("已輸出 " + new File(out, "index.html"));
    }
    private static String esc(String s) { return s.replace("&", "&amp;").replace("<", "&lt;"); }

    // ---------- 情境圖：放進中控格位與儀表自訂版面（示意，不是實車畫面） ----------
    private static void scene(File out, List<String> dirs) throws Exception {
        out.mkdirs();
        List<Object[]> center = new ArrayList<>(), cluster = new ArrayList<>();
        for (String d : dirs) {
            Project p = load(new File(d));
            if (Problem.anyError(p.problems)) { p.problems.forEach(System.out::println); System.exit(1); }
            for (Fixture f : p.fixtures) if (f.scenario.equals("normal")) (f.size.cluster ? cluster : center).add(new Object[]{p, f});
        }
        for (boolean dark : new boolean[]{true, false}) {
            if (!center.isEmpty()) ImageIO.write(centerScene(center, dark), "png", new File(out, "情境-中控" + (dark ? "-深色" : "-淺色") + ".png"));
            if (!cluster.isEmpty()) ImageIO.write(clusterScene(cluster, dark), "png", new File(out, "情境-儀表" + (dark ? "-深色" : "-淺色") + ".png"));
        }
        System.out.println("已輸出 " + out);
    }

    private static void put(Graphics2D g, Object[] it, double x, double y, boolean dark) {
        Project p = (Project) it[0]; Fixture f = (Fixture) it[1];
        AffineTransform t = g.getTransform(); g.translate(x, y);
        CardRenderer.draw(new AwtPainter(g), f.size, dark, State.NORMAL, f.content, p.widget(f.widget).title, f.now, null);
        g.setTransform(t);
    }
    private static void blank(Graphics2D g, float x, float y, float w, float h, boolean cluster, boolean dark, String label) {
        AwtPainter q = new AwtPainter(g); CardRenderer.Colors k = CardRenderer.colors(cluster, dark);
        q.fillRound(x, y, x + w, y + h, 30, k.bg);
        if (k.border != 0) q.strokeRound(x + 0.75f, y + 0.75f, x + w - 0.75f, y + h - 0.75f, 29.25f, 1.5f, k.border);
        q.text(label, x + 26, y + 50, Painter.Face.REGULAR, 28, (k.sub & 0xFFFFFF) | 0x66000000);
    }

    private static BufferedImage centerScene(List<Object[]> items, boolean dark) {
        boolean[][] used = new boolean[4][5];
        List<int[]> pos = new ArrayList<>();
        List<Object[]> placed = new ArrayList<>();
        items.sort((a, b) -> ((Fixture) b[1]).size.w * ((Fixture) b[1]).size.h - ((Fixture) a[1]).size.w * ((Fixture) a[1]).size.h);
        for (Object[] it : items) {
            WidgetSize z = ((Fixture) it[1]).size; int w = (z.w + 20) / 204, h = (z.h + 20) / 204;
            find:
            for (int r = 0; r + h <= 4; r++) for (int c = 0; c + w <= 5; c++) {
                boolean ok = true;
                for (int y = r; y < r + h; y++) for (int x = c; x < c + w; x++) ok &= !used[y][x];
                if (!ok) continue;
                for (int y = r; y < r + h; y++) for (int x = c; x < c + w; x++) used[y][x] = true;
                pos.add(new int[]{c, r}); placed.add(it); break find;
            }
        }
        BufferedImage im = new BufferedImage(1080, 876, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = im.createGraphics();
        g.setPaint(dark ? new GradientPaint(0, 0, new Color(0x0B0E13), 0, 876, new Color(0x05070B)) : new GradientPaint(0, 0, new Color(0xE5E9EE), 0, 876, new Color(0xE0E5EB)));
        g.fillRect(0, 0, 1080, 876);
        for (int r = 0; r < 4; r++) for (int c = 0; c < 5; c++) if (!used[r][c]) blank(g, 40 + c * 204, 40 + r * 204, 184, 184, false, dark, "原有項目");
        for (int i = 0; i < placed.size(); i++) put(g, placed.get(i), 40 + pos.get(i)[0] * 204, 40 + pos.get(i)[1] * 204, dark);
        return im;
    }

    /** 儀表標準 1.0 只允許同時一個第三方小工具，這裡在同一張圖裡只放一個；只放第一個可用的寬卡示意。 */
    private static BufferedImage clusterScene(List<Object[]> items, boolean dark) {
        BufferedImage im = new BufferedImage(1920, 720, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = im.createGraphics();
        g.setPaint(dark ? new GradientPaint(0, 0, new Color(0x0B0D12), 0, 720, new Color(0x06070B)) : new GradientPaint(0, 0, new Color(0xE7EBF1), 0, 720, new Color(0xD9DFE7)));
        g.fillRect(0, 0, 1920, 720);
        AwtPainter q = new AwtPainter(g);
        int fg = dark ? 0xFFF2F2F5 : 0xFF141A22, sub = dark ? 0xFFBDBCC5 : 0xFF4A5363;
        q.text("62", 960 - q.measure("62", Painter.Face.NUMBER, 180) / 2, 300, Painter.Face.NUMBER, 180, fg);
        q.text("km/h", 960 - q.measure("km/h", Painter.Face.MEDIUM, 32) / 2, 356, Painter.Face.MEDIUM, 32, sub);
        Object[] it = items.get(0);
        for (Object[] x : items) if (((Fixture) x[1]).size == WidgetSize.CLUSTER_2X3) it = x;
        blank(g, 40, 40, 600, 264, true, dark, "原有項目"); blank(g, 40, 324, 290, 264, true, dark, "原有項目"); blank(g, 350, 324, 290, 264, true, dark, "原有項目");
        blank(g, 1280, 40, 600, 264, true, dark, "原有項目");
        put(g, it, 1280, 324, dark);
        g.setColor(new Color(dark ? 0x141922 : 0xD3DAE2)); g.fillRect(0, 624, 1920, 96);
        q.text("76%", 70, 690, Painter.Face.NUMBER, 38, fg); q.text("316 km", 240, 690, Painter.Face.MEDIUM, 36, fg);
        q.text("D", 945, 690, Painter.Face.NUMBER, 42, dark ? 0xFF3BD16F : 0xFF18733F);
        q.text("16:02", 1720, 690, Painter.Face.NUMBER, 38, fg);
        return im;
    }
}
