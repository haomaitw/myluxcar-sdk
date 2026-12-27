package app.myluxcar.render;

import app.myluxcar.sdk.Spec;
import app.myluxcar.sdk.WidgetSize;

/** 固定元件的版面。座標以卡片左上角為原點，單位 px。沒有動畫；同一份輸入一定畫出同一個結果。 */
public final class CardRenderer {
    private CardRenderer() {}

    public enum State {
        NORMAL,
        /** 第一次要求尚未回覆：中控只畫標題；儀表不畫。 */
        LOADING,
        /** 內容超過有效時間：數值改為「--」。 */
        STALE,
        /** 逾時、出錯或停用。中控顯示提示；儀表不畫（自動收掉）。 */
        UNAVAILABLE,
        /** 宣告行駛中隱藏的中控小工具。 */
        PARK_ONLY,
        /** 以下由車機依審核結果與車主的設定決定，App 收不到也無法指定；儀表一律不畫。 */
        NEEDS_CONSENT, DISABLED, REMOVED, UNREVIEWED, NOT_INSTALLED
    }
    static String message(State st) {
        switch (st) {
            case PARK_ONLY: return "停車後顯示";
            case NEEDS_CONSENT: return "需要同意";
            case DISABLED: return "已停用";
            case REMOVED: return "已下架";
            case UNREVIEWED: return "尚未審核";
            case NOT_INSTALLED: return "未安裝";
            default: return "暫時無法更新";
        }
    }

    public static final class Colors {
        public final int bg, border, text, sub, accent, track;
        Colors(int bg, int border, int text, int sub, int accent, int track) { this.bg = bg; this.border = border; this.text = text; this.sub = sub; this.accent = accent; this.track = track; }
    }
    private static final Colors
            CENTER_DARK = new Colors(0xFF11151C, 0, 0xFFF2F2F5, 0xFFBDBCC5, 0xFF0A84EC, 0xFF34333B),
            CENTER_LIGHT = new Colors(0xFFF0F3F6, 0xFFD4DAE2, 0xFF141A22, 0xFF4A5363, 0xFF0A6FD0, 0xFFD4DAE2),
            CLUSTER_DARK = new Colors(0xFF151A22, 0, 0xFFF2F2F5, 0xFFBDBCC5, 0xFF0A84EC, 0xFF34333B),
            CLUSTER_LIGHT = new Colors(0xFFE1E6EB, 0xFFBAC2CC, 0xFF141A22, 0xFF4A5363, 0xFF0A6FD0, 0xFFC3CAD3);

    public static Colors colors(boolean cluster, boolean dark) { return cluster ? (dark ? CLUSTER_DARK : CLUSTER_LIGHT) : (dark ? CENTER_DARK : CENTER_LIGHT); }

    private static final int BODY = Spec.MIN_TEXT_PX;
    private static final float RADIUS = 30, BAR = 8;

    /** 縮字與截斷的紀錄，檢查工具用來判斷「放不下」。 */
    public interface Report { void truncated(String text); }

