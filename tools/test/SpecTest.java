import app.myluxcar.render.*;
import app.myluxcar.render.CardRenderer.State;
import app.myluxcar.sample.parking.ParkingFee;
import app.myluxcar.sdk.*;

import java.util.*;

/** 規格的自動測試：內容、清單檔、更新節奏。 */
public class SpecTest {
    static int n, bad;
    static void ok(String name, boolean v) { n++; if (!v) { bad++; System.out.println("失敗：" + name); } }

    static boolean content(String json, WidgetSize z) { return Content.parse(json, z, "t", new ArrayList<>()) != null; }
    static final String H = "{\"spec\":\"1.0\",\"title\":\"標題\",";
    static final WidgetSize S21 = WidgetSize.CENTER_2X1, S22 = WidgetSize.CENTER_2X2, C13 = WidgetSize.CLUSTER_1X3, C12 = WidgetSize.CLUSTER_1X2;

    static boolean manifest(String from, String to) {
        String m = "{\"spec\":\"1.0\",\"package\":\"com.example.demo\",\"name\":\"示範\",\"summary\":\"示範說明\",\"developer\":{\"name\":\"示範\",\"contact\":\"a@example.com\"},\"category\":\"tool\",\"network\":[],"
                + "\"data\":[{\"field\":\"battery\",\"purpose\":\"顯示電量\",\"leavesDevice\":false}],\"app\":{\"activity\":\".Main\",\"driving\":\"limited\"},\"widgetService\":\".W\","
                + "\"widgets\":[{\"id\":\"one\",\"title\":\"示範\",\"summary\":\"示範說明\",\"surface\":\"cluster\",\"sizes\":[\"c1x3\"],\"refresh\":60}]}";
        if (from != null && !m.contains(from)) throw new IllegalStateException(from);
        List<Problem> p = new ArrayList<>();
        ManifestCheck.parse(from == null ? m : m.replace(from, to), p);
        return !Problem.anyError(p);
    }

