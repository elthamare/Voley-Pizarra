package com.ithmn.voleypizarra;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

public class MainActivity extends Activity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Ui.bg(this));
        Ui.pad(root, 24, this);

        TextView title = new TextView(this);
        title.setText("🏐 Voley Pizarra");
        title.setTextSize(32);
        title.setTextColor(Ui.fg(this));
        title.setGravity(Gravity.CENTER);
        title.setPadding(0, Ui.dp(this, 32), 0, Ui.dp(this, 8));
        root.addView(title);

        TextView sub = new TextView(this);
        sub.setText("Marcador, pizarra de jugadas y técnica");
        sub.setTextSize(16);
        sub.setTextColor(Ui.muted(this));
        sub.setGravity(Gravity.CENTER);
        sub.setPadding(0, 0, 0, Ui.dp(this, 32));
        root.addView(sub);

        Button score = Ui.button(this, "📊  Marcador", Color.parseColor("#1565C0"));
        score.setTextSize(24);
        score.setOnClickListener(v -> startActivity(new Intent(this, ScoreActivity.class)));
        root.addView(score, Ui.lp(LinearLayout.LayoutParams.MATCH_PARENT, Ui.dp(this, 96), 0, 8, this));

        Button board = Ui.button(this, "📋  Pizarra de jugadas", Color.parseColor("#2E7D32"));
        board.setTextSize(24);
        board.setOnClickListener(v -> startActivity(new Intent(this, BoardActivity.class)));
        root.addView(board, Ui.lp(LinearLayout.LayoutParams.MATCH_PARENT, Ui.dp(this, 96), 0, 8, this));

        Button technique = Ui.button(this, "🏐  Técnica", Color.parseColor("#6A1B9A"));
        technique.setTextSize(24);
        technique.setOnClickListener(v -> startActivity(new Intent(this, TechniqueActivity.class)));
        root.addView(technique, Ui.lp(LinearLayout.LayoutParams.MATCH_PARENT, Ui.dp(this, 96), 0, 8, this));

        setContentView(root);
    }
}
