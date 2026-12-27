package app.myluxcar.sdk;

import java.util.LinkedHashMap;
import java.util.Map;

/** 桌面要求更新一個小工具。 */
public final class WidgetRequest {
    public final String widgetId;
    public final WidgetSize size;
    public final boolean dark;
    /** 送出要求的時間（epoch 秒）。 */
    public final long now;
    public final CarData car;

    public WidgetRequest(String widgetId, WidgetSize size, boolean dark, long now, CarData car) {
        this.widgetId = widgetId; this.size = size; this.dark = dark; this.now = now; this.car = car;
    }

    @SuppressWarnings("unchecked")
    public static WidgetRequest fromJson(String json) throws Json.BadJson {
        Map<String, Object> m = Json.parseObject(json);
        WidgetSize size = WidgetSize.of(String.valueOf(m.get("size")));
        if (!(m.get("widget") instanceof String) || size == null || !(m.get("now") instanceof Long)) throw new Json.BadJson("要求格式錯誤");
        Object car = m.get("car");
        return new WidgetRequest((String) m.get("widget"), size, !"light".equals(m.get("theme")), (Long) m.get("now"),
                new CarData(car instanceof Map ? (Map<String, Object>) car : null));
    }

    public static String toJson(String widgetId, WidgetSize size, boolean dark, long now, Map<String, Object> car) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("spec", Spec.VERSION);
        m.put("widget", widgetId);
        m.put("size", size.id);
        m.put("theme", dark ? "dark" : "light");
        m.put("now", now);
        m.put("car", car == null ? new LinkedHashMap<String, Object>() : car);
        return Json.write(m);
    }
}
