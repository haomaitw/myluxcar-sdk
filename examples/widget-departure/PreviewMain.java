import app.myluxcar.sample.departure.DepartureContent;
import app.myluxcar.sdk.WidgetRequest;
import app.myluxcar.sdk.WidgetSize;

import java.nio.file.*;
import java.util.*;

/** 以小工具本身的程式產生預覽資料，預覽與車上內容才會一致。 */
public class PreviewMain {
    static final long NOW = 1798239900L;                                       // 2026-12-26 07:05（臺北）
    public static void main(String[] a) throws Exception {
        for (WidgetSize z : new WidgetSize[]{WidgetSize.CENTER_1X1, WidgetSize.CENTER_2X1, WidgetSize.CENTER_2X2}) {
            Map<String, Object> car = new HashMap<>();
            car.put("battery", 76L); car.put("range", 316L);
            save(a[0], z, "normal", car, NOW + 35 * 60);
            save(a[0], z, "nodata", new HashMap<>(), 0);
            car.put("battery", 100L); car.put("range", 1200L);
            save(a[0], z, "long", car, NOW + 23 * 3600);
        }
    }
    static void save(String dir, WidgetSize z, String scenario, Map<String, Object> car, long at) throws Exception {
        WidgetRequest r = WidgetRequest.fromJson(WidgetRequest.toJson("departure", z, true, NOW, car));
        String c = DepartureContent.build(r, at, TimeZone.getTimeZone("Asia/Taipei")).toJson();
        Files.write(Paths.get(dir, "departure." + z.id + "." + scenario + ".json"), ("{\"now\":" + NOW + ",\"content\":" + c + "}\n").getBytes("UTF-8"));
    }
}
