package app.myluxcar.render;

import app.myluxcar.sdk.Json;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** 需要使用者同意的內容。更新後若多出任何一項，車機會要求重新同意；工具與車機使用同一份判斷。 */
public final class Terms {
    private Terms() {}
    /** 每一項資料（含用途、是否傳出車機）與每一個連線主機各算一項；讀不懂的清單檔回傳無法被同意的項目。 */
    public static Set<String> of(String manifestJson) {
        Set<String> s = new LinkedHashSet<>();
        try {
            Map<String, Object> r = Json.parseObject(manifestJson);
            for (Object o : (List<?>) r.get("data")) { Map<?, ?> x = (Map<?, ?>) o; s.add("data/" + x.get("field") + "/" + x.get("leavesDevice") + "/" + x.get("purpose")); }
            for (Object h : (List<?>) r.get("network")) s.add("host/" + h);
        } catch (Json.BadJson | RuntimeException e) { s.add("bad"); }
        return s;
    }
}
