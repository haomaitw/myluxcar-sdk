package app.myluxcar.tools;

import app.myluxcar.render.ManifestCheck;
import app.myluxcar.render.Problem;
import app.myluxcar.sdk.Protocol;

import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

import javax.xml.parsers.DocumentBuilderFactory;

/** 比對 AndroidManifest.xml 與清單檔。 */
final class AndroidManifestCheck {
    private static final String NS = "http://schemas.android.com/apk/res/android";
    static final String ACTION_WIDGET = "app.myluxcar.action.WIDGET", PERMISSION_ROOT = "app.myluxcar.permission";
    static final String[] DEFINES = {"permission", "permission-group", "permission-tree"};
    private static final String[] FORBIDDEN = {"SYSTEM_ALERT_WINDOW", "BIND_ACCESSIBILITY_SERVICE", "BIND_NOTIFICATION_LISTENER_SERVICE", "BIND_DEVICE_ADMIN", "REQUEST_INSTALL_PACKAGES",
            "REQUEST_DELETE_PACKAGES", "RECEIVE_BOOT_COMPLETED", "WAKE_LOCK", "FOREGROUND_SERVICE", "SCHEDULE_EXACT_ALARM", "USE_EXACT_ALARM", "REQUEST_IGNORE_BATTERY_OPTIMIZATIONS",
            "WRITE_SETTINGS", "WRITE_SECURE_SETTINGS", "PACKAGE_USAGE_STATS", "QUERY_ALL_PACKAGES", "MANAGE_EXTERNAL_STORAGE", "ACCESS_BACKGROUND_LOCATION", "INTERACT_ACROSS_USERS", "READ_LOGS",
            "READ_PHONE_STATE", "READ_CONTACTS", "READ_SMS", "RECEIVE_SMS", "READ_CALL_LOG", "CALL_PHONE", "MODIFY_AUDIO_SETTINGS"};
    private static final String[] ASK = {"CAMERA", "RECORD_AUDIO", "ACCESS_FINE_LOCATION", "ACCESS_COARSE_LOCATION", "READ_MEDIA_IMAGES", "READ_MEDIA_AUDIO", "READ_MEDIA_VIDEO", "BLUETOOTH_CONNECT", "BLUETOOTH_SCAN", "POST_NOTIFICATIONS"};

    static void permissions(List<String> perms, ManifestCheck m, List<Problem> out) {
        String w = "Android 權限";
        boolean net = false;
        for (String n : perms) {
            if (n.equals("android.permission.INTERNET")) net = true;
            else if (n.startsWith("android.car.permission.")) err(out, w, n + " 不可使用：車輛資料只能經由開放標準取得");
            else if (n.equals(Protocol.PERMISSION_BIND)) err(out, w, "不可申請 " + n + "，只能用來保護自己的 Service");
            else {
                String s = n.substring(n.lastIndexOf('.') + 1);
                for (String f : FORBIDDEN) if (s.equals(f) || (f.equals("FOREGROUND_SERVICE") && s.startsWith(f)) || (f.equals("INTERACT_ACROSS_USERS") && s.startsWith(f))) err(out, w, n + " 不可使用");
                for (String f : ASK) if (s.equals(f)) warn(out, w, n + " 送審時必須說明用途");
            }
        }
        if (net && m.hosts.isEmpty()) err(out, w, "申請了 INTERNET，但清單檔 network 是空的");
        if (!net && !m.hosts.isEmpty()) err(out, w, "清單檔 network 有主機，但沒有申請 INTERNET");
    }

    /** 車機定義的權限名稱不可由 App 宣告；permission-tree 連上層名稱也不行。 */
    static void defines(String tag, String name, List<Problem> out) {
        boolean ours = name.equals(PERMISSION_ROOT) || name.startsWith(PERMISSION_ROOT + ".") || (tag.equals("permission-tree") && PERMISSION_ROOT.startsWith(name + "."));
        if (ours) err(out, "AndroidManifest", "不可用 <" + tag + "> 宣告 " + name + "，這個名稱由車機定義");
    }

