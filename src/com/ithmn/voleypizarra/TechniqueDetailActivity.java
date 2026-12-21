package com.ithmn.voleypizarra;

import android.app.Activity;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/** Ficha de una acción de técnica: cabecera y pasos con ilustración. */
public class TechniqueDetailActivity extends Activity {
    public static final String EXTRA_INDEX = "technique_index";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        int index = getIntent().getIntExtra(EXTRA_INDEX, 0);
        if (index < 0 || index >= TechniqueData.ACTIONS.length) index = 0;
        TechniqueData.Action a = TechniqueData.ACTIONS[index];
        setTitle(a.title);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Ui.bg(this));
        Ui.pad(root, 16, this);

        // Cabecera con ilustración grande
        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.VERTICAL);
        header.setBackground(Ui.roundedStroke(Ui.card(this), a.color, 14, this));
        header.setPadding(Ui.dp(this, 12), Ui.dp(this, 8), Ui.dp(this, 12), Ui.dp(this, 12));

        LinearLayout.LayoutParams heroLp = new LinearLayout.LayoutParams(
                Ui.dp(this, 280), Ui.dp(this, 420));
        heroLp.gravity = Gravity.CENTER_HORIZONTAL;
        header.addView(Ui.image(this, a.heroImage, a.title), heroLp);

        TextView title = new TextView(this);
        title.setText(a.title);
        title.setTextSize(28);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setTextColor(Ui.fg(this));
        title.setGravity(Gravity.CENTER);
        header.addView(title);

        TextView sub = new TextView(this);
        sub.setText(a.subtitle);
        sub.setTextSize(15);
        sub.setTextColor(Ui.muted(this));
        sub.setGravity(Gravity.CENTER);
        header.addView(sub);

        root.addView(header, Ui.lp(LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT, 0, 6, this));

        // Pasos numerados con ilustración
        for (int i = 0; i < a.steps.length; i++) {
            TechniqueData.Step step = a.steps[i];

            LinearLayout card = new LinearLayout(this);
            card.setOrientation(LinearLayout.VERTICAL);
            card.setBackground(Ui.rounded(Ui.card(this), 12, this));
            card.setPadding(Ui.dp(this, 14), Ui.dp(this, 10), Ui.dp(this, 14), Ui.dp(this, 14));

            LinearLayout.LayoutParams artLp = new LinearLayout.LayoutParams(
                    Ui.dp(this, 260), Ui.dp(this, 390));
            artLp.gravity = Gravity.CENTER_HORIZONTAL;
            card.addView(Ui.image(this, step.image, step.title), artLp);

            TextView stepTitle = new TextView(this);
            stepTitle.setText((i + 1) + ". " + step.title);
            stepTitle.setTextSize(19);
            stepTitle.setTypeface(Typeface.DEFAULT_BOLD);
            stepTitle.setTextColor(a.color);
            stepTitle.setPadding(0, Ui.dp(this, 6), 0, Ui.dp(this, 4));
            card.addView(stepTitle);

            TextView stepText = new TextView(this);
            stepText.setText(step.text);
            stepText.setTextSize(16);
            stepText.setLineSpacing(0, 1.15f);
            stepText.setTextColor(Ui.fg(this));
            card.addView(stepText);

            root.addView(card, Ui.lp(LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT, 0, 6, this));
        }

        // Clave / error típico
        LinearLayout tip = new LinearLayout(this);
        tip.setOrientation(LinearLayout.VERTICAL);
        tip.setBackground(Ui.roundedStroke(Ui.card(this), a.color, 12, this));
        tip.setPadding(Ui.dp(this, 14), Ui.dp(this, 12), Ui.dp(this, 14), Ui.dp(this, 14));

        TextView tipTitle = new TextView(this);
        tipTitle.setText("💡 " + a.tipTitle);
        tipTitle.setTextSize(18);
        tipTitle.setTypeface(Typeface.DEFAULT_BOLD);
        tipTitle.setTextColor(a.color);
        tip.addView(tipTitle);

        TextView tipText = new TextView(this);
        tipText.setText(a.tip);
        tipText.setTextSize(16);
        tipText.setLineSpacing(0, 1.15f);
        tipText.setTextColor(Ui.fg(this));
        tipText.setPadding(0, Ui.dp(this, 4), 0, 0);
        tip.addView(tipText);

        root.addView(tip, Ui.lp(LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT, 0, 6, this));

        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(Ui.bg(this));
        scroll.addView(root);
        setContentView(scroll);
    }
}
