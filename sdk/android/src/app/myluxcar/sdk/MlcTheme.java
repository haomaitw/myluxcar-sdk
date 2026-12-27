package app.myluxcar.sdk;

import android.content.Context;
import android.content.res.Configuration;

/** App 畫面使用的色彩與字級，與中控一致。數值單位為 px。 */
public final class MlcTheme {
    public final boolean dark;
    public final int background, card, control, hairline, text, textSecondary, accent, onAccent, ok, critical;

    /** 頁面標題、重要數值、按鈕與列標題、說明。 */
    public static final int TITLE = 44, KEY = 38, CONTROL = 32, BODY = 28;
    public static final int RADIUS_CARD = 30, RADIUS_BUTTON = 14;
    /** 最小觸控高度，以及主要按鍵高度。 */
    public static final int TOUCH_MIN = 72, BUTTON = 104;

    private MlcTheme(boolean d) {
        dark = d;
        background = d ? 0xFF0B0E13 : 0xFFE5E9EE;
        card = d ? 0xFF11151C : 0xFFF0F3F6;
        control = d ? 0xFF222934 : 0xFFE2E7ED;
        hairline = d ? 0xFF2A303B : 0xFFD4DAE2;
        text = d ? 0xFFF2F2F5 : 0xFF141A22;
        textSecondary = d ? 0xFFBDBCC5 : 0xFF4A5363;
        accent = d ? 0xFF0A84EC : 0xFF0A6FD0;
        onAccent = 0xFFFFFFFF;
        ok = d ? 0xFF3BD16F : 0xFF18733F;
        critical = d ? 0xFFFF5A5F : 0xFFB3262C;
    }

    public static MlcTheme of(Context c) {
        return new MlcTheme((c.getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK) != Configuration.UI_MODE_NIGHT_NO);
    }
}
