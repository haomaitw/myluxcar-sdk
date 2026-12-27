package app.myluxcar.sdk;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** 小工具內容。只描述「顯示什麼」；字型、字級、顏色與位置一律由桌面決定。 */
public final class WidgetContent {
    private final Map<String, Object> m = new LinkedHashMap<>();
    private final List<Object> rows = new ArrayList<>();

    private WidgetContent(String title) { m.put("spec", Spec.VERSION); m.put("title", title); }

    public static WidgetContent titled(String title) { return new WidgetContent(title); }

    /** 主數值，例如 "68"、"12.4"。沒有資料請傳 null，會顯示「--」。 */
    public WidgetContent value(String v) { m.put("value", v == null ? "--" : v); return this; }
    /** 倒數：由桌面每分鐘自行更新，不需要 App 重新提供內容。 */
    public WidgetContent countdownTo(long epochSec) { m.put("value", one("until", epochSec)); return this; }
    /** 計時：由桌面每分鐘自行更新。 */
    public WidgetContent elapsedSince(long epochSec) { m.put("value", one("since", epochSec)); return this; }
    public WidgetContent unit(String u) { m.put("unit", u); return this; }
    public WidgetContent caption(String c) { m.put("caption", c); return this; }
    /** 0 到 100。 */
    public WidgetContent progress(int percent) { m.put("progress", (long) Math.max(0, Math.min(100, percent))); return this; }
    /** 圖示名稱，見規格〈圖示〉；僅中控可用。 */
    public WidgetContent icon(String name) { m.put("icon", name); return this; }
    public WidgetContent row(String label, String value, String unit) {
        Map<String, Object> r = new LinkedHashMap<>();
        r.put("label", label);
        r.put("value", value == null ? "--" : value);
        if (unit != null && !unit.isEmpty()) r.put("unit", unit);
        rows.add(r);
        return this;
    }
    /** 內容的有效秒數；超過後桌面改顯示「--」。沒有設定時為更新間隔的 3 倍。 */
    public WidgetContent validFor(int seconds) { m.put("ttl", (long) seconds); return this; }

    public String toJson() {
        Map<String, Object> out = new LinkedHashMap<>(m);
        if (!rows.isEmpty()) out.put("rows", rows);
        return Json.write(out);
    }

    private static Map<String, Object> one(String k, long v) { Map<String, Object> o = new LinkedHashMap<>(); o.put(k, v); return o; }
}
