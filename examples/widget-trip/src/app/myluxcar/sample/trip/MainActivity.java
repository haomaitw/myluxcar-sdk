package app.myluxcar.sample.trip;

import android.app.Activity;
import android.os.Bundle;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import app.myluxcar.sdk.CarDataClient;
import app.myluxcar.sdk.MlcTheme;
import app.myluxcar.sdk.MlcViews;

/** 選擇目標里程。儀表小工具不可操作，設定一律在這個畫面完成。 */
public final class MainActivity extends Activity {
    private static final int[] KM = {20, 40, 60, 100};
    private final TextView[] options = new TextView[KM.length];
    private MlcViews v;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        v = new MlcViews(this);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(48, 40, 48, 40);
        root.setBackgroundColor(v.t.background);
        root.addView(v.text("目標里程", MlcTheme.TITLE, v.t.text, true));
        LinearLayout card = v.card(), row = new LinearLayout(this);
        for (int i = 0; i < KM.length; i++) {
            final int km = KM[i];
            options[i] = v.button(km + " km", false, () -> choose(km));
            row.addView(options[i], MlcViews.lp(0, 88, 1, i == 0 ? 0 : 16, 0));
        }
        card.addView(row);
        root.addView(card, MlcViews.lp(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 0, 32));
        setContentView(root);
        mark(getSharedPreferences(Widgets.PREFS, MODE_PRIVATE).getInt(Widgets.KEY, Widgets.DEFAULT_KM));
    }
    private void choose(int km) {
        getSharedPreferences(Widgets.PREFS, MODE_PRIVATE).edit().putInt(Widgets.KEY, km).apply();
        mark(km);
        CarDataClient.widgetChanged(this, "goal");
    }
    private void mark(int km) { for (int i = 0; i < KM.length; i++) v.selected(options[i], KM[i] == km); }
}
