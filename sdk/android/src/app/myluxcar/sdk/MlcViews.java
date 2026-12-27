package app.myluxcar.sdk;

import android.content.Context;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

/** App 畫面常用元件：卡片、文字、按鍵。選用；也可以自行繪製，只要符合設計準則。 */
public final class MlcViews {
    private final Context c;
    public final MlcTheme t;

    public MlcViews(Context c) { this.c = c; t = MlcTheme.of(c); }

    public GradientDrawable shape(int color, int radius, int strokeWidth, int stroke) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color); d.setCornerRadius(radius);
        if (strokeWidth > 0) d.setStroke(strokeWidth, stroke);
        return d;
    }
    public TextView text(String s, int px, int color, boolean medium) {
        TextView v = new TextView(c);
        v.setText(s); v.setTextSize(TypedValue.COMPLEX_UNIT_PX, px); v.setTextColor(color);
        v.setTypeface(medium ? Typeface.create("sans-serif-medium", Typeface.NORMAL) : Typeface.DEFAULT);
        return v;
    }
    public LinearLayout card() {
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setPadding(36, 32, 36, 32);
        l.setBackground(shape(t.card, MlcTheme.RADIUS_CARD, t.dark ? 0 : 2, t.hairline));
        return l;
    }
    /** 按下時立即變深並略微下陷；放開時執行。 */
    public TextView button(String label, boolean primary, Runnable action) {
        TextView v = text(label, MlcTheme.CONTROL, primary ? t.onAccent : t.text, true);
        v.setGravity(Gravity.CENTER);
        v.setMinHeight(primary ? MlcTheme.BUTTON : MlcTheme.TOUCH_MIN);
        v.setPadding(28, 0, 28, 0);
        v.setBackground(shape(primary ? t.accent : t.control, MlcTheme.RADIUS_BUTTON, 0, 0));
        v.setOnClickListener(x -> action.run());
        v.setOnTouchListener((x, e) -> {
            int a = e.getActionMasked();
            if (a == MotionEvent.ACTION_DOWN) { x.setAlpha(0.7f); x.setScaleX(0.97f); x.setScaleY(0.97f); }
            else if (a == MotionEvent.ACTION_UP || a == MotionEvent.ACTION_CANCEL) x.animate().alpha(1f).scaleX(1f).scaleY(1f).setDuration(120).start();
            return false;
        });
        return v;
    }
    /** 選中的選項以主要文字色外框標示。 */
    public void selected(View v, boolean on) { v.setBackground(shape(t.control, MlcTheme.RADIUS_BUTTON, on ? 3 : 0, t.text)); }

    public static LinearLayout.LayoutParams lp(int w, int h, float weight, int left, int top) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(w, h, weight);
        p.leftMargin = left; p.topMargin = top;
        return p;
    }
}
