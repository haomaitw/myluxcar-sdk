package app.myluxcar.sdk;

import java.util.Collections;
import java.util.Map;

/** 一份車輛資料。沒有同意、讀不到或超出範圍時一律回傳 null，畫面請顯示「--」，不可補預設值。 */
public final class CarData {
    private final Map<String, Object> m;

    public CarData(Map<String, Object> m) { this.m = m == null ? Collections.<String, Object>emptyMap() : m; }

    public Double number(CarField f) {
        Object v = m.get(f.id);
        if (!(v instanceof Number)) return null;
        double d = ((Number) v).doubleValue();
        return d < f.min || d > f.max ? null : d;
    }
    public Integer integer(CarField f) { Double d = number(f); return d == null ? null : (int) Math.round(d); }
    public Boolean flag(CarField f) { Object v = m.get(f.id); return v instanceof Boolean ? (Boolean) v : null; }

    /** {緯度, 經度}，小數兩位；沒有就是 null。 */
    public double[] coarseLocation() {
        Object v = m.get(CarField.LOCATION_COARSE.id);
        if (!(v instanceof Map)) return null;
        Object a = ((Map<?, ?>) v).get("lat"), b = ((Map<?, ?>) v).get("lon");
        if (!(a instanceof Number) || !(b instanceof Number)) return null;
        return new double[]{((Number) a).doubleValue(), ((Number) b).doubleValue()};
    }
}
