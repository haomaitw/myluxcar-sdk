package app.myluxcar.sample.parking;

import android.app.Activity;
import android.content.SharedPreferences;
import android.graphics.drawable.ColorDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import app.myluxcar.sdk.CarDataClient;
import app.myluxcar.sdk.CarField;
import app.myluxcar.sdk.MlcTheme;
import app.myluxcar.sdk.MlcViews;

/**
 * 停車計時。示範：半屏與全螢幕共用版面、深淺色、最小必要的資料、畫面看不見時完全停止。
 * 只記開始時間，不需要在背景計時，因此下電或關閉 App 後不耗電，回來時時間仍正確。
 */
public final class MainActivity extends Activity {
    private static final int W = ViewGroup.LayoutParams.WRAP_CONTENT, M = ViewGroup.LayoutParams.MATCH_PARENT;
    private final Handler h = new Handler(Looper.getMainLooper());
    private final Runnable tick = this::tick;
    private SharedPreferences sp;
    private TextView elapsed, fee, rate, battery, main;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        sp = getSharedPreferences("parking", MODE_PRIVATE);
        MlcViews v = new MlcViews(this);
        getWindow().setBackgroundDrawable(new ColorDrawable(v.t.background));
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(48, 40, 48, 40);
        root.addView(v.text("停車計時", MlcTheme.TITLE, v.t.text, true));

        LinearLayout top = v.card(), line = new LinearLayout(this);
        line.setGravity(Gravity.BOTTOM);
        LinearLayout a = column(v, "已停放", elapsed = v.text("", 96, v.t.text, false));
        LinearLayout f = column(v, "預估費用", fee = v.text("", 96, v.t.text, false));
        line.addView(a, MlcViews.lp(0, W, 1, 0, 0));
        line.addView(f, MlcViews.lp(0, W, 1, 24, 0));
        top.addView(line);
        battery = v.text("", MlcTheme.BODY, v.t.textSecondary, false);
        top.addView(battery, MlcViews.lp(M, W, 0, 0, 12));
        root.addView(top, MlcViews.lp(M, W, 0, 0, 28));

        LinearLayout set = v.card();
        set.setOrientation(LinearLayout.HORIZONTAL);
        set.setGravity(Gravity.CENTER_VERTICAL);
        rate = v.text("", MlcTheme.CONTROL, v.t.text, false);
        set.addView(rate, MlcViews.lp(0, W, 1, 0, 0));
        set.addView(v.button("減 10 元", false, () -> rate(-10)), MlcViews.lp(180, MlcTheme.TOUCH_MIN, 0, 0, 0));
        set.addView(v.button("加 10 元", false, () -> rate(10)), MlcViews.lp(180, MlcTheme.TOUCH_MIN, 0, 16, 0));
        root.addView(set, MlcViews.lp(M, W, 0, 0, 24));

        main = v.button("", true, this::toggle);
        root.addView(main, MlcViews.lp(M, W, 0, 0, 28));
        ScrollView s = new ScrollView(this);                                    // 半屏高度不足時可捲動，不裁切
        s.addView(root);
        setContentView(s);
    }
    private static LinearLayout column(MlcViews v, String label, TextView value) {
        LinearLayout l = new LinearLayout(value.getContext());
        l.setOrientation(LinearLayout.VERTICAL);
        l.addView(v.text(label, MlcTheme.BODY, v.t.textSecondary, false));
        value.setSingleLine();
        value.setAutoSizeTextTypeUniformWithConfiguration(MlcTheme.TITLE, 96, 4, android.util.TypedValue.COMPLEX_UNIT_PX);
        l.addView(value, MlcViews.lp(M, 124, 0, 0, 0));
        return l;
    }

    @Override protected void onStart() { super.onStart(); tick(); }
    @Override protected void onStop() { h.removeCallbacks(tick); super.onStop(); }

    /** 畫面看得見時，每到整分更新一次。 */
    private void tick() {
        h.removeCallbacks(tick);
        long start = sp.getLong("start", 0), now = System.currentTimeMillis() / 1000;
        int per = sp.getInt("rate", 40), soc = sp.getInt("soc", -1);
        elapsed.setText(start == 0 ? "--" : ParkingFee.clock(now - start));
        fee.setText(start == 0 ? "--" : ParkingFee.fee(now - start, per) + " 元");
        rate.setText("每小時 " + per + " 元");
        battery.setText(start == 0 ? "尚未開始計時" : soc < 0 ? "開始時電量 --" : "開始時電量 " + soc + "%");
        main.setText(start == 0 ? "開始計時" : "結束計時");
        if (start != 0) h.postDelayed(tick, 60_000 - Math.floorMod(System.currentTimeMillis() - start * 1000, 60_000L) + 50);
    }
    private void rate(int d) { sp.edit().putInt("rate", Math.max(0, Math.min(500, sp.getInt("rate", 40) + d))).apply(); tick(); }
    private void toggle() {
        if (sp.getLong("start", 0) != 0) { sp.edit().remove("start").remove("soc").apply(); tick(); return; }
        final long start = System.currentTimeMillis() / 1000;
        sp.edit().putLong("start", start).remove("soc").apply();
        tick();
        CarDataClient.read(this, (car, error) -> {
            Integer soc = car.integer(CarField.BATTERY);
            if (soc != null && sp.getLong("start", 0) == start) { sp.edit().putInt("soc", soc).apply(); if (!isDestroyed()) tick(); }
        }, CarField.BATTERY);
    }
}
