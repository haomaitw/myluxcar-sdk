package app.myluxcar.tools;

import app.myluxcar.render.Painter;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.font.FontRenderContext;
import java.awt.geom.AffineTransform;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;
import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** 用 Java2D 畫固定元件，並記下畫過的文字供檢查。 */
final class AwtPainter implements Painter {
    static final class TextOp { String s; float x, y, w, px; int color; Face face; }

    private static final FontRenderContext FRC = new FontRenderContext(null, true, true);
    private static Font number, medium, regular;
    static final List<String> fontNotes = new ArrayList<>();

    final Graphics2D g;
    final List<TextOp> texts = new ArrayList<>();
    boolean usesAccent;

    AwtPainter(Graphics2D g) {
        this.g = g;
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
    }

    private static synchronized void load() {
        if (number != null) return;
        medium = find("NotoSansTC-Medium.ttf", "NotoSansCJKtc-Medium.otf");
        regular = find("NotoSansTC-Regular.ttf", "NotoSansCJKtc-Regular.otf");
        number = find("Michroma-Regular.ttf");
        if (medium == null) { medium = new Font("PingFang TC", Font.PLAIN, 1); fontNotes.add("找不到 Noto Sans TC Medium，改用系統字型，文字寬度可能與車機不同"); }
        if (regular == null) { regular = new Font("PingFang TC", Font.PLAIN, 1); fontNotes.add("找不到 Noto Sans TC Regular，改用系統字型，文字寬度可能與車機不同"); }
        if (number == null) { number = medium; fontNotes.add("找不到 Michroma，數字改用內文字型；Michroma 較寬，請安裝後再檢查一次"); }
    }
    private static Font find(String... names) {
        String env = System.getenv("MLC_FONT_DIR"), home = System.getProperty("user.home");
        for (String n : names) for (String d : new String[]{env, home + "/Library/Fonts", "/Library/Fonts", home + "/.fonts", home + "/.local/share/fonts", "/usr/share/fonts", "C:/Windows/Fonts"}) {
            File f = d == null ? null : new File(d, n);
            if (f != null && f.isFile()) try { return Font.createFont(Font.TRUETYPE_FONT, f); } catch (Exception e) { fontNotes.add("字型無法讀取：" + n); }
        }
        return null;
    }
    static Font font(Face f, float px) { load(); return (f == Face.NUMBER ? number : f == Face.MEDIUM ? medium : regular).deriveFont(px); }

    @Override public float measure(String t, Face f, float px) { return t.isEmpty() ? 0 : (float) font(f, px).getStringBounds(t, FRC).getWidth(); }
    @Override public void text(String t, float x, float y, Face f, float px, int argb) {
        TextOp o = new TextOp(); o.s = t; o.x = x; o.y = y; o.px = px; o.color = argb; o.face = f; o.w = measure(t, f, px); texts.add(o);
        g.setColor(new Color(argb, true)); g.setFont(font(f, px)); g.drawString(t, x, y);
    }
    @Override public void fillRound(float l, float t, float r, float b, float rad, int argb) {
        g.setColor(new Color(argb, true)); g.fill(new RoundRectangle2D.Float(l, t, r - l, b - t, rad * 2, rad * 2));
    }
    @Override public void strokeRound(float l, float t, float r, float b, float rad, float w, int argb) {
        g.setColor(new Color(argb, true)); g.setStroke(new BasicStroke(w)); g.draw(new RoundRectangle2D.Float(l, t, r - l, b - t, rad * 2, rad * 2));
    }
    @Override public void icon(String d, float x, float y, float size, int argb) {
        AffineTransform a = AffineTransform.getTranslateInstance(x, y);
        a.scale(size / 960.0, size / 960.0); a.translate(0, 960);
        g.setColor(new Color(argb, true)); g.fill(a.createTransformedShape(svg(d)));
    }

    private static final Pattern TOK = Pattern.compile("[MmLlHhVvQqTtCcSsZz]|-?(?:\\d+\\.?\\d*|\\.\\d+)");
    /** Material Symbols 用到的 SVG 路徑指令。 */
    static Path2D svg(String d) {
        Path2D p = new Path2D.Double(Path2D.WIND_NON_ZERO);
        List<String> k = new ArrayList<>();
        Matcher m = TOK.matcher(d);
        while (m.find()) k.add(m.group());
        double x = 0, y = 0, sx = 0, sy = 0, cx = 0, cy = 0;
        char cmd = 0, prev = 0;
        for (int i = 0; i < k.size(); ) {
            if (Character.isLetter(k.get(i).charAt(0))) cmd = k.get(i++).charAt(0);
            char u = Character.toUpperCase(cmd);
            boolean rel = cmd != u;
            double ox = rel ? x : 0, oy = rel ? y : 0;
            if (u == 'Z') { p.closePath(); x = sx; y = sy; prev = u; continue; }
            int n = u == 'H' || u == 'V' ? 1 : u == 'Q' || u == 'S' ? 4 : u == 'C' ? 6 : 2;
            double[] v = new double[n];
            for (int j = 0; j < n; j++) v[j] = Double.parseDouble(k.get(i++));
            switch (u) {
                case 'M': x = ox + v[0]; y = oy + v[1]; p.moveTo(x, y); sx = x; sy = y; cmd = rel ? 'l' : 'L'; break;
                case 'L': x = ox + v[0]; y = oy + v[1]; p.lineTo(x, y); break;
                case 'H': x = ox + v[0]; p.lineTo(x, y); break;
                case 'V': y = oy + v[0]; p.lineTo(x, y); break;
                case 'Q': cx = ox + v[0]; cy = oy + v[1]; x = ox + v[2]; y = oy + v[3]; p.quadTo(cx, cy, x, y); break;
                case 'T': { boolean q = prev == 'Q' || prev == 'T'; cx = q ? 2 * x - cx : x; cy = q ? 2 * y - cy : y; x = ox + v[0]; y = oy + v[1]; p.quadTo(cx, cy, x, y); break; }
                case 'C': cx = ox + v[2]; cy = oy + v[3]; p.curveTo(ox + v[0], oy + v[1], cx, cy, ox + v[4], oy + v[5]); x = ox + v[4]; y = oy + v[5]; break;
                case 'S': { boolean c = prev == 'C' || prev == 'S'; double ax = c ? 2 * x - cx : x, ay = c ? 2 * y - cy : y; cx = ox + v[0]; cy = oy + v[1]; p.curveTo(ax, ay, cx, cy, ox + v[2], oy + v[3]); x = ox + v[2]; y = oy + v[3]; break; }
            }
            prev = u;
        }
        return p;
    }

    static double contrast(int a, int b) { double x = lum(a), y = lum(b); return (Math.max(x, y) + 0.05) / (Math.min(x, y) + 0.05); }
    private static double lum(int c) { return 0.2126 * ch(c >> 16) + 0.7152 * ch(c >> 8) + 0.0722 * ch(c); }
    private static double ch(int v) { double s = (v & 255) / 255.0; return s <= 0.03928 ? s / 12.92 : Math.pow((s + 0.055) / 1.055, 2.4); }
}