    public static void main(String[] a) throws Exception {
        ok("基本內容", content(H + "\"value\":\"68\",\"unit\":\"%\"}", S21));
        ok("null 不接受", !content(null, S21));
        ok("壞掉的 JSON", !content("{\"spec\":", S21));
        ok("重複的鍵", !content(H + "\"value\":\"1\",\"value\":\"2\"}", S21));
        ok("層數過多", !content(H + "\"value\":[[[[[[[[[[1]]]]]]]]]]}", S21));
        ok("超過大小", !content(H + "\"value\":\"" + "8".repeat(5000) + "\"}", S21));
        ok("未知欄位", !content(H + "\"value\":\"1\",\"color\":\"#FF0000\"}", S21));
        ok("版本不同", !content("{\"spec\":\"2.0\",\"title\":\"標題\",\"value\":\"1\"}", S21));
        ok("表情符號", !content(H + "\"value\":\"⚠\"}", S21));
        ok("零寬字元", !content(H + "\"value\":\"1\u200b\"}", S21));
        ok("雙向控制字", !content(H + "\"value\":\"\u202e12\"}", S21));
        ok("網址", !content(H + "\"value\":\"1\",\"caption\":\"example.com\"}", S21));
        ok("儀表不可用警示字", !content(H + "\"value\":\"煞車\"}", C13));
        ok("儀表不可用時速", !content(H + "\"value\":\"60\",\"unit\":\"km/h\"}", C13));
        ok("儀表不可用圖示", !content(H + "\"value\":\"60\",\"icon\":\"schedule\"}", C13));
        ok("儀表小格沒有進度", !content(H + "\"value\":\"60\",\"progress\":10}", C12));
        ok("進度超出範圍", !content(H + "\"value\":\"60\",\"progress\":101}", C13));
        ok("2x1 說明與進度擇一", !content(H + "\"value\":\"60\",\"progress\":10,\"caption\":\"說明\"}", S21));
        ok("2x2 兩者並存", content(H + "\"value\":\"60\",\"progress\":10,\"caption\":\"說明\"}", S22));
        ok("毫秒時間", !content(H + "\"value\":{\"until\":1798239900000}}", S21));
        ok("列數過多", !content(H + "\"rows\":[{\"label\":\"一\",\"value\":\"1\"},{\"label\":\"二\",\"value\":\"1\"},{\"label\":\"三\",\"value\":\"1\"}]}", S21));

        Content c = Content.parse(H + "\"value\":{\"until\":1798240000}}", S21, "t", new ArrayList<>());
        ok("倒數進位", c.valueAt(1798240000 - 61).equals("0:02"));
        ok("倒數結束", c.valueAt(1798240001).equals("0:00"));
        ok("倒數上限", c.valueAt(1000000000).equals("99:59"));

        ok("清單檔", manifest(null, null));
        ok("車輛控制欄位", !manifest("\"battery\"", "\"door_open\""));
        ok("車身號碼", !manifest("\"battery\"", "\"vin\""));
        ok("保留前綴", !manifest("com.example.demo", "com.fii.demo"));
        ok("儀表不可點", !manifest("\"refresh\":60", "\"refresh\":60,\"tap\":\"open\""));
        ok("儀表不可行駛中隱藏", !manifest("\"refresh\":60", "\"refresh\":60,\"driving\":\"hide\""));
        ok("更新過於頻繁", !manifest("\"refresh\":60", "\"refresh\":5"));
        ok("中控尺寸不可用於儀表", !manifest("c1x3", "2x1"));
        ok("萬用字元主機", !manifest("\"network\":[]", "\"network\":[\"*.example.com\"]"));
        ok("外送但沒有主機", !manifest("\"leavesDevice\":false", "\"leavesDevice\":true"));
        ok("次版號較新", !manifest("\"spec\":\"1.0\"", "\"spec\":\"1.1\""));
        ok("主版號不同", !manifest("\"spec\":\"1.0\"", "\"spec\":\"2.0\""));

        // 更新節奏：假時鐘
        UpdatePolicy u = new UpdatePolicy(60, true);
        ok("看不見不更新", !u.due(0));
        u.visible(true);
        ok("看得見立即更新", u.due(0));
        u.asked(0);
        ok("等待中不重複要求", !u.due(120_000));
        ok("2 秒內不算逾時", !u.timedOut(2000));
        ok("超過 2 秒逾時", u.timedOut(2001));
        u.accepted(500, 0);
        ok("正常", u.state(1000) == State.NORMAL && !u.due(59_000) && u.due(60_000));
        ok("三倍間隔後過期", u.state(500 + 180_001) == State.STALE);
        u.changed(10_000); ok("通知過於頻繁忽略", !u.due(10_000));
        u.changed(31_000); ok("通知後可更新", u.due(31_000));
        long t = 200_000;
        for (int i = 0; i < 3; i++) { ok("重試 " + i, u.due(t)); u.asked(t); u.failed(t + 2001); t += 32_100; }
        ok("連續三次失敗後收掉", u.closed() && u.state(t) == State.UNAVAILABLE);
        ok("收掉後 5 分鐘內不重試", !u.due(t + 60_000));
        ok("5 分鐘後重試", u.due(t + 300_000));
        t += 300_000; u.asked(t); u.failed(t + 1); ok("第二次等 15 分鐘", !u.due(t + 14 * 60_000) && u.due(t + 15 * 60_000 + 1));
        t += 16 * 60_000; u.asked(t); u.accepted(t, 0); ok("成功後恢復", !u.closed() && u.state(t) == State.NORMAL);
        u.asked(t + 60_000); u.power(false);
        ok("下電後停止", !u.due(t + 9_999_999) && !u.waiting() && !u.timedOut(t + 9_999_999));
        u.power(true); ok("上電後立即更新，不沿用舊內容", u.due(t + 10_000_000) && u.state(t + 10_000_000) == State.LOADING);
        ok("刷新間隔下限", !once(new UpdatePolicy(1, false)).due(59_000));

        ok("停車費", ParkingFee.fee(0, 40) == 0 && ParkingFee.fee(1, 40) == 20 && ParkingFee.fee(1800, 40) == 20 && ParkingFee.fee(1801, 40) == 40);
        ok("缺資料回 null", new CarData(null).integer(CarField.BATTERY) == null);
        Map<String, Object> m = new HashMap<>(); m.put("battery", 300L);
        ok("超出範圍回 null", new CarData(m).integer(CarField.BATTERY) == null);

        System.out.println("測試 " + n + " 項，失敗 " + bad + " 項");
        if (bad > 0) System.exit(1);
    }
    static UpdatePolicy once(UpdatePolicy p) { p.visible(true); p.asked(0); p.accepted(1, 0); return p; }
}
