package com.ithmn.voleypizarra;

import android.app.Activity;
import android.content.Context;
import android.content.res.Configuration;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;

/** Utilidades de interfaz programática y tema claro/oscuro. */
public class Ui {
    public static int dp(Context c, float v) {
        return Math.round(v * c.getResources().getDisplayMetrics().density);
    }

    public static boolean isDark(Context c) {
        int mode = c.getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK;
        return mode == Configuration.UI_MODE_NIGHT_YES;
    }

    public static int bg(Context c) { return isDark(c) ? Color.parseColor("#121212") : Color.parseColor("#FAFAFA"); }
    public static int fg(Context c) { return isDark(c) ? Color.parseColor("#EEEEEE") : Color.parseColor("#212121"); }
    public static int muted(Context c) { return isDark(c) ? Color.parseColor("#B0B0B0") : Color.parseColor("#616161"); }
    public static int card(Context c) { return isDark(c) ? Color.parseColor("#1E1E1E") : Color.WHITE; }
    public static int accent() { return Color.parseColor("#1565C0"); }

    /** Color de texto legible sobre un fondo dado. */
    public static int onColor(int color) {
        double lum = (0.299 * Color.red(color) + 0.587 * Color.green(color) + 0.114 * Color.blue(color)) / 255.0;
        return lum > 0.6 ? Color.parseColor("#212121") : Color.WHITE;
    }

    public static GradientDrawable rounded(int fill, float radiusDp, Context c) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(fill);
        d.setCornerRadius(dp(c, radiusDp));
        return d;
    }

    public static GradientDrawable roundedStroke(int fill, int stroke, float radiusDp, Context c) {
        GradientDrawable d = rounded(fill, radiusDp, c);
        d.setStroke(dp(c, 2), stroke);
        return d;
    }

    public static Button button(Activity a, String text, int fill) {
        Button b = new Button(a);
        b.setText(text);
        b.setAllCaps(false);
        b.setTextColor(onColor(fill));
        b.setBackground(rounded(fill, 10, a));
        b.setPadding(dp(a, 12), dp(a, 8), dp(a, 12), dp(a, 8));
        return b;
    }

    /** Ilustración de técnica desde res/drawable-nodpi, sin deformar. */
    public static ImageView image(Context c, String drawableName, String description) {
        ImageView v = new ImageView(c);
        int id = c.getResources().getIdentifier(drawableName, "drawable", c.getPackageName());
        if (id != 0) v.setImageResource(id);
        v.setScaleType(ImageView.ScaleType.FIT_CENTER);
        v.setAdjustViewBounds(true);
        v.setContentDescription(description);
        return v;
    }

    public static LinearLayout.LayoutParams lp(int w, int h, float weight, int marginDp, Context c) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(w, h, weight);
        int m = dp(c, marginDp);
        p.setMargins(m, m, m, m);
        return p;
    }

    public static void pad(View v, int dpAll, Context c) {
        int p = dp(c, dpAll);
        v.setPadding(p, p, p, p);
    }
}
