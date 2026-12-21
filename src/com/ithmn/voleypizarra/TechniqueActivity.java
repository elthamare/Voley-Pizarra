package com.ithmn.voleypizarra;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/** Apartado «Técnica»: lista de las 6 acciones, cada una con su ficha. */
public class TechniqueActivity extends Activity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Ui.bg(this));
        Ui.pad(root, 16, this);

        TextView title = new TextView(this);
        title.setText("🏐 Técnica");
        title.setTextSize(28);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setTextColor(Ui.fg(this));
        title.setPadding(0, Ui.dp(this, 8), 0, Ui.dp(this, 4));
        root.addView(title);

        TextView sub = new TextView(this);
        sub.setText("Las acciones del voley paso a paso, con ilustraciones.");
        sub.setTextSize(15);
        sub.setTextColor(Ui.muted(this));
        sub.setPadding(0, 0, 0, Ui.dp(this, 16));
        root.addView(sub);

        for (int i = 0; i < TechniqueData.ACTIONS.length; i++) {
            final int index = i;
            TechniqueData.Action a = TechniqueData.ACTIONS[i];

            LinearLayout card = new LinearLayout(this);
            card.setOrientation(LinearLayout.HORIZONTAL);
            card.setGravity(Gravity.CENTER_VERTICAL);
            card.setBackground(Ui.roundedStroke(Ui.card(this), a.color, 12, this));
            card.setPadding(Ui.dp(this, 8), Ui.dp(this, 8), Ui.dp(this, 12), Ui.dp(this, 8));
            card.setClickable(true);
            card.setOnClickListener(v -> {
                Intent intent = new Intent(this, TechniqueDetailActivity.class);
                intent.putExtra(TechniqueDetailActivity.EXTRA_INDEX, index);
                startActivity(intent);
            });

            TechniqueView art = new TechniqueView(this, a.heroPoseId, a.color);
            card.addView(art, new LinearLayout.LayoutParams(Ui.dp(this, 84), Ui.dp(this, 84)));

            LinearLayout texts = new LinearLayout(this);
            texts.setOrientation(LinearLayout.VERTICAL);
            texts.setPadding(Ui.dp(this, 12), 0, 0, 0);

            TextView name = new TextView(this);
            name.setText(a.title);
            name.setTextSize(21);
            name.setTypeface(Typeface.DEFAULT_BOLD);
            name.setTextColor(Ui.fg(this));
            texts.addView(name);

            TextView desc = new TextView(this);
            desc.setText(a.subtitle + " · " + a.steps.length + " pasos");
            desc.setTextSize(14);
            desc.setTextColor(Ui.muted(this));
            texts.addView(desc);

            card.addView(texts, new LinearLayout.LayoutParams(
                    0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

            TextView chevron = new TextView(this);
            chevron.setText("›");
            chevron.setTextSize(28);
            chevron.setTextColor(a.color);
            card.addView(chevron);

            root.addView(card, Ui.lp(LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT, 0, 6, this));
        }

        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(Ui.bg(this));
        scroll.addView(root);
        setContentView(scroll);
    }
}
