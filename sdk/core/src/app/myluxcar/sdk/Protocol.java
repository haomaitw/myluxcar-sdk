package app.myluxcar.sdk;

/** App 與小工具程序之間的訊息代碼（Messenger，單向傳送、不等待）。 */
public final class Protocol {
    private Protocol() {}

    /** 小工具 Service 必須要求這個權限，只有車機上的小工具程序持有。 */
    public static final String PERMISSION_BIND = "app.myluxcar.permission.BIND_WIDGET";
    /** 小工具程序提供的車輛資料入口。 */
    public static final String ACTION_CAR_DATA = "app.myluxcar.action.CAR_DATA";

    public static final int MSG_UPDATE = 1;        // 桌面端 → App：arg1＝要求編號，data.json＝WidgetRequest
    public static final int MSG_CONTENT = 2;       // App → 桌面端：arg1＝同一個編號，data.json＝WidgetContent
    public static final int MSG_CAR_DATA = 3;      // App → 桌面端：data.json＝{"fields":[…]}
    public static final int MSG_CAR_DATA_REPLY = 4;// 桌面端 → App：data.json＝{"car":{…}} 或 {"error":"…"}
    public static final int MSG_CHANGED = 5;       // App → 桌面端：data.json＝{"widget":"…"}，內容有變，請再要求一次
    public static final String KEY_JSON = "json";
}
