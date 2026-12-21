package com.ithmn.voleypizarra;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.os.Bundle;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

public class ScoreActivity extends Activity {
    static final String PREFS = "match";
    static final int[] PALETTE = {
            Color.parseColor("#1565C0"), // azul
            Color.parseColor("#C62828"), // rojo
            Color.parseColor("#2E7D32"), // verde
            Color.parseColor("#EF6C00"), // naranja
            Color.parseColor("#6A1B9A"), // morado
            Color.parseColor("#AD1457"), // rosa
            Color.parseColor("#00838F"), // turquesa
            Color.parseColor("#F9A825"), // amarillo
            Color.parseColor("#37474F"), // gris azulado
            Color.parseColor("#4E342E"), // marrón
    };
    static final String[] PALETTE_NAMES = {
            "Azul", "Rojo", "Verde", "Naranja", "Morado",
            "Rosa", "Turquesa", "Amarillo", "Gris", "Marrón"
    };

    private Match match;
    private boolean vibration = true;

    // Vistas del marcador
    private TextView headerView, historyView;
    private TextView[] nameViews = new TextView[2];
    private TextView[] pointViews = new TextView[2];
    private TextView[] setsViews = new TextView[2];
    private LinearLayout[] panels = new LinearLayout[2];
    private Button undoBtn;
    private Button[] minusBtns = new Button[2];

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        SharedPreferences p = getSharedPreferences(PREFS, MODE_PRIVATE);
        vibration = p.getBoolean("vibration", true);
        if (p.getBoolean("exists", false)) {
            match = new Match(p.getInt("format", 3),
                    p.getString("nameA", "Equipo A"), p.getString("nameB", "Equipo B"),
                    p.getInt("colorA", PALETTE[0]), p.getInt("colorB", PALETTE[1]));
            match.loadPoints(p.getString("points", ""));
            showMatch();
        } else {
            showConfig(null);
        }
    }

    private void save() {
        SharedPreferences.Editor e = getSharedPreferences(PREFS, MODE_PRIVATE).edit();
        e.putBoolean("vibration", vibration);
        if (match != null) {
            e.putBoolean("exists", true);
            e.putInt("format", match.format);
            e.putString("nameA", match.names[0]);
            e.putString("nameB", match.names[1]);
            e.putInt("colorA", match.colors[0]);
            e.putInt("colorB", match.colors[1]);
            e.putString("points", match.pointsToString());
        }
        e.apply();
    }

    private void vibrate(long[] pattern) {
        if (!vibration) return;
        Vibrator v = (Vibrator) getSystemService(Context.VIBRATOR_SERVICE);
        if (v != null && v.hasVibrator()) {
            v.vibrate(VibrationEffect.createWaveform(pattern, -1));
        }
    }

    // ---------- Configuración de partido nuevo ----------

    private void showConfig(Match previous) {
        final int[] format = {previous != null ? previous.format : 3};
        final int[] chosenColors = {
                previous != null ? previous.colors[0] : PALETTE[0],
                previous != null ? previous.colors[1] : PALETTE[1]};

        ScrollView scroll = new ScrollView(this);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Ui.bg(this));
        Ui.pad(root, 20, this);
        scroll.addView(root);

        TextView title = new TextView(this);
        title.setText("Nuevo partido");
        title.setTextSize(28);
        title.setTextColor(Ui.fg(this));
        root.addView(title);

        TextView formatLabel = label("Formato");
        root.addView(formatLabel);
        LinearLayout formatRow = new LinearLayout(this);
        formatRow.setOrientation(LinearLayout.HORIZONTAL);
        Button b3 = Ui.button(this, "Al mejor de 3 sets", Ui.card(this));
        Button b5 = Ui.button(this, "Al mejor de 5 sets", Ui.card(this));
        Runnable refreshFormat = () -> {
            styleToggle(b3, format[0] == 3);
            styleToggle(b5, format[0] == 5);
        };
        b3.setOnClickListener(v -> { format[0] = 3; refreshFormat.run(); });
        b5.setOnClickListener(v -> { format[0] = 5; refreshFormat.run(); });
        refreshFormat.run();
        formatRow.addView(b3, Ui.lp(0, Ui.dp(this, 56), 1, 4, this));
        formatRow.addView(b5, Ui.lp(0, Ui.dp(this, 56), 1, 4, this));
        root.addView(formatRow);

        EditText[] nameInputs = new EditText[2];
        String[] defaults = {"Equipo A", "Equipo B"};
        for (int t = 0; t < 2; t++) {
            final int team = t;
            root.addView(label("Equipo " + (t == 0 ? "A" : "B")));
            EditText input = new EditText(this);
            input.setText(previous != null ? previous.names[t] : defaults[t]);
            input.setSingleLine(true);
            input.setTextColor(Ui.fg(this));
            input.setHintTextColor(Ui.muted(this));
            nameInputs[t] = input;
            root.addView(input, Ui.lp(LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT, 0, 4, this));

            LinearLayout palette = new LinearLayout(this);
            palette.setOrientation(LinearLayout.HORIZONTAL);
            Button[] swatches = new Button[PALETTE.length];
            for (int i = 0; i < PALETTE.length; i++) {
                final int color = PALETTE[i];
                Button s = new Button(this);
                s.setContentDescription(PALETTE_NAMES[i]);
                swatches[i] = s;
                s.setOnClickListener(v -> {
                    chosenColors[team] = color;
                    refreshSwatches(swatches, color);
                });
                palette.addView(s, Ui.lp(0, Ui.dp(this, 44), 1, 2, this));
            }
            refreshSwatches(swatches, chosenColors[t]);
            root.addView(palette);
        }

        Switch vibSwitch = new Switch(this);
        vibSwitch.setText("Vibración al sumar punto");
        vibSwitch.setTextColor(Ui.fg(this));
        vibSwitch.setChecked(vibration);
        vibSwitch.setPadding(0, Ui.dp(this, 16), 0, Ui.dp(this, 16));
        root.addView(vibSwitch);

        Button start = Ui.button(this, "Empezar partido", Ui.accent());
        start.setTextSize(20);
        start.setOnClickListener(v -> {
            String a = nameInputs[0].getText().toString().trim();
            String b = nameInputs[1].getText().toString().trim();
            if (a.isEmpty()) a = "Equipo A";
            if (b.isEmpty()) b = "Equipo B";
            vibration = vibSwitch.isChecked();
            match = new Match(format[0], a, b, chosenColors[0], chosenColors[1]);
            save();
            showMatch();
        });
        root.addView(start, Ui.lp(LinearLayout.LayoutParams.MATCH_PARENT, Ui.dp(this, 64), 0, 4, this));

        if (previous != null) {
            Button back = Ui.button(this, "Volver al partido en curso", Ui.card(this));
            back.setTextColor(Ui.fg(this));
            back.setOnClickListener(v -> showMatch());
            root.addView(back, Ui.lp(LinearLayout.LayoutParams.MATCH_PARENT, Ui.dp(this, 52), 0, 4, this));
        }

        setContentView(scroll);
    }

    private TextView label(String text) {
        TextView t = new TextView(this);
        t.setText(text);
        t.setTextSize(16);
        t.setTextColor(Ui.muted(this));
        t.setPadding(0, Ui.dp(this, 18), 0, Ui.dp(this, 6));
        return t;
    }

    private void styleToggle(Button b, boolean selected) {
        if (selected) {
            b.setBackground(Ui.rounded(Ui.accent(), 10, this));
            b.setTextColor(Color.WHITE);
        } else {
            b.setBackground(Ui.roundedStroke(Ui.card(this), Ui.muted(this), 10, this));
            b.setTextColor(Ui.fg(this));
        }
    }

    private void refreshSwatches(Button[] swatches, int chosen) {
        for (int i = 0; i < swatches.length; i++) {
            boolean sel = PALETTE[i] == chosen;
            swatches[i].setText(sel ? "✓" : "");
            swatches[i].setTextColor(Ui.onColor(PALETTE[i]));
            swatches[i].setBackground(sel
                    ? Ui.roundedStroke(PALETTE[i], Ui.fg(this), 8, this)
                    : Ui.rounded(PALETTE[i], 8, this));
        }
    }

    // ---------- Pantalla de partido ----------

    private void showMatch() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Ui.bg(this));
        Ui.pad(root, 12, this);

        headerView = new TextView(this);
        headerView.setTextSize(20);
        headerView.setTextColor(Ui.fg(this));
        headerView.setGravity(Gravity.CENTER);
        root.addView(headerView);

        historyView = new TextView(this);
        historyView.setTextSize(17);
        historyView.setTextColor(Ui.muted(this));
        historyView.setGravity(Gravity.CENTER);
        historyView.setPadding(0, Ui.dp(this, 2), 0, Ui.dp(this, 8));
        root.addView(historyView);

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        for (int t = 0; t < 2; t++) {
            final int team = t;
            LinearLayout panel = new LinearLayout(this);
            panel.setOrientation(LinearLayout.VERTICAL);
            panel.setGravity(Gravity.CENTER);
            panel.setBackground(Ui.rounded(match.colors[t], 16, this));
            panel.setClickable(true);
            panel.setOnClickListener(v -> onPoint(team));
            int on = Ui.onColor(match.colors[t]);

            TextView name = new TextView(this);
            name.setTextSize(24);
            name.setTextColor(on);
            name.setGravity(Gravity.CENTER);
            name.setPadding(Ui.dp(this, 8), Ui.dp(this, 16), Ui.dp(this, 8), 0);
            panel.addView(name);

            // Puntuación con botón «−» pequeño al lado para corregir
            // despistes; consume su propio toque y no suma.
            LinearLayout pointsRow = new LinearLayout(this);
            pointsRow.setOrientation(LinearLayout.HORIZONTAL);
            pointsRow.setGravity(Gravity.CENTER);
            TextView points = new TextView(this);
            points.setTextSize(110);
            points.setTextColor(on);
            points.setGravity(Gravity.CENTER);
            points.setIncludeFontPadding(false);
            pointsRow.addView(points);
            Button minus = new Button(this);
            minus.setText("−");
            minus.setTextSize(26);
            minus.setTextColor(on);
            minus.setAllCaps(false);
            minus.setMinWidth(0);
            minus.setMinimumWidth(0);
            minus.setMinHeight(0);
            minus.setMinimumHeight(0);
            minus.setPadding(0, 0, 0, Ui.dp(this, 4));
            minus.setBackground(Ui.rounded(
                    Color.argb(70, Color.red(on), Color.green(on), Color.blue(on)),
                    22, this));
            minus.setContentDescription("Restar un punto");
            minus.setOnClickListener(v -> onSubtract(team));
            pointsRow.addView(minus, Ui.lp(Ui.dp(this, 44), Ui.dp(this, 44), 0, 4, this));
            minusBtns[t] = minus;
            panel.addView(pointsRow);

            TextView sets = new TextView(this);
            sets.setTextSize(20);
            sets.setTextColor(on);
            sets.setGravity(Gravity.CENTER);
            sets.setPadding(0, 0, 0, Ui.dp(this, 16));
            panel.addView(sets);

            nameViews[t] = name;
            pointViews[t] = points;
            setsViews[t] = sets;
            panels[t] = panel;
            row.addView(panel, Ui.lp(0, LinearLayout.LayoutParams.MATCH_PARENT, 1, 6, this));
        }
        root.addView(row, Ui.lp(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1, 0, this));

        TextView hint = new TextView(this);
        hint.setText("Toca el panel para sumar · «−» resta un punto del set en curso");
        hint.setTextSize(14);
        hint.setTextColor(Ui.muted(this));
        hint.setGravity(Gravity.CENTER);
        hint.setPadding(0, Ui.dp(this, 8), 0, Ui.dp(this, 4));
        root.addView(hint);

        LinearLayout controls = new LinearLayout(this);
        controls.setOrientation(LinearLayout.HORIZONTAL);

        undoBtn = Ui.button(this, "↩ Deshacer", Color.parseColor("#EF6C00"));
        undoBtn.setTextSize(18);
        undoBtn.setOnClickListener(v -> {
            if (match.undo()) {
                save();
                refresh();
            }
        });
        controls.addView(undoBtn, Ui.lp(0, Ui.dp(this, 60), 1, 4, this));

        Button vibBtn = Ui.button(this, vibration ? "🔔 Vibración" : "🔕 Vibración", Ui.card(this));
        vibBtn.setTextColor(Ui.fg(this));
        vibBtn.setOnClickListener(v -> {
            vibration = !vibration;
            vibBtn.setText(vibration ? "🔔 Vibración" : "🔕 Vibración");
            save();
            if (vibration) vibrate(new long[]{0, 40});
        });
        controls.addView(vibBtn, Ui.lp(0, Ui.dp(this, 60), 1, 4, this));

        Button newBtn = Ui.button(this, "Nuevo partido", Ui.card(this));
        newBtn.setTextColor(Ui.fg(this));
        newBtn.setOnClickListener(v -> confirmNewMatch());
        controls.addView(newBtn, Ui.lp(0, Ui.dp(this, 60), 1, 4, this));

        root.addView(controls);
        setContentView(root);
        refresh();
    }

    private void onPoint(int team) {
        if (match.finished) {
            Toast.makeText(this, "El partido ya ha terminado", Toast.LENGTH_SHORT).show();
            return;
        }
        int result = match.addPoint(team);
        save();
        refresh();
        if (result == Match.MATCH_WON) {
            vibrate(new long[]{0, 120, 80, 120, 80, 250});
            int[] last = match.closedSets.get(match.closedSets.size() - 1);
            new AlertDialog.Builder(this)
                    .setTitle("🏆 ¡" + match.names[match.winner] + " gana el partido!")
                    .setMessage("Sets: " + match.setsA + " - " + match.setsB
                            + "\nÚltimo set: " + last[0] + " - " + last[1]
                            + "\n\n" + setsSummary())
                    .setPositiveButton("Partido nuevo", (d, w) -> showConfig(match))
                    .setNegativeButton("Ver marcador", null)
                    .show();
        } else if (result == Match.SET_WON) {
            vibrate(new long[]{0, 120, 80, 200});
            int[] last = match.closedSets.get(match.closedSets.size() - 1);
            int setWinner = last[0] > last[1] ? 0 : 1;
            new AlertDialog.Builder(this)
                    .setTitle("Set para " + match.names[setWinner])
                    .setMessage(last[0] + " - " + last[1]
                            + "\nSets: " + match.setsA + " - " + match.setsB)
                    .setPositiveButton("Seguir", null)
                    .show();
        } else {
            vibrate(new long[]{0, 40});
        }
    }

    private void onSubtract(int team) {
        if (!match.subtractPoint(team)) return;
        save();
        refresh();
        // Doble vibración muy breve, distinta de la de sumar.
        vibrate(new long[]{0, 25, 40, 25});
    }

    private String setsSummary() {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < match.closedSets.size(); i++) {
            int[] s = match.closedSets.get(i);
            if (i > 0) sb.append("  ·  ");
            sb.append(s[0]).append("-").append(s[1]);
        }
        return sb.toString();
    }

    private void refresh() {
        if (match.finished) {
            headerView.setText("🏆 " + match.names[match.winner] + " gana "
                    + match.setsA + " - " + match.setsB);
        } else {
            headerView.setText("Set " + match.currentSetNumber()
                    + " de " + match.format
                    + "  ·  a " + match.currentTarget() + " puntos");
        }
        String hist = setsSummary();
        historyView.setText(hist.isEmpty() ? "Sin sets cerrados todavía" : "Sets: " + hist);
        for (int t = 0; t < 2; t++) {
            nameViews[t].setText(match.names[t]);
            int pts = t == 0 ? match.currentA : match.currentB;
            // Al terminar, el panel muestra los puntos del último set
            if (match.finished && !match.closedSets.isEmpty()) {
                pts = match.closedSets.get(match.closedSets.size() - 1)[t];
            }
            pointViews[t].setText(String.valueOf(pts));
            int won = t == 0 ? match.setsA : match.setsB;
            StringBuilder dots = new StringBuilder("Sets ");
            for (int i = 0; i < match.setsToWin(); i++) dots.append(i < won ? "●" : "○");
            dots.append("  ").append(won);
            setsViews[t].setText(dots.toString());
            panels[t].setAlpha(match.finished && match.winner != t ? 0.55f : 1f);
        }
        for (int t = 0; t < 2; t++) {
            // Deshabilitado a 0 o con el partido terminado: restar solo
            // ajusta el set en curso, nunca reabre sets cerrados.
            boolean can = match.canSubtract(t);
            minusBtns[t].setEnabled(can);
            minusBtns[t].setAlpha(can ? 1f : 0.35f);
            minusBtns[t].setContentDescription(
                    "Restar un punto a " + match.names[t]);
        }
        undoBtn.setEnabled(match.canUndo());
        undoBtn.setAlpha(match.canUndo() ? 1f : 0.4f);
    }

    private void confirmNewMatch() {
        new AlertDialog.Builder(this)
                .setTitle("¿Partido nuevo?")
                .setMessage("Se perderá el marcador actual.")
                .setPositiveButton("Sí, nuevo", (d, w) -> showConfig(match))
                .setNegativeButton("Cancelar", null)
                .show();
    }
}
