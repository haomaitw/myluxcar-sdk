package app.myluxcar.sample.departure;

import app.myluxcar.sdk.CarField;
import app.myluxcar.sdk.WidgetContent;
import app.myluxcar.sdk.WidgetRequest;
import app.myluxcar.sdk.WidgetSize;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.TimeZone;

/** 只負責把資料換成內容，不使用 Android 類別，因此可在電腦上直接產生預覽。 */
public final class DepartureContent {
    private DepartureContent() {}

    /** departAt：出發時間（epoch 秒），0 表示尚未設定。 */
    public static WidgetContent build(WidgetRequest r, long departAt, TimeZone zone) {
        boolean small = r.size == WidgetSize.CENTER_1X1;
        WidgetContent c = WidgetContent.titled(small ? "出發" : "出發倒數");
        if (!small) c.icon("schedule");
        boolean set = departAt > r.now;
        // 倒數交給桌面更新，不需要每分鐘重新提供內容
        if (set) c.countdownTo(departAt); else c.value("未設定");
        if (!small) {
            SimpleDateFormat f = new SimpleDateFormat("HH:mm", Locale.ROOT);
            f.setTimeZone(zone);
            c.caption(set ? f.format(new Date(departAt * 1000)) + " 出發" : "點選以設定時間");
        }
        if (r.size == WidgetSize.CENTER_2X2) {
            c.row("電量", text(r.car.integer(CarField.BATTERY)), "%");
            c.row("續航", text(r.car.integer(CarField.RANGE)), "km");
        }
        return c;
    }
    private static String text(Integer v) { return v == null ? null : String.valueOf(v); }
}