    public static void draw(Painter p, WidgetSize z, boolean dark, State st, Content c, String fallbackTitle, long now, Report rep) {
        if (z.cluster && (c == null || (st != State.NORMAL && st != State.STALE))) return;
        Colors k = colors(z.cluster, dark);
        p.fillRound(0, 0, z.w, z.h, RADIUS, k.bg);
        if (k.border != 0) p.strokeRound(0.75f, 0.75f, z.w - 0.75f, z.h - 0.75f, RADIUS - 0.75f, 1.5f, k.border);
        float pad = z == WidgetSize.CENTER_1X1 ? 20 : 26, right = z.w - pad;
        boolean ok = c != null && (st == State.NORMAL || st == State.STALE);
        String icon = ok && c.icon != null ? IconSet.path(c.icon) : null;
        float iconSize = 36;
        if (icon != null) p.icon(icon, right - iconSize, 21, iconSize, k.sub);
        line(p, ok ? c.title : fallbackTitle, pad, 50, (icon != null ? right - iconSize - 12 : right) - pad, Painter.Face.MEDIUM, BODY, k.sub, rep);
        if (st == State.LOADING) return;
        if (!ok) {
            String msg = message(st);
            if (z == WidgetSize.CENTER_1X1 && msg.length() > 4) { line(p, msg.substring(0, msg.length() - 2), pad, 104, right - pad, Painter.Face.REGULAR, BODY, k.text, rep); line(p, msg.substring(msg.length() - 2), pad, 142, right - pad, Painter.Face.REGULAR, BODY, k.text, rep); }
            else line(p, msg, pad, 108, right - pad, Painter.Face.REGULAR, BODY, k.text, rep);
            return;
        }
        boolean stale = st == State.STALE;
        if (!c.hasValue()) { rows(p, c, z, k, pad, right, 0, stale, rep); return; }

        boolean split = !c.rows.isEmpty() && z.w >= 500;                       // 寬卡：左邊主數值、右邊列
        float colR = split ? z.w * 0.5f - 24 : right;
        float big, vy;
        switch (z) {
            case CENTER_1X1: big = 54; vy = 114; break;
            case CENTER_2X1: case CENTER_3X1: big = 54; vy = c.caption == null && c.progress < 0 ? 134 : 117; break;
            case CENTER_2X2: big = 84; vy = 158; break;
            case CLUSTER_1X2: big = 64; vy = 136; break;
            default: big = 72; vy = c.caption == null && c.progress < 0 ? 164 : 142;
        }
        String v = stale ? "--" : c.valueAt(now);
        boolean num = numeric(v);
        Painter.Face face = num ? Painter.Face.NUMBER : Painter.Face.MEDIUM;
        if (!num) big = Math.min(big, 48);
        float unitW = c.unit.isEmpty() ? 0 : p.measure(c.unit, Painter.Face.MEDIUM, BODY) + 10;
        boolean unitBelow = z == WidgetSize.CENTER_1X1 && unitW > 0;            // 小格：單位放第二行
        if (unitBelow) unitW = 0;
        float px = big;
        while (px > 32 && p.measure(v, face, px) + unitW > colR - pad) px -= 2;
        float end = pad + line(p, v, pad, vy, colR - pad - unitW, face, px, k.text, rep);
        if (!c.unit.isEmpty()) {
            if (unitBelow) line(p, c.unit, pad, vy + 40, right - pad, Painter.Face.MEDIUM, BODY, k.sub, rep);
            else p.text(c.unit, end + 10, vy, Painter.Face.MEDIUM, BODY, k.sub);
        }

        float capY, barY;
        switch (z) {
            case CENTER_2X2: capY = 206; barY = c.caption == null ? 190 : 230; break;
            case CLUSTER_1X3: case CLUSTER_2X3: barY = c.caption == null ? 190 : 172; capY = c.progress < 0 ? 206 : 224; break;
            default: capY = 158; barY = 146;
        }
        if (c.caption != null) line(p, stale ? "資料已過期" : c.caption, pad, capY, colR - pad, Painter.Face.REGULAR, BODY, k.sub, rep);
        if (c.progress >= 0) {
            p.fillRound(pad, barY, colR, barY + BAR, BAR / 2, k.track);
            if (!stale && c.progress > 0) p.fillRound(pad, barY, pad + Math.max(BAR, (colR - pad) * c.progress / 100f), barY + BAR, BAR / 2, k.accent);
        }
        if (!c.rows.isEmpty()) rows(p, c, z, k, split ? z.w * 0.5f + 24 : pad, right, split ? 1 : 2, stale, rep);
    }

    /** mode：0＝整張清單、1＝寬卡右半、2＝方卡下半。 */
    private static void rows(Painter p, Content c, WidgetSize z, Colors k, float l, float r, int mode, boolean stale, Report rep) {
        int n = c.rows.size();
        float step = mode == 0 && z.h > 200 ? (z.h - 80) / (float) Math.max(3, n) : 46;
        float y = mode == 2 ? (n == 1 ? 338 : 298) : mode == 1 ? z.h / 2f + (z.cluster ? 14 : 26) - (n - 1) * 23 : z.h > 200 ? 118 : 106;
        for (Content.Row row : c.rows) {
            String v = stale ? "--" : row.value;
            float uw = row.unit.isEmpty() ? 0 : p.measure(row.unit, Painter.Face.REGULAR, BODY) + 6;
            float vw = Math.min(p.measure(v, Painter.Face.MEDIUM, 32), r - l - uw);
            float lw = p.measure(row.label, Painter.Face.REGULAR, BODY);
            float room = r - l - uw - vw - 14;
            line(p, row.label, l, y, room, Painter.Face.REGULAR, BODY, k.sub, rep);
            if (lw > room && room < BODY && rep != null) rep.truncated(row.label);
            line(p, v, r - uw - vw, y, vw + 1, Painter.Face.MEDIUM, 32, k.text, rep);
            if (uw > 0) p.text(row.unit, r - uw + 6, y, Painter.Face.REGULAR, BODY, k.sub);
            y += step;
        }
    }

    static boolean numeric(String v) { return v.matches("[0-9.:,\\- ]+"); }

    /** 畫一行，放不下就截斷加「…」。回傳實際寬度。 */
    private static float line(Painter p, String t, float x, float y, float max, Painter.Face f, float px, int color, Report rep) {
        float w = p.measure(t, f, px);
        if (w > max) {
            if (rep != null) rep.truncated(t);
            int n = t.length();
            while (n > 0 && p.measure(t.substring(0, n) + "…", f, px) > max) n = t.offsetByCodePoints(n, -1);
            t = t.substring(0, n) + "…";
            w = p.measure(t, f, px);
        }
        p.text(t, x, y, f, px, color);
        return w;
    }
}
