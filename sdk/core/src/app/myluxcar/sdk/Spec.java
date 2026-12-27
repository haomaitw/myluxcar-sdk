package app.myluxcar.sdk;

/** 開放標準 1.0 的固定數值。規格文件與這裡不一致時，以規格文件為準並修正這裡。 */
public final class Spec {
    private Spec() {}

    public static final String VERSION = "1.0";
    public static final String MANIFEST_ASSET = "myluxcar.json";

    /** 小工具的一次更新。 */
    public static final int REPLY_TIMEOUT_MS = 2000;
    public static final int MAX_CONTENT_BYTES = 4096;
    public static final int MAX_MANIFEST_BYTES = 16384;
    public static final int REFRESH_MIN_CENTER_S = 60;
    public static final int REFRESH_MIN_CLUSTER_S = 30;
    public static final int REFRESH_MAX_S = 3600;
    /** App 主動通知內容有變的最短間隔。 */
    public static final int NOTIFY_MIN_S = 30;
    /** App 讀取車輛資料的最短間隔。 */
    public static final int CAR_DATA_MIN_S = 10;

    public static final int MAX_WIDGETS_PER_APP = 4;
    public static final int MAX_CENTER_WIDGETS = 6;
    public static final int MAX_CLUSTER_WIDGETS = 1;

    /** 字級下限（px）。 */
    public static final int MIN_TEXT_PX = 28;
}
