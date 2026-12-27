package {{PKG}};

import android.app.Activity;
import android.os.Bundle;
import android.widget.LinearLayout;

import app.myluxcar.sdk.MlcTheme;
import app.myluxcar.sdk.MlcViews;

/** App 本身的畫面。設定變更後，以 CarDataClient.widgetChanged 通知桌面更新小工具。 */
public final class MainActivity extends Activity {
    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        MlcViews v = new MlcViews(this);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(48, 40, 48, 40);
        root.setBackgroundColor(v.t.background);
        root.addView(v.text("{{NAME}}", MlcTheme.TITLE, v.t.text, true));
        setContentView(root);
    }
}
