package app.myluxcar.sdk;

/**
 * 小工具尺寸。w、h 是卡片可見範圍（px），不含格位之間的間距。
 * 中控以 5 欄格位（每格 204 px，四邊各內縮 10 px）為準；儀表以自訂版面的欄寬 290 px 為準。
 */
public enum WidgetSize {
    CENTER_1X1("1x1", false, 184, 184, 0, 0, false, false),
    CENTER_2X1("2x1", false, 388, 184, 0, 2, true, false),
    CENTER_3X1("3x1", false, 592, 184, 2, 2, true, false),
    CENTER_2X2("2x2", false, 388, 388, 2, 4, true, true),
    CLUSTER_1X2("c1x2", true, 290, 169, 0, 0, false, false),
    CLUSTER_1X3("c1x3", true, 290, 264, 0, 0, true, true),
    CLUSTER_2X3("c2x3", true, 600, 264, 2, 3, true, true);

    public final String id;
    public final boolean cluster;
    public final int w, h;
    /** 有主數值時，另外可放的列數。 */
    public final int rowsWithValue;
    /** 沒有主數值（清單）時可放的列數；0＝這個尺寸不能用清單。 */
    public final int rowsOnly;
    /** 可放說明（caption）或進度（progress）。 */
    public final boolean footer;
    /** 說明與進度可以同時放。 */
    public final boolean both;

    WidgetSize(String id, boolean cluster, int w, int h, int rowsWithValue, int rowsOnly, boolean footer, boolean both) {
        this.id = id; this.cluster = cluster; this.w = w; this.h = h;
        this.rowsWithValue = rowsWithValue; this.rowsOnly = rowsOnly; this.footer = footer; this.both = both;
    }

    public static WidgetSize of(String id) {
        for (WidgetSize s : values()) if (s.id.equals(id)) return s;
        return null;
    }
}
