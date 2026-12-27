package app.myluxcar.render;

import app.myluxcar.sdk.Json;
import app.myluxcar.sdk.Spec;
import app.myluxcar.sdk.WidgetSize;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** 驗證過的小工具內容。車機與檢查工具使用同一份規則：有任何一項錯誤，整份內容不採用。 */
public final class Content {
    public static final class Row { public String label, value, unit = ""; }

    public String title, icon, value, unit = "", caption;
    public long until, since;
    public int progress = -1;
    public int ttl;
    public final List<Row> rows = new ArrayList<>();

    private static final Set<String> KEYS = new HashSet<>(Arrays.asList("spec", "title", "icon", "value", "unit", "caption", "progress", "rows", "ttl"));
    private static final Set<String> ROW_KEYS = new HashSet<>(Arrays.asList("label", "value", "unit"));

    public boolean hasValue() { return value != null || until > 0 || since > 0; }

    /** 目前要顯示的主數值（倒數與計時依 now 換算）。 */
    public String valueAt(long now) {
        if (until > 0) return clock(until - now, true);
        if (since > 0) return clock(now - since, false);
        return value;
    }
    private static String clock(long s, boolean up) {
        if (s <= 0) return "0:00";
        long min = up ? (s + 59) / 60 : s / 60;                               // 倒數無條件進位，避免提早顯示 0:00
        if (min > 99 * 60 + 59) return "99:59";
        return min / 60 + ":" + (min % 60 < 10 ? "0" : "") + min % 60;
    }

    /** 解析並檢查；有錯誤回 null，原因寫進 out。 */
    public static Content parse(String json, WidgetSize size, String where, List<Problem> out) {
        List<Problem> p = new ArrayList<>();
        Content c = new Content();
        try {
            if (json == null) throw new Json.BadJson("沒有內容");
            if (json.getBytes(StandardCharsets.UTF_8).length > Spec.MAX_CONTENT_BYTES) throw new Json.BadJson("內容超過 " + Spec.MAX_CONTENT_BYTES + " 位元組");
            c.read(Json.parseObject(json), size, where, p);
        } catch (Json.BadJson e) { TextRules.err(p, where, e.getMessage()); }
        out.addAll(p);
        return Problem.anyError(p) ? null : c;
    }

    private void read(Map<String, Object> m, WidgetSize size, String w, List<Problem> p) {
        for (String k : m.keySet()) if (!KEYS.contains(k)) TextRules.err(p, w, "不支援的欄位「" + k + "」");
        if (!Spec.VERSION.equals(m.get("spec"))) TextRules.err(p, w, "spec 必須是 \"" + Spec.VERSION + "\"");
        title = str(m, "title", w, p, true);
        if (title != null) TextRules.check(p, w + " title", title, size.w < 300 ? (size == WidgetSize.CENTER_1X1 ? 5 : 8) : 12, size.cluster);

        icon = str(m, "icon", w, p, false);
        if (icon != null) {
            if (size.cluster) TextRules.err(p, w, "儀表小工具不可使用圖示，避免與燈號混淆");
            else if (size == WidgetSize.CENTER_1X1) TextRules.err(p, w, "1x1 沒有圖示位置");
            else if (IconSet.path(icon) == null) TextRules.err(p, w, "沒有「" + icon + "」這個圖示");
        }

        Object v = m.get("value");
        if (v instanceof String) {
            value = (String) v;
            TextRules.check(p, w + " value", value, 6, size.cluster);
        } else if (v instanceof Map) {
            Map<?, ?> t = (Map<?, ?>) v;
            Object u = t.get("until"), s = t.get("since");
            if (t.size() != 1 || !(u instanceof Long || s instanceof Long)) TextRules.err(p, w, "value 物件只能有 until 或 since 其中一個，內容為 epoch 秒");
            else {
                long x = u != null ? (Long) u : (Long) s;
                if (x < 1_000_000_000L || x > 9_999_999_999L) TextRules.err(p, w, "時間必須是 epoch 秒（不是毫秒）");
                else if (u != null) until = x; else since = x;
            }
        } else if (m.containsKey("value")) TextRules.err(p, w, "value 必須是文字，或 until／since 物件");

        String un = str(m, "unit", w, p, false);
        if (un != null) { unit = un; TextRules.check(p, w + " unit", un, 3, size.cluster); if (!hasValue()) TextRules.err(p, w, "沒有 value 時不可使用 unit"); }

        caption = str(m, "caption", w, p, false);
        if (caption != null) TextRules.check(p, w + " caption", caption, size.w < 300 ? 8 : 12, size.cluster);
        Object g = m.get("progress");
        if (g instanceof Long && (Long) g >= 0 && (Long) g <= 100) progress = ((Long) g).intValue();
        else if (m.containsKey("progress")) TextRules.err(p, w, "progress 必須是 0 到 100 的整數");
        if ((caption != null || progress >= 0) && !hasValue()) TextRules.err(p, w, "說明與進度必須搭配 value");
        if ((caption != null || progress >= 0) && !size.footer) TextRules.err(p, w, size.id + " 沒有說明與進度的位置");
        if (caption != null && progress >= 0 && !size.both) TextRules.err(p, w, size.id + " 的說明與進度只能擇一");

        Object rs = m.get("rows");
        if (rs instanceof List) for (Object o : (List<?>) rs) {
            if (!(o instanceof Map)) { TextRules.err(p, w, "rows 的每一項必須是物件"); continue; }
            Map<?, ?> r = (Map<?, ?>) o;
            for (Object k : r.keySet()) if (!ROW_KEYS.contains(k)) TextRules.err(p, w, "rows 不支援的欄位「" + k + "」");
            Row row = new Row();
            if (!(r.get("label") instanceof String) || !(r.get("value") instanceof String)) { TextRules.err(p, w, "rows 的每一項都要有文字 label 與 value"); continue; }
            row.label = (String) r.get("label"); row.value = (String) r.get("value");
            TextRules.check(p, w + " rows.label", row.label, 6, size.cluster);
            TextRules.check(p, w + " rows.value", row.value, 6, size.cluster);
            if (r.get("unit") instanceof String) { row.unit = (String) r.get("unit"); TextRules.check(p, w + " rows.unit", row.unit, 3, size.cluster); }
            else if (r.containsKey("unit")) TextRules.err(p, w, "rows 的 unit 必須是文字");
            rows.add(row);
        } else if (m.containsKey("rows")) TextRules.err(p, w, "rows 必須是陣列");
        int max = hasValue() ? size.rowsWithValue : size.rowsOnly;
        if (rows.size() > max) TextRules.err(p, w, size.id + (hasValue() ? " 搭配主數值時" : " 使用清單時") + "最多 " + max + " 列");
        if (!hasValue() && rows.isEmpty()) TextRules.err(p, w, "至少要有 value 或 rows");

        Object t = m.get("ttl");
        if (t instanceof Long && (Long) t >= 30 && (Long) t <= 86400) ttl = ((Long) t).intValue();
        else if (m.containsKey("ttl")) TextRules.err(p, w, "ttl 必須是 30 到 86400 秒");
    }

    private static String str(Map<String, Object> m, String k, String w, List<Problem> p, boolean must) {
        Object v = m.get(k);
        if (v instanceof String) return (String) v;
        if (must) TextRules.err(p, w, "缺少文字欄位「" + k + "」");
        else if (m.containsKey(k)) TextRules.err(p, w, k + " 必須是文字");
        return null;
    }
}
