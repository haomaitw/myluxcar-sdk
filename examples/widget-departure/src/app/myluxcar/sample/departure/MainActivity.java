package app.myluxcar.sample.departure;

import android.app.Activity;
import android.os.Bundle;
import android.view.Gravity;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import app.myluxcar.sdk.CarDataClient;
import app.myluxcar.sdk.MlcTheme;
import app.myluxcar.sdk.MlcViews;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

/** 設定出發時間。 */
public final class MainActivity extends Activity {
    private static final int W = ViewGroup.LayoutParams.WRAP_CONTENT, M = ViewGroup.LayoutParams.MATCH_PARENT;
    private TextView time;
    private long at;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        at = getSharedPreferences(Widgets.PREFS, MODE_PRIVATE).getLong(Widgets.KEY, 0);
        if (at * 1000 < System.currentTimeMillis()) at = nextHour();

        MlcViews v = new MlcViews(this);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(48, 40, 48, 40);
        root.setBackgroundColor(v.t.background);
        root.addView(v.text("出發時間", MlcTheme.TITLE, v.t.text, true));

        LinearLayout card = v.card();
        time = v.text("", 96, v.t.text, false);
        time.setGravity(Gravity.CENTER);
        card.addView(time, MlcViews.lp(M, W, 0, 0, 0));
        LinearLayout row = new LinearLayout(this);
        row.addView(v.button("提前 15 分鐘", false, () -> move(-900)), MlcViews.lp(0, 88, 1, 0, 0));
        row.addView(v.button("延後 15 分鐘", false, () -> move(900)), MlcViews.lp(0, 88, 1, 24, 0));
        card.addView(row, MlcViews.lp(M, W, 0, 0, 28));
        root.addView(card, MlcViews.lp(M, W, 0, 0, 32));
        root.addView(v.button("儲存", true, this::save), MlcViews.lp(M, W, 0, 0, 32));
        setContentView(root);
        show();
    }
    private static long nextHour() {
        Calendar c = Calendar.getInstance();
        c.add(Calendar.HOUR_OF_DAY, 1); c.set(Calendar.MINUTE, 0); c.set(Calendar.SECOND, 0);
        return c.getTimeInMillis() / 1000;
    }
    private void move(int s) { if ((at + s) * 1000 > System.currentTimeMillis()) { at += s; show(); } }
    private void show() { time.setText(new SimpleDateFormat("HH:mm", Locale.ROOT).format(new Date(at * 1000))); }
    private void save() {
        getSharedPreferences(Widgets.PREFS, MODE_PRIVATE).edit().putLong(Widgets.KEY, at).apply();
        CarDataClient.widgetChanged(this, "departure");
        finish();
    }
}
