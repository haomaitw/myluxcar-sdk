package app.myluxcar.render;

import app.myluxcar.sdk.CarField;
import app.myluxcar.sdk.Json;
import app.myluxcar.sdk.Spec;
import app.myluxcar.sdk.WidgetSize;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** 清單檔 myluxcar.json 的解析與檢查。 */
public final class ManifestCheck {
    public static final class Widget {
        public String id, title, summary;
        public boolean cluster, hideWhenDriving, tapOpens;
        public int refresh;
        public final List<WidgetSize> sizes = new ArrayList<>();
    }

    public String pkg, name, activity, service, spec;
    public final Set<String> hosts = new LinkedHashSet<>();
    public final Set<CarField> data = new LinkedHashSet<>();
    public final List<Widget> widgets = new ArrayList<>();
    private final List<Problem> p;

    private ManifestCheck(List<Problem> p) { this.p = p; }

    private static final Set<String>
            TOP = set("spec", "package", "name", "summary", "developer", "category", "network", "data", "app", "widgetService", "widgets"),
            CATEGORIES = set("tool", "travel", "parking", "charging", "media", "life"),
            DEV = set("name", "contact"), DATA = set("field", "purpose", "leavesDevice"), APP = set("activity", "driving"),
            WIDGET = set("id", "title", "summary", "surface", "sizes", "refresh", "driving", "tap");

    /** 有錯誤時仍盡量回傳已解析的部分，供工具顯示；車機端只要有錯誤就不採用。 */
    public static ManifestCheck parse(String json, List<Problem> out) {
        ManifestCheck c = new ManifestCheck(out);
        try {
            if (json.getBytes(StandardCharsets.UTF_8).length > Spec.MAX_MANIFEST_BYTES) throw new Json.BadJson("清單檔超過 " + Spec.MAX_MANIFEST_BYTES + " 位元組");
            c.read(Json.parseObject(json));
        } catch (Json.BadJson e) { c.err("清單檔", e.getMessage()); }
        return c;
    }

    private void err(String w, String t) { TextRules.err(p, w, t); }
    private void keys(String w, Map<?, ?> m, Set<String> ok) { for (Object k : m.keySet()) if (!ok.contains(k)) err(w, "不支援的欄位「" + k + "」"); }
    private String str(String w, Map<?, ?> m, String k, double max) {
        Object v = m.get(k);
        if (!(v instanceof String)) { err(w, "缺少文字欄位「" + k + "」"); return null; }
        if (max > 0) TextRules.check(p, w + " " + k, (String) v, max, false);
        return (String) v;
    }
    private String oneOf(String w, Map<?, ?> m, String k, String def, String... ok) {
        Object v = m.containsKey(k) ? m.get(k) : def;
        if (v == null || !Arrays.asList(ok).contains(v)) { err(w, k + " 必須是 " + String.join("、", ok) + " 其中之一"); return ok[0]; }
        return (String) v;
    }
    private String cls(String w, Object v, String k) {
        if (!(v instanceof String) || !((String) v).matches("\\.?[A-Za-z][A-Za-z0-9_]*(\\.[A-Za-z][A-Za-z0-9_]*)*")) { err(w, k + " 必須是類別名稱，例如 .MainActivity"); return null; }
        String s = (String) v;
        return s.startsWith(".") && pkg != null ? pkg + s : s;
    }

    private void read(Map<String, Object> m) {
        String w = "清單檔";
        keys(w, m, TOP);
        spec = str(w, m, "spec", 0);
        if (spec != null && !specSupported(spec)) err(w, "spec \"" + spec + "\" 不支援，目前為 \"" + Spec.VERSION + "\"");
        pkg = str(w, m, "package", 0);
        if (pkg != null) {
            if (!pkg.matches("[a-z][a-z0-9_]*(\\.[a-z][a-z0-9_]*){1,7}") || pkg.length() > 100) err(w, "package 格式錯誤");
            if (pkg.matches("(app\\.myluxcar|com\\.luxgen|com\\.fii[a-z]*|com\\.vas|com\\.mediatek|com\\.android|android|com\\.google)(\\..*)?") && !pkg.startsWith("app.myluxcar.sample."))
                err(w, "package 不可使用保留的前綴，請使用自己的名稱");
        }
        name = str(w, m, "name", 10);
        str(w, m, "summary", 30);
        oneOf(w, m, "category", null, CATEGORIES.toArray(new String[0]));
        Object d = m.get("developer");
        if (d instanceof Map) { keys("developer", (Map<?, ?>) d, DEV); str("developer", (Map<?, ?>) d, "name", 16); str("developer", (Map<?, ?>) d, "contact", 0); }
        else err(w, "缺少 developer");

        Object n = m.get("network");
        if (n instanceof List) for (Object h : (List<?>) n) {
            if (h instanceof String && ((String) h).matches("([a-z0-9]([a-z0-9-]*[a-z0-9])?\\.)+[a-z]{2,}")) hosts.add((String) h);
            else err("network", "「" + h + "」必須是完整主機名稱，不含 https://、路徑、萬用字元或 IP");
        } else err(w, "缺少 network；不連網請填空陣列 []");

        Object ds = m.get("data");
        if (ds instanceof List) for (Object o : (List<?>) ds) {
            if (!(o instanceof Map)) { err("data", "每一項必須是物件"); continue; }
            Map<?, ?> x = (Map<?, ?>) o;
            keys("data", x, DATA);
            CarField f = x.get("field") instanceof String ? CarField.of((String) x.get("field")) : null;
            if (f == null) { err("data", "沒有「" + x.get("field") + "」這項資料；車輛控制與識別資料一律不提供"); continue; }
            if (!data.add(f)) err("data", "重複的「" + f.id + "」");
            str("data " + f.id, x, "purpose", 30);
            if (!(x.get("leavesDevice") instanceof Boolean)) err("data " + f.id, "缺少 leavesDevice（資料是否會傳出車機）");
            else if ((Boolean) x.get("leavesDevice") && hosts.isEmpty()) err("data " + f.id, "leavesDevice 為 true，但 network 是空的");
        } else err(w, "缺少 data；不讀取車輛資料請填空陣列 []");

        Object a = m.get("app");
        if (a instanceof Map) {
            Map<?, ?> x = (Map<?, ?>) a;
            keys("app", x, APP);
            activity = cls("app", x.get("activity"), "activity");
            oneOf("app", x, "driving", null, "limited", "parkedOnly");
        } else if (a != null) err(w, "app 必須是物件");

        Object ws = m.get("widgets");
        if (ws != null && !(ws instanceof List)) err(w, "widgets 必須是陣列");
        List<?> wl = ws instanceof List ? (List<?>) ws : new ArrayList<>();
        if (wl.isEmpty() && a == null) err(w, "app 與 widgets 至少要有一項");
        if (!wl.isEmpty()) service = cls(w, m.get("widgetService"), "widgetService");
        if (wl.size() > Spec.MAX_WIDGETS_PER_APP) err(w, "一個 App 最多 " + Spec.MAX_WIDGETS_PER_APP + " 個小工具");
        Set<String> ids = new HashSet<>();
        for (Object o : wl) if (o instanceof Map) widget((Map<?, ?>) o, ids); else err("widgets", "每一項必須是物件");
    }

