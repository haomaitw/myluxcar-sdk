package app.myluxcar.sample.trip;

import app.myluxcar.sdk.CarField;
import app.myluxcar.sdk.WidgetContent;
import app.myluxcar.sdk.WidgetRequest;
import app.myluxcar.sdk.WidgetSize;

import java.util.Locale;

/** 只負責把資料換成內容，不使用 Android 類別，因此可在電腦上直接產生預覽。 */
public final class TripContent {
    private TripContent() {}

    public static WidgetContent build(WidgetRequest r, int targetKm) {
        Double trip = r.car.number(CarField.TRIP);
        WidgetContent c = WidgetContent.titled("行程目標").unit("km")
                .value(trip == null ? null : trip < 1000 ? String.format(Locale.ROOT, "%.1f", trip) : String.valueOf(Math.round(trip)));
        if (r.size == WidgetSize.CLUSTER_1X2) return c;
        c.caption("目標 " + targetKm + " km");
        if (trip != null) c.progress((int) Math.floor(trip * 100 / targetKm));
        if (r.size == WidgetSize.CLUSTER_2X3) {
            Integer range = r.car.integer(CarField.RANGE);
            c.row("剩餘", trip == null ? null : String.valueOf((int) Math.ceil(Math.max(0, targetKm - trip))), "km");
            c.row("續航", range == null ? null : String.valueOf(range), "km");
        }
        return c;
    }
}
