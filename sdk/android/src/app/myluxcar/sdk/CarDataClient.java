package app.myluxcar.sdk;

import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.ServiceConnection;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.os.Bundle;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.Message;
import android.os.Messenger;
import android.os.RemoteException;

import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * App 畫面開啟時讀取一次車輛資料，並可通知桌面小工具內容有變。必須在主執行緒呼叫，回呼也在主執行緒。
 * 每次呼叫只連線一次，取得結果或 3 秒逾時後立即中斷；App 在背景時會被拒絕。
 */
public final class CarDataClient {
    private CarDataClient() {}

    public interface Callback {
        /** data 不為 null；error 為 null 表示成功，否則是 unavailable（沒有安裝或未回應）、denied（未同意）、too_often、background。 */
        void onResult(CarData data, String error);
    }

    public static void read(Context c, Callback cb, CarField... fields) {
        String[] ids = new String[fields.length];
        for (int i = 0; i < ids.length; i++) ids[i] = fields[i].id;
        Map<String, Object> q = new LinkedHashMap<>();
        q.put("fields", Arrays.asList((Object[]) ids));
        new Call(c.getApplicationContext(), Protocol.MSG_CAR_DATA, Json.write(q), cb).start();
    }

    /** 小工具的內容有變（例如使用者改了設定）。最短間隔 30 秒，過於頻繁會被忽略。 */
    public static void widgetChanged(Context c, String widgetId) {
        Map<String, Object> q = new LinkedHashMap<>();
        q.put("widget", widgetId);
        new Call(c.getApplicationContext(), Protocol.MSG_CHANGED, Json.write(q), null).start();
    }

    /** 小工具程序：必須同時提供入口，並且是定義該權限的那個套件，避免連到冒充的 App。 */
    private static ComponentName host(Context c) {
        PackageManager pm = c.getPackageManager();
        try {
            String owner = pm.getPermissionInfo(Protocol.PERMISSION_BIND, 0).packageName;
            List<ResolveInfo> l = pm.queryIntentServices(new Intent(Protocol.ACTION_CAR_DATA).setPackage(owner), 0);
            if (!l.isEmpty()) return new ComponentName(l.get(0).serviceInfo.packageName, l.get(0).serviceInfo.name);
        } catch (PackageManager.NameNotFoundException ignored) { }
        return null;
    }

    private static final class Call implements ServiceConnection, Handler.Callback {
        final Context app; final int what; final String json; final Callback cb;
        final Handler h = new Handler(Looper.getMainLooper(), this);
        boolean bound, done;

        Call(Context app, int what, String json, Callback cb) { this.app = app; this.what = what; this.json = json; this.cb = cb; }

        void start() {
            ComponentName host = host(app);
            if (host == null) { finish(null, "unavailable"); return; }
            h.postDelayed(() -> finish(null, "unavailable"), 3000);
            try { bound = app.bindService(new Intent().setComponent(host), this, Context.BIND_AUTO_CREATE); } catch (SecurityException e) { bound = false; }
            if (!bound) { bound = true; finish(null, "unavailable"); }           // bindService 回傳 false 仍須 unbind，否則連線會外洩
        }
        @Override public void onServiceConnected(ComponentName n, IBinder b) {
            if (done) return;
            Message m = Message.obtain(null, what);
            Bundle d = new Bundle();
            d.putString(Protocol.KEY_JSON, json);
            m.setData(d);
            m.replyTo = new Messenger(h);
            try { new Messenger(b).send(m); } catch (RemoteException e) { finish(null, "unavailable"); return; }
            if (cb == null) finish(null, null);
        }
        @Override public void onServiceDisconnected(ComponentName n) { finish(null, "unavailable"); }

        @SuppressWarnings("unchecked")
        @Override public boolean handleMessage(Message m) {
            if (m.what != Protocol.MSG_CAR_DATA_REPLY) return true;
            try {
                Map<String, Object> r = Json.parseObject(m.getData().getString(Protocol.KEY_JSON));
                Object e = r.get("error"), car = r.get("car");
                finish(car instanceof Map ? (Map<String, Object>) car : null, e instanceof String ? (String) e : null);
            } catch (Json.BadJson e) { finish(null, "unavailable"); }
            return true;
        }
        private void finish(Map<String, Object> car, String error) {
            if (done) return;
            done = true;
            h.removeCallbacksAndMessages(null);
            if (bound) try { app.unbindService(this); } catch (IllegalArgumentException ignored) { }
            if (cb != null) h.post(() -> cb.onResult(new CarData(car), error));
        }
    }
}