    private void widget(Map<?, ?> m, Set<String> ids) {
        Widget z = new Widget();
        Object id = m.get("id");
        String w = "小工具 " + id;
        if (!(id instanceof String) || !((String) id).matches("[a-z][a-z0-9_]{1,23}")) { err(w, "id 必須是小寫英文開頭，2 到 24 個小寫英數字或底線"); return; }
        z.id = (String) id;
        if (!ids.add(z.id)) err(w, "id 重複");
        keys(w, m, WIDGET);
        z.cluster = "cluster".equals(oneOf(w, m, "surface", null, "center", "cluster"));
        z.title = str(w, m, "title", 0);
        if (z.title != null) TextRules.check(p, w + " title", z.title, 8, z.cluster);
        z.summary = str(w, m, "summary", 30);
        Object r = m.get("refresh");
        int min = z.cluster ? Spec.REFRESH_MIN_CLUSTER_S : Spec.REFRESH_MIN_CENTER_S;
        if (!(r instanceof Long) || (Long) r < min || (Long) r > Spec.REFRESH_MAX_S) err(w, "refresh 必須是 " + min + " 到 " + Spec.REFRESH_MAX_S + " 秒");
        else z.refresh = ((Long) r).intValue();
        z.hideWhenDriving = "hide".equals(oneOf(w, m, "driving", "show", "show", "hide"));
        z.tapOpens = "open".equals(oneOf(w, m, "tap", "none", "none", "open"));
        if (z.cluster && z.tapOpens) err(w, "儀表小工具不可操作，tap 必須是 none");
        if (z.cluster && z.hideWhenDriving) err(w, "儀表小工具必須適合行駛中顯示，不可宣告 driving: hide");
        if (z.cluster && data.contains(CarField.LOCATION_COARSE)) p.add(new Problem(Problem.Level.WARN, w, "概略位置不會提供給儀表小工具"));
        if (z.tapOpens && activity == null) err(w, "tap 為 open 時必須提供 app.activity");
        Object ss = m.get("sizes");
        if (ss instanceof List && !((List<?>) ss).isEmpty()) for (Object s : (List<?>) ss) {
            WidgetSize k = WidgetSize.of(String.valueOf(s));
            if (k == null || k.cluster != z.cluster) err(w, "尺寸「" + s + "」不適用於" + (z.cluster ? "儀表" : "中控"));
            else if (z.sizes.contains(k)) err(w, "尺寸「" + s + "」重複");
            else z.sizes.add(k);
        } else err(w, "sizes 至少要有一個尺寸");
        if (z.cluster && !z.sizes.isEmpty() && !z.sizes.contains(WidgetSize.CLUSTER_1X3) && !z.sizes.contains(WidgetSize.CLUSTER_2X3)) err(w, "儀表小工具必須支援 c1x3 或 c2x3（c1x2 只在舊的排列出現）");
        widgets.add(z);
    }

    /** 同一主版號，且次版號不高於車機支援的版本。 */
    static boolean specSupported(String v) {
        if (!v.matches("[0-9]{1,3}\\.[0-9]{1,3}")) return false;
        String[] a = v.split("\\."), b = Spec.VERSION.split("\\.");
        return a[0].equals(b[0]) && Integer.parseInt(a[1]) <= Integer.parseInt(b[1]);
    }
    private static Set<String> set(String... s) { return new LinkedHashSet<>(Arrays.asList(s)); }
}