    static void run(File f, ManifestCheck m, List<Problem> out) throws Exception {
        String w = "AndroidManifest";
        if (f == null) { err(out, w, "找不到 AndroidManifest.xml"); return; }
        DocumentBuilderFactory b = DocumentBuilderFactory.newInstance();
        b.setNamespaceAware(true);
        b.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
        Document d = b.newDocumentBuilder().parse(f);
        Element root = d.getDocumentElement();
        String pkg = root.getAttribute("package");
        if (!pkg.isEmpty() && !pkg.equals(m.pkg)) err(out, w, "package 是 " + pkg + "，與清單檔的 " + m.pkg + " 不同");
        String base = pkg.isEmpty() ? m.pkg : pkg;

        List<String> perms = new ArrayList<>();
        for (String tag : new String[]{"uses-permission", "uses-permission-sdk-23"}) for (Element e : all(d, tag)) perms.add(a(e, "name"));
        permissions(perms, m, out);
        for (String tag : DEFINES) for (Element e : all(d, tag)) defines(tag, a(e, "name"), out);

        for (Element e : all(d, "application")) {
            if ("true".equals(a(e, "usesCleartextTraffic"))) err(out, w, "不可開啟明文連線（usesCleartextTraffic）");
            if (!"false".equals(a(e, "allowBackup"))) warn(out, w, "建議設定 android:allowBackup=\"false\"");
            if ("true".equals(a(e, "persistent"))) err(out, w, "不可設定 persistent");
        }
        for (Element e : all(d, "receiver")) for (Element x : in(e, "action")) if (a(x, "name").contains("BOOT_COMPLETED") || a(x, "name").contains("SCREEN_ON")) err(out, w, "不可在開機或螢幕亮起時自動啟動");
        boolean act = m.activity == null, svc = m.service == null;
        for (Element e : all(d, "activity")) {
            if (!full(base, a(e, "name")).equals(m.activity)) continue;
            act = true;
            if (!"true".equals(a(e, "exported"))) err(out, w, "app.activity 必須設定 exported=\"true\"");
            if ("false".equals(a(e, "resizeableActivity"))) err(out, w, "畫面必須可調整大小（resizeableActivity）");
            if (!a(e, "screenOrientation").isEmpty()) err(out, w, "不可鎖定畫面方向（screenOrientation）");
            String cc = a(e, "configChanges");
            if (!cc.isEmpty() && !(cc.contains("screenSize") && cc.contains("smallestScreenSize") && cc.contains("screenLayout"))) warn(out, w, "configChanges 建議包含 screenSize、smallestScreenSize、screenLayout，切換半屏時才不會重建");
        }
        for (Element e : all(d, "service")) {
            if (full(base, a(e, "name")).equals(m.service)) {
                svc = true;
                if (!"true".equals(a(e, "exported"))) err(out, w, "widgetService 必須設定 exported=\"true\"");
                if (!Protocol.PERMISSION_BIND.equals(a(e, "permission"))) err(out, w, "widgetService 必須設定 permission=\"" + Protocol.PERMISSION_BIND + "\"");
                boolean widget = false;
                for (Element x : in(e, "action")) widget |= ACTION_WIDGET.equals(a(x, "name"));
                if (!widget) err(out, w, "widgetService 必須在 intent-filter 宣告 " + ACTION_WIDGET);
                if (!a(e, "foregroundServiceType").isEmpty()) err(out, w, "小工具不可使用前景 Service");
            } else if ("true".equals(a(e, "exported"))) warn(out, w, "對外開放的 Service「" + a(e, "name") + "」送審時必須說明用途");
        }
        if (!act) err(out, w, "找不到清單檔宣告的 " + m.activity);
        if (!svc) err(out, w, "找不到清單檔宣告的 " + m.service);
    }

    private static List<Element> all(Document d, String t) { return list(d.getElementsByTagName(t)); }
    private static List<Element> in(Element e, String t) { return list(e.getElementsByTagName(t)); }
    private static List<Element> list(NodeList n) { List<Element> l = new ArrayList<>(); for (int i = 0; i < n.getLength(); i++) l.add((Element) n.item(i)); return l; }
    private static String a(Element e, String n) { return e.getAttributeNS(NS, n); }
    private static String full(String pkg, String c) { return c.startsWith(".") ? pkg + c : c.contains(".") ? c : pkg + "." + c; }
    static void err(List<Problem> o, String w, String t) { o.add(new Problem(Problem.Level.ERROR, w, t)); }
    static void warn(List<Problem> o, String w, String t) { o.add(new Problem(Problem.Level.WARN, w, t)); }
}
