package com.ithmn.voleypizarra;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ContentValues;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.provider.MediaStore;
import android.view.Gravity;
import android.widget.Button;
import android.widget.EditText;
import android.widget.HorizontalScrollView;
import android.widget.ScrollView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

public class BoardActivity extends Activity {
    private static final String PREFS = "board";
    private static final String[] ICON_NAMES = {"Saque", "Recepción", "Colocación", "Golpeo", "Bloqueo"};
    private static final int[] DRAW_COLORS = {
            Color.parseColor("#212121"), Color.parseColor("#C62828"),
            Color.parseColor("#1565C0"), Color.parseColor("#2E7D32"),
            Color.parseColor("#F9A825"), Color.WHITE};
    private static final String[] DRAW_COLOR_NAMES = {"Negro", "Rojo", "Azul", "Verde", "Amarillo", "Blanco"};
    private static final float[] WIDTHS = {0.05f, 0.09f, 0.16f};
    private static final String[] WIDTH_NAMES = {"Fino", "Medio", "Grueso"};

    private BoardView board;
    private final List<Button> modeButtons = new ArrayList<>();
    private final List<Button> iconButtons = new ArrayList<>();
    private final List<Button> colorButtons = new ArrayList<>();
    private final List<Button> widthButtons = new ArrayList<>();
    private Button undoBtn, redoBtn;
    private int currentIcon = 0;
    private int currentColor = 0;
    private int currentWidth = 1;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Ui.bg(this));

        board = new BoardView(this);
        SharedPreferences matchPrefs = getSharedPreferences(ScoreActivity.PREFS, MODE_PRIVATE);
        board.setTeamColors(
                matchPrefs.getInt("colorA", Color.parseColor("#1565C0")),
                matchPrefs.getInt("colorB", Color.parseColor("#C62828")));
        SharedPreferences p = getSharedPreferences(PREFS, MODE_PRIVATE);
        board.loadState(BoardState.fromJson(p.getString("current", null)), false);
        board.setDrawColor(DRAW_COLORS[currentColor]);
        board.setDrawWidth(WIDTHS[currentWidth]);
        board.setListener(() -> {
            saveCurrent();
            refreshUndoRedo();
        });

        // Vertical (1.6): sin textos de título; el campo ocupa todo
        // el alto sobrante y los menús/botones van abajo, en filas
        // compactas alcanzables con el pulgar.
        root.addView(board, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1));
        root.addView(toolbarRow1());
        root.addView(toolbarRow2());
        root.addView(toolbarRow3());
        setContentView(root);
        refreshModeButtons();
        refreshUndoRedo();
    }

    private void saveCurrent() {
        getSharedPreferences(PREFS, MODE_PRIVATE).edit()
                .putString("current", board.getState().toJson()).apply();
    }

    @Override
    protected void onPause() {
        super.onPause();
        saveCurrent();
    }

    private Button toolButton(String text) {
        Button b = Ui.button(this, text, Ui.card(this));
        b.setTextColor(Ui.fg(this));
        b.setTextSize(13);
        b.setMinWidth(0);
        b.setMinimumWidth(0);
        return b;
    }

    private HorizontalScrollView scrollRow(LinearLayout row) {
        HorizontalScrollView sv = new HorizontalScrollView(this);
        sv.setHorizontalScrollBarEnabled(false);
        sv.addView(row);
        return sv;
    }

    private LinearLayout toolbarRow1() {
        LinearLayout outer = new LinearLayout(this);
        outer.setOrientation(LinearLayout.HORIZONTAL);
        outer.setGravity(Gravity.CENTER_VERTICAL);

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(Ui.dp(this, 4), Ui.dp(this, 4), 0, 0);

        String[] modes = {"✋ Mover", "➔ Flecha", "✎ Trazo", "🧽 Borrar"};
        int[] modeIds = {BoardView.MODE_MOVE, BoardView.MODE_ARROW,
                BoardView.MODE_FREE, BoardView.MODE_ERASE};
        for (int i = 0; i < modes.length; i++) {
            final int modeId = modeIds[i];
            Button b = toolButton(modes[i]);
            b.setOnClickListener(v -> {
                board.setMode(modeId);
                refreshModeButtons();
            });
            modeButtons.add(b);
            row.addView(b, Ui.lp(LinearLayout.LayoutParams.WRAP_CONTENT, Ui.dp(this, 42), 0, 2, this));
        }

        row.addView(separator());
        for (int i = 0; i < ICON_NAMES.length; i++) {
            final int type = i;
            Button b = toolButton(BoardView.ICON_LETTERS[i] + " " + ICON_NAMES[i]);
            // Mismo pictograma que en la pizarra, junto a la etiqueta.
            b.setCompoundDrawablesWithIntrinsicBounds(
                    BoardView.iconDrawable(i, Ui.dp(this, 24)), null, null, null);
            b.setCompoundDrawablePadding(Ui.dp(this, 5));
            b.setOnClickListener(v -> {
                currentIcon = type;
                board.setIconType(type);
                board.setMode(BoardView.MODE_ICON);
                refreshModeButtons();
                Toast.makeText(this, "Toca el campo para colocar: " + ICON_NAMES[type],
                        Toast.LENGTH_SHORT).show();
            });
            iconButtons.add(b);
            row.addView(b, Ui.lp(LinearLayout.LayoutParams.WRAP_CONTENT, Ui.dp(this, 42), 0, 2, this));
        }
        outer.addView(scrollRow(row), new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1));

        Button help = toolButton("?");
        help.setTextSize(17);
        help.setContentDescription("Ayuda");
        help.setOnClickListener(v -> helpDialog());
        outer.addView(help, Ui.lp(Ui.dp(this, 44), Ui.dp(this, 42), 0, 2, this));
        return outer;
    }

    private HorizontalScrollView toolbarRow2() {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(Ui.dp(this, 4), 0, Ui.dp(this, 4), 0);

        for (int i = 0; i < DRAW_COLORS.length; i++) {
            final int idx = i;
            Button b = new Button(this);
            b.setContentDescription(DRAW_COLOR_NAMES[i]);
            b.setOnClickListener(v -> {
                currentColor = idx;
                board.setDrawColor(DRAW_COLORS[idx]);
                refreshColorButtons();
            });
            colorButtons.add(b);
            row.addView(b, Ui.lp(Ui.dp(this, 38), Ui.dp(this, 38), 0, 2, this));
        }
        refreshColorButtons();

        row.addView(separator());
        for (int i = 0; i < WIDTHS.length; i++) {
            final int idx = i;
            Button b = toolButton(WIDTH_NAMES[i]);
            b.setOnClickListener(v -> {
                currentWidth = idx;
                board.setDrawWidth(WIDTHS[idx]);
                refreshWidthButtons();
            });
            widthButtons.add(b);
            row.addView(b, Ui.lp(LinearLayout.LayoutParams.WRAP_CONTENT, Ui.dp(this, 42), 0, 2, this));
        }
        refreshWidthButtons();

        row.addView(separator());
        undoBtn = toolButton("↩ Deshacer");
        undoBtn.setOnClickListener(v -> board.undo());
        row.addView(undoBtn, Ui.lp(LinearLayout.LayoutParams.WRAP_CONTENT, Ui.dp(this, 42), 0, 2, this));
        redoBtn = toolButton("↪ Rehacer");
        redoBtn.setOnClickListener(v -> board.redo());
        row.addView(redoBtn, Ui.lp(LinearLayout.LayoutParams.WRAP_CONTENT, Ui.dp(this, 42), 0, 2, this));

        return scrollRow(row);
    }

    private HorizontalScrollView toolbarRow3() {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(Ui.dp(this, 4), 0, Ui.dp(this, 4), Ui.dp(this, 4));

        Button clear = toolButton("Limpiar dibujos");
        clear.setOnClickListener(v -> board.clearDrawings());
        row.addView(clear, Ui.lp(LinearLayout.LayoutParams.WRAP_CONTENT, Ui.dp(this, 42), 0, 2, this));

        Button reset = toolButton("Posiciones iniciales");
        reset.setOnClickListener(v -> board.resetPositions());
        row.addView(reset, Ui.lp(LinearLayout.LayoutParams.WRAP_CONTENT, Ui.dp(this, 42), 0, 2, this));

        row.addView(separator());
        Button save = toolButton("💾 Guardar jugada");
        save.setOnClickListener(v -> savePlayDialog());
        row.addView(save, Ui.lp(LinearLayout.LayoutParams.WRAP_CONTENT, Ui.dp(this, 42), 0, 2, this));

        Button open = toolButton("📂 Jugadas");
        open.setOnClickListener(v -> openPlayDialog());
        row.addView(open, Ui.lp(LinearLayout.LayoutParams.WRAP_CONTENT, Ui.dp(this, 42), 0, 2, this));

        Button export = toolButton("🖼 Exportar PNG");
        export.setOnClickListener(v -> exportDialog());
        row.addView(export, Ui.lp(LinearLayout.LayoutParams.WRAP_CONTENT, Ui.dp(this, 42), 0, 2, this));

        return scrollRow(row);
    }

    // ---------- Ayuda ----------

    private void helpDialog() {
        String text =
                "El campo va de abajo hacia arriba: un equipo en la mitad de abajo "
                + "y el otro en la de arriba, con la red en el centro. La franja "
                + "de la derecha es el banquillo. Los botones están abajo; si una "
                + "fila no cabe, se desliza de lado.\n\n"
                + "✋ MOVER\n"
                + "Arrastra jugadores, el balón y los iconos ya colocados. Cada "
                + "equipo se queda en su mitad: la ficha se pega a la red y "
                + "desliza, sin invadir la mitad contraria. Para aparcar un "
                + "jugador, arrástralo a la franja del banquillo de la derecha "
                + "(vale para ambos equipos); para devolverlo, arrástralo de "
                + "vuelta a su mitad. Si sueltas un jugador o el balón encima de "
                + "un icono, el icono se aparta a un hueco libre o se elimina si "
                + "no hay hueco.\n\n"
                + "➔ FLECHA\n"
                + "Toca donde empieza y arrastra hasta donde acaba: se dibuja una "
                + "flecha recta, siempre por encima de jugadores e iconos.\n\n"
                + "✎ TRAZO\n"
                + "Dibuja a mano alzada arrastrando el dedo. También va siempre "
                + "por encima de todo.\n\n"
                + "COLOR Y GROSOR\n"
                + "Los cuadrados de color y los botones Fino / Medio / Grueso "
                + "eligen cómo salen las flechas y los trazos nuevos.\n\n"
                + "ICONOS DE ACCIÓN\n"
                + "Toca un icono y luego toca el campo para colocarlo: se pone "
                + "junto al jugador cercano o en el hueco libre más próximo, sin "
                + "superponerse a nadie.\n"
                + "• S Saque: desde dónde y hacia dónde se saca.\n"
                + "• R Recepción: quién recibe y dónde.\n"
                + "• C Colocación: el toque del colocador.\n"
                + "• G Golpeo: el remate o ataque.\n"
                + "• B Bloqueo: manos de bloqueo en la red.\n"
                + "Con ✋ Mover puedes arrastrarlos a otro sitio; si al soltarlo "
                + "no hay hueco libre, vuelve a donde estaba.\n\n"
                + "🧽 BORRAR\n"
                + "Toca una flecha, un trazo o un icono para eliminarlo. Los "
                + "jugadores no se borran: se aparcan en el banquillo.\n\n"
                + "↩ DESHACER / ↪ REHACER\n"
                + "Revierte o repite la última acción (mover, dibujar, colocar, "
                + "borrar, limpiar, cargar una jugada…).\n\n"
                + "LIMPIAR DIBUJOS\n"
                + "Quita todas las flechas, trazos e iconos. Los jugadores y el "
                + "balón se quedan donde están.\n\n"
                + "POSICIONES INICIALES\n"
                + "Devuelve los 12 jugadores y el balón a su sitio de partida.\n\n"
                + "💾 GUARDAR JUGADA\n"
                + "Guarda la pizarra tal cual con un nombre. Si repites un "
                + "nombre, se sobrescribe.\n\n"
                + "📂 JUGADAS\n"
                + "Lista las jugadas guardadas para cargarlas o borrarlas.\n\n"
                + "🖼 EXPORTAR PNG\n"
                + "Guarda la jugada como imagen vertical en la galería "
                + "(Pictures/VoleyPizarra) o compártela con otra app.";
        TextView tv = new TextView(this);
        tv.setText(text);
        tv.setTextSize(15);
        tv.setTextColor(Ui.fg(this));
        int pad = Ui.dp(this, 20);
        tv.setPadding(pad, Ui.dp(this, 12), pad, Ui.dp(this, 4));
        ScrollView scroll = new ScrollView(this);
        scroll.addView(tv);
        new AlertDialog.Builder(this)
                .setTitle("Ayuda")
                .setView(scroll)
                .setPositiveButton("Cerrar", null)
                .show();
    }

    private TextView separator() {
        TextView t = new TextView(this);
        t.setText(" │ ");
        t.setTextColor(Ui.muted(this));
        return t;
    }

    private void refreshModeButtons() {
        int mode = board.getMode();
        int[] modeIds = {BoardView.MODE_MOVE, BoardView.MODE_ARROW,
                BoardView.MODE_FREE, BoardView.MODE_ERASE};
        for (int i = 0; i < modeButtons.size(); i++) {
            styleTool(modeButtons.get(i), mode == modeIds[i]);
        }
        for (int i = 0; i < iconButtons.size(); i++) {
            styleTool(iconButtons.get(i), mode == BoardView.MODE_ICON && currentIcon == i);
        }
    }

    private void styleTool(Button b, boolean selected) {
        if (selected) {
            b.setBackground(Ui.rounded(Ui.accent(), 8, this));
            b.setTextColor(Color.WHITE);
        } else {
            b.setBackground(Ui.roundedStroke(Ui.card(this), Ui.muted(this), 8, this));
            b.setTextColor(Ui.fg(this));
        }
    }

    private void refreshColorButtons() {
        for (int i = 0; i < colorButtons.size(); i++) {
            Button b = colorButtons.get(i);
            b.setText(i == currentColor ? "✓" : "");
            b.setTextColor(Ui.onColor(DRAW_COLORS[i]));
            b.setBackground(i == currentColor
                    ? Ui.roundedStroke(DRAW_COLORS[i], Ui.fg(this), 8, this)
                    : Ui.roundedStroke(DRAW_COLORS[i], Ui.muted(this), 8, this));
        }
    }

    private void refreshWidthButtons() {
        for (int i = 0; i < widthButtons.size(); i++) {
            styleTool(widthButtons.get(i), i == currentWidth);
        }
    }

    private void refreshUndoRedo() {
        if (undoBtn != null) {
            undoBtn.setEnabled(board.canUndo());
            undoBtn.setAlpha(board.canUndo() ? 1f : 0.4f);
        }
        if (redoBtn != null) {
            redoBtn.setEnabled(board.canRedo());
            redoBtn.setAlpha(board.canRedo() ? 1f : 0.4f);
        }
    }

    // ---------- Jugadas guardadas ----------

    private Set<String> playNames() {
        return new TreeSet<>(getSharedPreferences(PREFS, MODE_PRIVATE)
                .getStringSet("playNames", Collections.emptySet()));
    }

    private void savePlayDialog() {
        EditText input = new EditText(this);
        input.setHint("Nombre de la jugada");
        input.setSingleLine(true);
        new AlertDialog.Builder(this)
                .setTitle("Guardar jugada")
                .setView(input)
                .setPositiveButton("Guardar", (d, w) -> {
                    String name = input.getText().toString().trim();
                    if (name.isEmpty()) {
                        Toast.makeText(this, "Ponle un nombre", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    SharedPreferences p = getSharedPreferences(PREFS, MODE_PRIVATE);
                    Set<String> names = playNames();
                    boolean exists = names.contains(name);
                    names.add(name);
                    p.edit().putStringSet("playNames", names)
                            .putString("play:" + name, board.getState().toJson()).apply();
                    Toast.makeText(this, exists ? "Jugada actualizada: " + name
                            : "Jugada guardada: " + name, Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton("Cancelar", null)
                .show();
    }

    private void openPlayDialog() {
        List<String> names = new ArrayList<>(playNames());
        if (names.isEmpty()) {
            Toast.makeText(this, "Aún no hay jugadas guardadas", Toast.LENGTH_SHORT).show();
            return;
        }
        String[] items = names.toArray(new String[0]);
        new AlertDialog.Builder(this)
                .setTitle("Jugadas guardadas")
                .setItems(items, (d, which) -> playOptionsDialog(items[which]))
                .setNegativeButton("Cerrar", null)
                .show();
    }

    private void playOptionsDialog(String name) {
        new AlertDialog.Builder(this)
                .setTitle(name)
                .setPositiveButton("Cargar", (d, w) -> {
                    String json = getSharedPreferences(PREFS, MODE_PRIVATE)
                            .getString("play:" + name, null);
                    board.loadState(BoardState.fromJson(json), true);
                    Toast.makeText(this, "Jugada cargada: " + name, Toast.LENGTH_SHORT).show();
                })
                .setNeutralButton("Borrar", (d, w) -> {
                    SharedPreferences p = getSharedPreferences(PREFS, MODE_PRIVATE);
                    Set<String> names = playNames();
                    names.remove(name);
                    p.edit().putStringSet("playNames", names)
                            .remove("play:" + name).apply();
                    Toast.makeText(this, "Jugada borrada: " + name, Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton("Cancelar", null)
                .show();
    }

    // ---------- Exportar PNG ----------

    private void exportDialog() {
        new AlertDialog.Builder(this)
                .setTitle("Exportar jugada como PNG")
                .setItems(new String[]{"Guardar en la galería", "Compartir"}, (d, which) -> {
                    if (which == 0) saveToGallery();
                    else sharePng();
                })
                .setNegativeButton("Cancelar", null)
                .show();
    }

    private void saveToGallery() {
        Bitmap bmp = board.renderBitmap(1920);
        String name = "jugada-" + System.currentTimeMillis() + ".png";
        try {
            if (Build.VERSION.SDK_INT >= 29) {
                ContentValues values = new ContentValues();
                values.put(MediaStore.Images.Media.DISPLAY_NAME, name);
                values.put(MediaStore.Images.Media.MIME_TYPE, "image/png");
                values.put(MediaStore.Images.Media.RELATIVE_PATH,
                        Environment.DIRECTORY_PICTURES + "/VoleyPizarra");
                Uri uri = getContentResolver().insert(
                        MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values);
                if (uri == null) throw new IllegalStateException("MediaStore");
                try (OutputStream out = getContentResolver().openOutputStream(uri)) {
                    bmp.compress(Bitmap.CompressFormat.PNG, 100, out);
                }
                Toast.makeText(this, "Guardada en la galería (Pictures/VoleyPizarra)",
                        Toast.LENGTH_LONG).show();
            } else {
                File dir = new File(getExternalFilesDir(Environment.DIRECTORY_PICTURES), "VoleyPizarra");
                if (!dir.exists()) dir.mkdirs();
                File f = new File(dir, name);
                try (OutputStream out = new FileOutputStream(f)) {
                    bmp.compress(Bitmap.CompressFormat.PNG, 100, out);
                }
                Toast.makeText(this, "Guardada en " + f.getAbsolutePath(), Toast.LENGTH_LONG).show();
            }
        } catch (Exception e) {
            Toast.makeText(this, "No se pudo guardar: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    private void sharePng() {
        try {
            Bitmap bmp = board.renderBitmap(1920);
            File dir = new File(getCacheDir(), "shared");
            if (!dir.exists()) dir.mkdirs();
            String name = "jugada-" + System.currentTimeMillis() + ".png";
            File f = new File(dir, name);
            try (OutputStream out = new FileOutputStream(f)) {
                bmp.compress(Bitmap.CompressFormat.PNG, 100, out);
            }
            Uri uri = Uri.parse("content://com.ithmn.voleypizarra.share/" + name);
            Intent intent = new Intent(Intent.ACTION_SEND);
            intent.setType("image/png");
            intent.putExtra(Intent.EXTRA_STREAM, uri);
            intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            startActivity(Intent.createChooser(intent, "Compartir jugada"));
        } catch (Exception e) {
            Toast.makeText(this, "No se pudo compartir: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }
}
