import app.myluxcar.sample.trip.TripContent;
import app.myluxcar.sdk.WidgetRequest;
import app.myluxcar.sdk.WidgetSize;

import java.nio.file.*;
import java.util.*;

/** 以小工具本身的程式產生預覽資料，預覽與車上內容才會一致。 */
public class PreviewMain {
    static final long NOW = 1798239900L;
    public static void main(String[] a) throws Exception {
        for (WidgetSize z : WidgetSize.values()) if (z.cluster) {
            Map<String, Object> car = new HashMap<>();
            car.put("trip", 12.4); car.put("range", 316L);
            save(a[0], z, "normal", car, 40);
            save(a[0], z, "nodata", new HashMap<>(), 40);
            car.put("trip", 888.8); car.put("range", 1200L);
            save(a[0], z, "long", car, 100);
        }
    }
    static void save(String dir, WidgetSize z, String scenario, Map<String, Object> car, int km) throws Exception {
        WidgetRequest r = WidgetRequest.fromJson(WidgetRequest.toJson("goal", z, true, NOW, car));
        Files.write(Paths.get(dir, "goal." + z.id + "." + scenario + ".json"), ("{\"now\":" + NOW + ",\"content\":" + TripContent.build(r, km).toJson() + "}\n").getBytes("UTF-8"));
    }
}
