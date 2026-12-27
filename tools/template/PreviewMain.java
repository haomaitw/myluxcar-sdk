import {{PKG}}.MainContent;
import app.myluxcar.sdk.WidgetRequest;
import app.myluxcar.sdk.WidgetSize;

import java.nio.file.*;
import java.util.*;

/** 以小工具本身的程式產生預覽資料，預覽與車上內容才會一致。 */
public class PreviewMain {
    static final long NOW = 1798239900L;
    public static void main(String[] a) throws Exception {
        for (String z : new String[]{{{SIZES}}}) {
            save(a[0], z, "normal", Collections.<String, Object>singletonMap("battery", 76L));
            save(a[0], z, "nodata", Collections.<String, Object>emptyMap());
            save(a[0], z, "long", Collections.<String, Object>singletonMap("battery", 100L));
        }
    }
    static void save(String dir, String size, String scenario, Map<String, Object> car) throws Exception {
        WidgetRequest r = WidgetRequest.fromJson(WidgetRequest.toJson("main", WidgetSize.of(size), true, NOW, car));
        Files.write(Paths.get(dir, "main." + size + "." + scenario + ".json"), ("{\"now\":" + NOW + ",\"content\":" + MainContent.build(r).toJson() + "}\n").getBytes("UTF-8"));
    }
}
