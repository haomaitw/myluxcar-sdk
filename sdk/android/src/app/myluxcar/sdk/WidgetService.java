package app.myluxcar.sdk;

import android.app.Service;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.IBinder;
import android.os.Message;
import android.os.Messenger;
import android.os.RemoteException;
import android.util.Log;

/**
 * 小工具入口。繼承後實作 {@link #onUpdate}，在 AndroidManifest.xml 宣告並要求 {@link Protocol#PERMISSION_BIND}。
 *
 * onUpdate 在背景執行緒執行，必須在 2 秒內回傳；請先把資料備妥，不要在裡面等待網路。
 * 桌面只在需要內容時連線，取得後隨即中斷，所以這個 Service 不會常駐。
 */
public abstract class WidgetService extends Service {
    private HandlerThread thread;
    private Messenger messenger;

    /** 回傳要顯示的內容；回傳 null 表示目前無法提供。 */
    protected abstract WidgetContent onUpdate(WidgetRequest request) throws Exception;

    @Override public final IBinder onBind(Intent intent) {
        if (thread == null) {
            thread = new HandlerThread("mlc-widget", android.os.Process.THREAD_PRIORITY_BACKGROUND);
            thread.start();
            messenger = new Messenger(new Handler(thread.getLooper(), this::handle));
        }
        return messenger.getBinder();
    }

    @Override public int onStartCommand(Intent intent, int flags, int startId) { stopSelf(startId); return START_NOT_STICKY; }

    @Override public void onDestroy() {
        if (thread != null) thread.quitSafely();
        super.onDestroy();
    }

    private boolean handle(Message m) {
        if (m.what != Protocol.MSG_UPDATE || m.replyTo == null) return true;
        String json = null;
        try {
            WidgetContent c = onUpdate(WidgetRequest.fromJson(m.getData().getString(Protocol.KEY_JSON)));
            if (c != null) json = c.toJson();
        } catch (Exception e) { Log.w("MlcWidget", "更新失敗", e); }
        Message r = Message.obtain(null, Protocol.MSG_CONTENT, m.arg1, 0);
        Bundle b = new Bundle();
        b.putString(Protocol.KEY_JSON, json);
        r.setData(b);
        try { m.replyTo.send(r); } catch (RemoteException ignored) { }
        return true;
    }
}
