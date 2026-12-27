package app.myluxcar.sdk;

/** 可申請的車輛資料。全部唯讀，逐項由使用者同意；沒有列在這裡的一律不提供。 */
public enum CarField {
    BATTERY("battery", "電量", "%", 0, 100),
    RANGE("range", "續航里程", "km", 0, 1500),
    CHARGING("charging", "是否充電中", "", 0, 1),
    PARKED("parked", "是否停在 P 檔", "", 0, 1),
    TRIP("trip", "本次行程里程", "km", 0, 9999),
    OUTSIDE_TEMP("outside_temp", "車外溫度", "°C", -60, 80),
    /** 緯度、經度各取小數兩位（約 1 公里）。需要另外同意，儀表小工具不可申請。 */
    LOCATION_COARSE("location_coarse", "概略位置（約 1 公里）", "", 0, 0);

    public final String id, label, unit;
    public final double min, max;

    CarField(String id, String label, String unit, double min, double max) {
        this.id = id; this.label = label; this.unit = unit; this.min = min; this.max = max;
    }

    public static CarField of(String id) {
        for (CarField f : values()) if (f.id.equals(id)) return f;
        return null;
    }
}
