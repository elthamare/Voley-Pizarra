package com.ithmn.voleypizarra;

import android.content.Context;
import android.graphics.Bitmap;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.DashPathEffect;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.drawable.Drawable;
import android.view.MotionEvent;
import android.view.View;
import android.widget.Toast;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

/** Campo de voley interactivo: jugadores, balón, flechas e iconos. */
public class BoardView extends View {
    public static final int MODE_MOVE = 0;
    public static final int MODE_ARROW = 1;
    public static final int MODE_FREE = 2;
    public static final int MODE_ERASE = 4;

    public interface Listener {
        void onStateChanged();

        /** Toque corto en un jugador (modo Mover): abrir/mover el
         *  menú de acciones junto a él. Ancla en píxeles de la vista. */
        void onPlayerTap(int playerIndex, float anchorXPx, float anchorYPx,
                         float anchorRadiusPx);

        /** El menú de acciones debe cerrarse (fuera, atrás, arrastre,
         *  cambio de modo, deshacer…). */
        void onActionMenuDismissed();
    }

    // Vista vertical (1.6): mundo visual de BoardLayout (u derecha,
    // v abajo). Las coordenadas internas y los datos guardados no
    // cambian; solo se rota el dibujo y la entrada táctil.

    private BoardState state = new BoardState();
    private int mode = MODE_MOVE;
    private int drawColor = Color.parseColor("#212121");
    private float drawWidth = 0.09f;
    private int[] teamColors = {Color.parseColor("#1565C0"), Color.parseColor("#C62828")};
    private Listener listener;
    private boolean vibrationEnabled = true;

    // Menú de acciones (1.7): jugador junto al que está abierto, o -1.
    private int menuPlayer = -1;
    // Gesto sobre un jugador: toque = menú, pulsación larga = mover.
    private final BoardGesture gesture;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable longPressRunnable = this::onLongPressTimer;
    private float downPx, downPy;
    private int highlightPlayer = -1; // arrastrando con pulsación larga
    private boolean swallowGesture; // toque que solo cierra el menú

    private final Deque<String> undoStack = new ArrayDeque<>();
    private final Deque<String> redoStack = new ArrayDeque<>();

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);

    // Arrastre en curso
    private int dragKind = -1; // 0 jugador, 1 balón, 2 icono
    private int dragIndex = -1;
    // Desfase dedo-ficha en coordenadas visuales, para que al cruzar
    // entre pista y franja del banquillo la ficha siga al dedo sin
    // saltos (la representación interna cambia en la frontera).
    private float dragOffU, dragOffV;
    private float dragStartX, dragStartY;
    private boolean dragMoved;
    private BoardState.Drawing tempDrawing;
    private boolean snapshotPending;

    public BoardView(Context c) {
        super(c);
        setBackgroundColor(Color.parseColor("#1B5E20"));
        // Tolerancia del dedo antes de cancelar el gesto: 12 dp.
        gesture = new BoardGesture(12f * c.getResources().getDisplayMetrics().density);
    }

    public void setListener(Listener l) { listener = l; }

    public void setMode(int m) {
        mode = m;
        if (m != MODE_MOVE) dismissActionMenu();
    }

    public int getMode() { return mode; }
    public void setDrawColor(int c) { drawColor = c; }
    public void setDrawWidth(float w) { drawWidth = w; }
    public void setTeamColors(int a, int b) { teamColors[0] = a; teamColors[1] = b; invalidate(); }
    public void setVibrationEnabled(boolean enabled) { vibrationEnabled = enabled; }
    public BoardState getState() { return state; }

    // ---------- Menú de acciones junto a un jugador (1.7) ----------

    public boolean isActionMenuOpen() { return menuPlayer >= 0; }
    public int getMenuPlayer() { return menuPlayer; }

    /** Cierra el menú si estaba abierto y avisa a la actividad. */
    public void dismissActionMenu() {
        if (menuPlayer < 0) return;
        menuPlayer = -1;
        invalidate();
        if (listener != null) listener.onActionMenuDismissed();
    }

    /**
     * Coloca el icono de una acción junto a un jugador, en hueco
     * libre con las reglas de siempre (sin superponerse; el icono
     * queda suelto, no sigue al jugador). Deshacible. Devuelve
     * false, con aviso, si no hay hueco razonable.
     */
    public boolean placeActionForPlayer(int type, int playerIndex) {
        float[] p = state.players[playerIndex];
        float[] spot = placementFor(p[0], p[1], -1);
        if (spot == null) {
            Toast.makeText(getContext(), "No hay hueco libre para el icono",
                    Toast.LENGTH_SHORT).show();
            return false;
        }
        pushUndo();
        state.icons.add(new BoardState.Icon(type, spot[0], spot[1]));
        invalidate();
        notifyChanged();
        return true;
    }

    public void loadState(BoardState s, boolean undoable) {
        dismissActionMenu();
        if (undoable) pushUndo();
        state = s;
        // Jugadas de versiones anteriores pueden traer jugadores en la
        // mitad contraria: vuelven al borde de su mitad (el banquillo
        // se respeta), antes de recolocar iconos sobre ellos.
        PlayerBounds.sanitize(state.players);
        // Jugadas guardadas con versiones anteriores pueden traer iconos
        // superpuestos: se recolocan junto a quien los tapa o se eliminan
        // si no hay hueco, con la misma regla que al colocarlos.
        sanitizeIcons();
        invalidate();
        notifyChanged();
    }

    // ---------- Iconos sin superposiciones (1.1) ----------

    /** Jugadores y balón como obstáculos {x, y, radio}. */
    private List<float[]> fixedObstacles() {
        List<float[]> obstacles = new ArrayList<>();
        for (float[] p : state.players) {
            obstacles.add(new float[]{p[0], p[1], IconPlacement.PLAYER_R});
        }
        obstacles.add(new float[]{state.ball[0], state.ball[1], IconPlacement.BALL_R});
        return obstacles;
    }

    private List<float[]> iconPositions() {
        List<float[]> positions = new ArrayList<>();
        for (BoardState.Icon ic : state.icons) positions.add(new float[]{ic.x, ic.y});
        return positions;
    }

    /** Aplica posiciones recolocadas y descarta los iconos eliminados. */
    private void applyIconPositions(List<float[]> positions, List<Integer> kept) {
        List<BoardState.Icon> result = new ArrayList<>();
        for (int i : kept) {
            BoardState.Icon ic = state.icons.get(i);
            ic.x = positions.get(i)[0];
            ic.y = positions.get(i)[1];
            result.add(ic);
        }
        state.icons.clear();
        state.icons.addAll(result);
    }

    private void sanitizeIcons() {
        if (state.icons.isEmpty()) return;
        List<float[]> positions = iconPositions();
        List<Integer> kept = IconPlacement.sanitize(positions, fixedObstacles());
        applyIconPositions(positions, kept);
    }

    /**
     * Dónde va un icono soltado/tocado en (x,y): pegado al jugador más
     * cercano si el toque cae cerca de él, o en el hueco libre más
     * cercano en caso contrario. Null si no hay hueco razonable.
     */
    private float[] placementFor(float x, float y, int excludeIcon) {
        List<float[]> obstacles = fixedObstacles();
        for (int i = 0; i < state.icons.size(); i++) {
            if (i == excludeIcon) continue;
            BoardState.Icon ic = state.icons.get(i);
            obstacles.add(new float[]{ic.x, ic.y, IconPlacement.ICON_R});
        }
        int nearest = -1;
        float best = 1.45f; // cerca de un jugador: se pega a él
        for (int i = 0; i < 12; i++) {
            float d = dist(x, y, state.players[i][0], state.players[i][1]);
            if (d < best) { best = d; nearest = i; }
        }
        if (nearest >= 0) {
            return IconPlacement.findSpotBeside(
                    state.players[nearest][0], state.players[nearest][1],
                    IconPlacement.PLAYER_R, x, y, obstacles);
        }
        return IconPlacement.findSpot(x, y, obstacles);
    }

    /**
     * Tras soltar un jugador o el balón: los iconos que queden debajo
     * se mueven a un hueco libre al lado; si no hay hueco, se eliminan.
     * Devuelve cuántos se han eliminado.
     */
    private int resolveIconsUnder(float anchorX, float anchorY, float anchorR) {
        if (state.icons.isEmpty()) return 0;
        List<float[]> positions = iconPositions();
        List<Integer> kept = IconPlacement.resolveOverlapping(
                anchorX, anchorY, anchorR, positions, fixedObstacles());
        int removed = state.icons.size() - kept.size();
        applyIconPositions(positions, kept);
        return removed;
    }

    private void notifyChanged() {
        if (listener != null) listener.onStateChanged();
    }

    private void pushUndo() {
        undoStack.push(state.toJson());
        if (undoStack.size() > 60) undoStack.removeLast();
        redoStack.clear();
    }

    public boolean canUndo() { return !undoStack.isEmpty(); }
    public boolean canRedo() { return !redoStack.isEmpty(); }

    public void undo() {
        dismissActionMenu();
        if (undoStack.isEmpty()) return;
        redoStack.push(state.toJson());
        state = BoardState.fromJson(undoStack.pop());
        invalidate();
        notifyChanged();
    }

    public void redo() {
        dismissActionMenu();
        if (redoStack.isEmpty()) return;
        undoStack.push(state.toJson());
        state = BoardState.fromJson(redoStack.pop());
        invalidate();
        notifyChanged();
    }

    public void clearDrawings() {
        dismissActionMenu();
        if (state.drawings.isEmpty() && state.icons.isEmpty()) return;
        pushUndo();
        state.drawings.clear();
        state.icons.clear();
        invalidate();
        notifyChanged();
    }

    public void resetPositions() {
        dismissActionMenu();
        pushUndo();
        state.resetPositions();
        sanitizeIcons(); // que ningún icono quede bajo un jugador o el balón
        invalidate();
        notifyChanged();
    }

    // ---------- Transformación mundo <-> pantalla ----------
    // Interno (x,y) -> visual (u,v) con BoardLayout -> píxeles.

    private float scaleFor(int w, int h) {
        return Math.min(w / (BoardLayout.WORLD_U1 - BoardLayout.WORLD_U0),
                h / (BoardLayout.WORLD_V1 - BoardLayout.WORLD_V0));
    }

    private float offXFor(int w, int h) {
        return (w - scaleFor(w, h) * (BoardLayout.WORLD_U1 - BoardLayout.WORLD_U0)) / 2f;
    }

    private float offYFor(int w, int h) {
        return (h - scaleFor(w, h) * (BoardLayout.WORLD_V1 - BoardLayout.WORLD_V0)) / 2f;
    }

    /** Visual u -> píxel horizontal. */
    private float pu(float u, int w, int h) {
        return offXFor(w, h) + (u - BoardLayout.WORLD_U0) * scaleFor(w, h);
    }

    /** Visual v -> píxel vertical. */
    private float pv(float v, int w, int h) {
        return offYFor(w, h) + (v - BoardLayout.WORLD_V0) * scaleFor(w, h);
    }

    /** Interno (x,y) -> píxel horizontal. */
    private float sx(float x, float y, int w, int h) {
        return pu(BoardLayout.toVisual(x, y)[0], w, h);
    }

    /** Interno (x,y) -> píxel vertical. */
    private float sy(float x, float y, int w, int h) {
        return pv(BoardLayout.toVisual(x, y)[1], w, h);
    }

    /** Píxel -> visual (u,v). */
    private float[] visualAt(float px, float py) {
        int w = getWidth(), h = getHeight();
        float s = scaleFor(w, h);
        return new float[]{
                BoardLayout.WORLD_U0 + (px - offXFor(w, h)) / s,
                BoardLayout.WORLD_V0 + (py - offYFor(w, h)) / s};
    }

    private static float clamp(float v, float lo, float hi) {
        return Math.max(lo, Math.min(hi, v));
    }

    // ---------- Dibujo ----------

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        drawScene(canvas, getWidth(), getHeight(), false);
    }

    /** PNG vertical, con la misma orientación que la pantalla. */
    public Bitmap renderBitmap(int heightPx) {
        int widthPx = Math.round(heightPx
                * (BoardLayout.WORLD_U1 - BoardLayout.WORLD_U0)
                / (BoardLayout.WORLD_V1 - BoardLayout.WORLD_V0));
        Bitmap bmp = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888);
        drawScene(new Canvas(bmp), widthPx, heightPx, true);
        return bmp;
    }

    private void drawScene(Canvas canvas, int w, int h, boolean export) {
        float s = scaleFor(w, h);
        // Fondo (zona libre)
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(Color.parseColor("#2E7D32"));
        canvas.drawRect(0, 0, w, h, paint);

        // Superficie del campo: largo en vertical, red horizontal en
        // el centro. Equipo de abajo v 9..18, equipo de arriba v 0..9.
        paint.setColor(Color.parseColor("#F0B26B"));
        canvas.drawRect(pu(0, w, h), pv(0, w, h), pu(9, w, h), pv(18, w, h), paint);
        // Zonas de ataque con tono distinto (3 m a cada lado de la red)
        paint.setColor(Color.parseColor("#E89B4E"));
        canvas.drawRect(pu(0, w, h), pv(6, w, h), pu(9, w, h), pv(12, w, h), paint);

        // Banquillo: franja vertical a la derecha, a todo el alto.
        RectF bench = new RectF(pu(BoardLayout.BENCH_U0, w, h), pv(BoardLayout.BENCH_V0, w, h),
                pu(BoardLayout.BENCH_U1, w, h), pv(BoardLayout.BENCH_V1, w, h));
        paint.setColor(Color.parseColor("#455A64"));
        canvas.drawRoundRect(bench, s * 0.25f, s * 0.25f, paint);
        paint.setStyle(Paint.Style.STROKE);
        paint.setColor(Color.WHITE);
        paint.setStrokeWidth(s * 0.05f);
        paint.setPathEffect(new DashPathEffect(new float[]{s * 0.25f, s * 0.18f}, 0));
        canvas.drawRoundRect(bench, s * 0.25f, s * 0.25f, paint);
        paint.setPathEffect(null);
        paint.setStyle(Paint.Style.FILL);
        paint.setTextAlign(Paint.Align.CENTER);
        paint.setTextSize(s * 0.42f);
        paint.setFakeBoldText(true);
        canvas.save();
        canvas.translate(bench.centerX(), bench.centerY());
        canvas.rotate(-90);
        canvas.drawText("BANQUILLO", 0, s * 0.15f, paint);
        canvas.restore();
        paint.setFakeBoldText(false);

        // Líneas del campo
        paint.setStyle(Paint.Style.STROKE);
        paint.setColor(Color.WHITE);
        paint.setStrokeWidth(s * 0.07f);
        canvas.drawRect(pu(0, w, h), pv(0, w, h), pu(9, w, h), pv(18, w, h), paint);
        // Líneas de 3 metros (horizontales)
        paint.setStrokeWidth(s * 0.06f);
        canvas.drawLine(pu(0, w, h), pv(6, w, h), pu(9, w, h), pv(6, w, h), paint);
        canvas.drawLine(pu(0, w, h), pv(12, w, h), pu(9, w, h), pv(12, w, h), paint);
        // Prolongaciones de la línea de ataque (punteadas fuera del campo)
        paint.setPathEffect(new DashPathEffect(new float[]{s * 0.2f, s * 0.15f}, 0));
        canvas.drawLine(pu(-0.5f, w, h), pv(6, w, h), pu(0, w, h), pv(6, w, h), paint);
        canvas.drawLine(pu(9, w, h), pv(6, w, h), pu(9.5f, w, h), pv(6, w, h), paint);
        canvas.drawLine(pu(-0.5f, w, h), pv(12, w, h), pu(0, w, h), pv(12, w, h), paint);
        canvas.drawLine(pu(9, w, h), pv(12, w, h), pu(9.5f, w, h), pv(12, w, h), paint);
        paint.setPathEffect(null);

        // Red (horizontal, en el centro)
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(Color.argb(200, 236, 239, 241));
        canvas.drawRect(pu(-0.35f, w, h), pv(8.93f, w, h), pu(9.35f, w, h), pv(9.07f, w, h), paint);
        paint.setStyle(Paint.Style.STROKE);
        paint.setColor(Color.parseColor("#37474F"));
        paint.setStrokeWidth(s * 0.035f);
        for (float u = -0.2f; u <= 9.2f; u += 0.45f) {
            canvas.drawLine(pu(u, w, h), pv(8.93f, w, h), pu(u, w, h), pv(9.07f, w, h), paint);
        }
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(Color.parseColor("#263238"));
        canvas.drawCircle(pu(-0.45f, w, h), pv(9, w, h), s * 0.14f, paint);
        canvas.drawCircle(pu(9.45f, w, h), pv(9, w, h), s * 0.14f, paint);

        // Iconos
        for (BoardState.Icon ic : state.icons) drawIcon(canvas, ic, w, h, s);

        // Jugadores
        for (int i = 0; i < 12; i++) {
            float cx = sx(state.players[i][0], state.players[i][1], w, h);
            float cy = sy(state.players[i][0], state.players[i][1], w, h);
            float r = s * IconPlacement.PLAYER_R;
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(Color.argb(70, 0, 0, 0));
            canvas.drawCircle(cx + s * 0.05f, cy + s * 0.07f, r, paint);
            paint.setColor(teamColors[i / 6]);
            canvas.drawCircle(cx, cy, r, paint);
            paint.setStyle(Paint.Style.STROKE);
            paint.setColor(Color.WHITE);
            paint.setStrokeWidth(s * 0.06f);
            // Borde por dentro: el radio total es PLAYER_R exacto, así
            // la ficha completa no cruza la red al pegarse a ella.
            canvas.drawCircle(cx, cy, r - s * 0.03f, paint);
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(Ui.onColor(teamColors[i / 6]));
            paint.setTextAlign(Paint.Align.CENTER);
            paint.setTextSize(s * 0.58f);
            paint.setFakeBoldText(true);
            canvas.drawText(String.valueOf(i % 6 + 1), cx, cy + s * 0.21f, paint);
            paint.setFakeBoldText(false);
            if (!export && (i == highlightPlayer || i == menuPlayer)) {
                // Anillo de resaltado: arrastrando con pulsación larga
                // (grueso) o con el menú de acciones abierto (fino).
                // No sale en la exportación PNG.
                paint.setStyle(Paint.Style.STROKE);
                paint.setColor(Color.parseColor("#FFD54F"));
                paint.setStrokeWidth(s * (i == highlightPlayer ? 0.11f : 0.07f));
                canvas.drawCircle(cx, cy, r + s * 0.09f, paint);
                paint.setStyle(Paint.Style.FILL);
            }
        }

        // Balón
        float bx = sx(state.ball[0], state.ball[1], w, h);
        float by = sy(state.ball[0], state.ball[1], w, h);
        float br = s * IconPlacement.BALL_R;
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(Color.argb(70, 0, 0, 0));
        canvas.drawCircle(bx + s * 0.04f, by + s * 0.06f, br, paint);
        paint.setColor(Color.WHITE);
        canvas.drawCircle(bx, by, br, paint);
        paint.setStyle(Paint.Style.STROKE);
        paint.setColor(Color.parseColor("#37474F"));
        paint.setStrokeWidth(s * 0.045f);
        canvas.drawCircle(bx, by, br, paint);
        paint.setColor(Color.parseColor("#F9A825"));
        Path seam = new Path();
        seam.moveTo(bx - br, by - br * 0.3f);
        seam.quadTo(bx, by + br * 0.5f, bx + br, by - br * 0.3f);
        canvas.drawPath(seam, paint);
        paint.setColor(Color.parseColor("#42A5F5"));
        Path seam2 = new Path();
        seam2.moveTo(bx - br * 0.3f, by - br);
        seam2.quadTo(bx + br * 0.5f, by, bx - br * 0.3f, by + br);
        canvas.drawPath(seam2, paint);

        // Dibujos (flechas y trazos) siempre encima de todo lo demás,
        // también el que se está dibujando. drawScene sirve igual para
        // pantalla y para la exportación PNG, así que el orden vale
        // para ambas.
        for (BoardState.Drawing d : state.drawings) drawDrawing(canvas, d, w, h, s);
        if (tempDrawing != null) drawDrawing(canvas, tempDrawing, w, h, s);
    }

    private void drawDrawing(Canvas canvas, BoardState.Drawing d, int w, int h, float s) {
        if (d.pts.size() < 2) return;
        paint.setStyle(Paint.Style.STROKE);
        paint.setColor(d.color);
        paint.setStrokeWidth(Math.max(2f, d.width * s));
        paint.setStrokeCap(Paint.Cap.ROUND);
        paint.setStrokeJoin(Paint.Join.ROUND);
        Path path = new Path();
        float[] p0 = d.pts.get(0);
        path.moveTo(sx(p0[0], p0[1], w, h), sy(p0[0], p0[1], w, h));
        for (int i = 1; i < d.pts.size(); i++) {
            float[] p = d.pts.get(i);
            path.lineTo(sx(p[0], p[1], w, h), sy(p[0], p[1], w, h));
        }
        canvas.drawPath(path, paint);
        if (d.arrow) {
            float[] a = d.pts.get(d.pts.size() - 2);
            float[] b = d.pts.get(d.pts.size() - 1);
            float[] va = BoardLayout.toVisual(a[0], a[1]);
            float[] vb = BoardLayout.toVisual(b[0], b[1]);
            float ang = (float) Math.atan2(vb[1] - va[1], vb[0] - va[0]);
            float head = Math.max(0.35f, d.width * 4f);
            float bx = sx(b[0], b[1], w, h), by = sy(b[0], b[1], w, h);
            paint.setStyle(Paint.Style.FILL);
            Path tri = new Path();
            tri.moveTo(bx, by);
            tri.lineTo(bx - head * s * (float) Math.cos(ang - 0.45),
                    by - head * s * (float) Math.sin(ang - 0.45));
            tri.lineTo(bx - head * s * (float) Math.cos(ang + 0.45),
                    by - head * s * (float) Math.sin(ang + 0.45));
            tri.close();
            canvas.drawPath(tri, paint);
        }
        paint.setStrokeCap(Paint.Cap.BUTT);
    }

    static final int[] ICON_COLORS = IconArt.COLORS;
    static final String[] ICON_LETTERS = IconArt.LETTERS;

    private void drawIcon(Canvas canvas, BoardState.Icon ic, int w, int h, float s) {
        float cx = sx(ic.x, ic.y, w, h);
        float cy = sy(ic.x, ic.y, w, h);
        float r = s * IconPlacement.ICON_R;
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(Color.argb(70, 0, 0, 0));
        canvas.drawCircle(cx + s * 0.04f, cy + s * 0.06f, r, paint);
        IconArt.draw(new CanvasSink(canvas, paint, cx, cy, r), ic.type);
        paint.setPathEffect(null);
        paint.setStrokeCap(Paint.Cap.BUTT);
        paint.setFakeBoldText(false);
    }

    /** Pictograma como drawable, para los botones de la barra. */
    public static Drawable iconDrawable(final int type, final int sizePx) {
        return new Drawable() {
            private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);

            @Override
            public void draw(Canvas canvas) {
                Rect b = getBounds();
                float r = Math.min(b.width(), b.height()) / 2f;
                IconArt.draw(new CanvasSink(canvas, p, b.centerX(), b.centerY(), r), type);
            }

            @Override public void setAlpha(int alpha) { p.setAlpha(alpha); }
            @Override public void setColorFilter(android.graphics.ColorFilter cf) {
                p.setColorFilter(cf);
            }
            @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
            @Override public int getIntrinsicWidth() { return sizePx; }
            @Override public int getIntrinsicHeight() { return sizePx; }
        };
    }

    /** Vuelca la geometría pura de IconArt sobre un Canvas. */
    private static class CanvasSink implements IconArt.Sink {
        private final Canvas canvas;
        private final Paint paint;
        private final float cx, cy, r;

        CanvasSink(Canvas canvas, Paint paint, float cx, float cy, float r) {
            this.canvas = canvas;
            this.paint = paint;
            this.cx = cx;
            this.cy = cy;
            this.r = r;
        }

        private float x(float v) { return cx + v * r; }
        private float y(float v) { return cy + v * r; }

        private void strokeSetup(int color, float w, boolean dashed) {
            paint.setStyle(Paint.Style.STROKE);
            paint.setColor(color);
            paint.setStrokeWidth(Math.max(1f, w * r));
            paint.setStrokeCap(Paint.Cap.ROUND);
            paint.setStrokeJoin(Paint.Join.ROUND);
            paint.setPathEffect(dashed
                    ? new DashPathEffect(new float[]{r * 0.16f, r * 0.13f}, 0)
                    : null);
        }

        @Override
        public void circle(float x, float y, float rad, int fill, int stroke, float strokeW) {
            if (fill != 0) {
                paint.setStyle(Paint.Style.FILL);
                paint.setColor(fill);
                paint.setPathEffect(null);
                canvas.drawCircle(x(x), y(y), rad * r, paint);
            }
            if (stroke != 0) {
                strokeSetup(stroke, strokeW, false);
                canvas.drawCircle(x(x), y(y), rad * r, paint);
            }
        }

        @Override
        public void line(float x1, float y1, float x2, float y2, int color, float w) {
            strokeSetup(color, w, false);
            canvas.drawLine(x(x1), y(y1), x(x2), y(y2), paint);
        }

        @Override
        public void quad(float x1, float y1, float cxq, float cyq,
                         float x2, float y2, int color, float w, boolean dashed) {
            strokeSetup(color, w, dashed);
            Path path = new Path();
            path.moveTo(x(x1), y(y1));
            path.quadTo(x(cxq), y(cyq), x(x2), y(y2));
            canvas.drawPath(path, paint);
            paint.setPathEffect(null);
        }

        @Override
        public void polygon(float[] xs, float[] ys, int fill) {
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(fill);
            paint.setPathEffect(null);
            Path path = new Path();
            path.moveTo(x(xs[0]), y(ys[0]));
            for (int i = 1; i < xs.length; i++) path.lineTo(x(xs[i]), y(ys[i]));
            path.close();
            canvas.drawPath(path, paint);
        }

        @Override
        public void roundRect(float x, float y, float w, float h, float rad,
                              int fill, int stroke, float strokeW) {
            RectF rect = new RectF(x(x), y(y), x(x + w), y(y + h));
            if (fill != 0) {
                paint.setStyle(Paint.Style.FILL);
                paint.setColor(fill);
                paint.setPathEffect(null);
                canvas.drawRoundRect(rect, rad * r, rad * r, paint);
            }
            if (stroke != 0) {
                strokeSetup(stroke, strokeW, false);
                canvas.drawRoundRect(rect, rad * r, rad * r, paint);
            }
        }

        @Override
        public void text(String s, float x, float y, float size, int color) {
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(color);
            paint.setPathEffect(null);
            paint.setTextAlign(Paint.Align.CENTER);
            paint.setTextSize(size * r);
            paint.setFakeBoldText(true);
            Paint.FontMetrics fm = paint.getFontMetrics();
            canvas.drawText(s, x(x), y(y) - (fm.ascent + fm.descent) / 2f, paint);
            paint.setFakeBoldText(false);
        }
    }

    // ---------- Táctil ----------

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        // Dedo -> visual (u,v) -> interno (x,y). La lógica sigue en
        // coordenadas internas; la vista vertical solo rota la entrada.
        float[] uv = visualAt(e.getX(), e.getY());
        float[] xy = BoardLayout.toInternal(uv[0], uv[1]);
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                getParent().requestDisallowInterceptTouchEvent(true);
                return onDown(xy[0], xy[1], uv[0], uv[1], e.getX(), e.getY(),
                        e.getEventTime());
            case MotionEvent.ACTION_MOVE:
                return onMove(xy[0], xy[1], uv[0], uv[1], e.getX(), e.getY());
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                return onUp(e.getActionMasked() == MotionEvent.ACTION_CANCEL,
                        e.getEventTime());
            default:
                return super.onTouchEvent(e);
        }
    }

    /** Distancia visual del dedo (u,v) a un punto interno (x,y). */
    private float visualDist(float u, float v, float x, float y) {
        float[] p = BoardLayout.toVisual(x, y);
        return dist(u, v, p[0], p[1]);
    }

    private boolean onDown(float x, float y, float u, float v,
                           float px, float py, long eventTime) {
        dragMoved = false;
        snapshotPending = false;
        swallowGesture = false;
        if (mode == MODE_MOVE) {
            // Elemento más cercano: icono, balón o jugador
            float best = 0.88f;
            dragKind = -1;
            for (int i = 0; i < state.icons.size(); i++) {
                float d = visualDist(u, v, state.icons.get(i).x, state.icons.get(i).y);
                if (d < best) { best = d; dragKind = 2; dragIndex = i; }
            }
            float db = visualDist(u, v, state.ball[0], state.ball[1]);
            if (db < best) { best = db; dragKind = 1; dragIndex = -1; }
            for (int i = 0; i < 12; i++) {
                float d = visualDist(u, v, state.players[i][0], state.players[i][1]);
                if (d < best) { best = d; dragKind = 0; dragIndex = i; }
            }
            if (dragKind == 0) {
                // Jugador: toque corto = menú de acciones, pulsación
                // larga corta = moverlo (también en el banquillo).
                // Aún no se toca el deshacer: solo si entra en arrastre.
                float[] pos = dragPos();
                float[] posUv = BoardLayout.toVisual(pos[0], pos[1]);
                dragOffU = posUv[0] - u;
                dragOffV = posUv[1] - v;
                dragStartX = pos[0];
                dragStartY = pos[1];
                downPx = px;
                downPy = py;
                gesture.down(eventTime);
                handler.removeCallbacks(longPressRunnable);
                handler.postDelayed(longPressRunnable, BoardGesture.LONG_PRESS_MS);
                return true;
            }
            if (menuPlayer >= 0) {
                // Con el menú abierto, tocar fuera (campo, balón o un
                // icono) lo cierra y ese toque no hace nada más.
                dismissActionMenu();
                swallowGesture = true;
                dragKind = -1;
                return true;
            }
            if (dragKind >= 0) {
                // Balón e iconos: arrastre directo, sin pulsación larga.
                float[] pos = dragPos();
                float[] posUv = BoardLayout.toVisual(pos[0], pos[1]);
                dragOffU = posUv[0] - u;
                dragOffV = posUv[1] - v;
                dragStartX = pos[0];
                dragStartY = pos[1];
                pushUndo();
                snapshotPending = true;
            }
            return true;
        } else if (mode == MODE_ARROW || mode == MODE_FREE) {
            tempDrawing = new BoardState.Drawing();
            tempDrawing.arrow = mode == MODE_ARROW;
            tempDrawing.color = drawColor;
            tempDrawing.width = drawWidth;
            tempDrawing.pts.add(new float[]{x, y});
            if (mode == MODE_ARROW) tempDrawing.pts.add(new float[]{x, y});
            return true;
        } else if (mode == MODE_ERASE) {
            eraseAt(u, v);
            return true;
        }
        return true;
    }

    @Override
    protected void onDetachedFromWindow() {
        handler.removeCallbacks(longPressRunnable);
        super.onDetachedFromWindow();
    }

    /** Vence la pulsación larga: el jugador entra en arrastre. */
    private void onLongPressTimer() {
        if (mode != MODE_MOVE || dragKind != 0) return;
        if (!gesture.timer(SystemClock.uptimeMillis())) return;
        dismissActionMenu();
        pushUndo();
        snapshotPending = true;
        highlightPlayer = dragIndex;
        vibrateShort();
        invalidate();
    }

    private void vibrateShort() {
        if (!vibrationEnabled) return;
        Vibrator vib = (Vibrator) getContext().getSystemService(Context.VIBRATOR_SERVICE);
        if (vib != null && vib.hasVibrator()) {
            vib.vibrate(VibrationEffect.createOneShot(30,
                    VibrationEffect.DEFAULT_AMPLITUDE));
        }
    }

    private float[] dragPos() {
        if (dragKind == 0) return state.players[dragIndex];
        if (dragKind == 1) return state.ball;
        BoardState.Icon ic = state.icons.get(dragIndex);
        return new float[]{ic.x, ic.y};
    }

    private void setDragPos(float x, float y) {
        if (dragKind == 0) {
            state.players[dragIndex][0] = x;
            state.players[dragIndex][1] = y;
        } else if (dragKind == 1) {
            state.ball[0] = x;
            state.ball[1] = y;
        } else if (dragKind == 2) {
            state.icons.get(dragIndex).x = x;
            state.icons.get(dragIndex).y = y;
        }
    }

    private boolean onMove(float x, float y, float u, float v, float px, float py) {
        if (swallowGesture) return true;
        if (mode == MODE_MOVE && dragKind == 0 && gesture.isPending()) {
            // Aún esperando: si el dedo se mueve más que la
            // tolerancia, el gesto se cancela (ni menú ni arrastre).
            if (gesture.move(dist(px, py, downPx, downPy))) {
                handler.removeCallbacks(longPressRunnable);
            }
            return true;
        }
        if (mode == MODE_MOVE && dragKind >= 0
                && (dragKind != 0 || gesture.isDragging())) {
            // Posición deseada: el dedo más el desfase visual inicial,
            // convertida a interno (así la ficha sigue al dedo también
            // al entrar/salir de la franja del banquillo).
            float desiredU = u + dragOffU;
            float desiredV = v + dragOffV;
            float[] desired = BoardLayout.toInternal(desiredU, desiredV);
            float nx = clamp(desired[0], -0.3f, 21.4f);
            float ny = clamp(desired[1], -0.5f, 9.5f);
            if (dragKind == 0) {
                // Sin invadir la mitad contraria; el banquillo sí vale
                // para ambos equipos (ver PlayerBounds).
                float[] prev = state.players[dragIndex];
                if (dragIndex < 6 && PlayerBounds.isBench(prev[0], prev[1])
                        && nx > PlayerBounds.NET_X - IconPlacement.PLAYER_R
                        && nx < PlayerBounds.BENCH_CENTER_MIN_X) {
                    // Equipo de abajo saliendo del banquillo hacia la
                    // mitad de arriba: espera en la entrada de la
                    // franja a la altura del dedo, sin saltar de sitio.
                    prev[0] = PlayerBounds.BENCH_CENTER_MIN_X;
                    prev[1] = clamp(desiredV, 0f, 18f) / 2f;
                } else {
                    float[] pos = PlayerBounds.clampDrag(dragIndex < 6, nx, ny,
                            prev[0], prev[1]);
                    prev[0] = pos[0];
                    prev[1] = pos[1];
                }
            } else if (dragKind == 1) {
                state.ball[0] = nx;
                state.ball[1] = ny;
            } else {
                state.icons.get(dragIndex).x = nx;
                state.icons.get(dragIndex).y = ny;
            }
            float[] pos = dragPos();
            if (dist(pos[0], pos[1], dragStartX, dragStartY) > 0.02f) {
                dragMoved = true;
            }
            invalidate();
            return true;
        }
        if (tempDrawing != null) {
            if (tempDrawing.arrow) {
                tempDrawing.pts.set(1, new float[]{x, y});
            } else {
                float[] last = tempDrawing.pts.get(tempDrawing.pts.size() - 1);
                if (dist(x, y, last[0], last[1]) > 0.08f) {
                    tempDrawing.pts.add(new float[]{x, y});
                }
            }
            invalidate();
            return true;
        }
        return true;
    }

    private boolean onUp(boolean cancelled, long eventTime) {
        handler.removeCallbacks(longPressRunnable);
        if (swallowGesture) {
            swallowGesture = false;
            dragKind = -1;
            return true;
        }
        if (mode == MODE_MOVE && dragKind == 0) {
            // Gesto sobre un jugador (toque, pulsación larga o cancelado).
            boolean wasDragging = gesture.isDragging();
            BoardGesture.UpResult result = cancelled
                    ? BoardGesture.UpResult.NONE : gesture.up(eventTime);
            if (cancelled) gesture.cancel();
            highlightPlayer = -1;
            if (result == BoardGesture.UpResult.TAP) {
                int index = dragIndex;
                dragKind = -1;
                if (menuPlayer == index) {
                    dismissActionMenu(); // tocar el mismo jugador lo cierra
                } else {
                    // Abrir junto a él; si estaba en otro, se mueve.
                    menuPlayer = index;
                    float[] p = state.players[index];
                    int w = getWidth(), h = getHeight();
                    if (listener != null) {
                        listener.onPlayerTap(index, sx(p[0], p[1], w, h),
                                sy(p[0], p[1], w, h),
                                scaleFor(w, h) * IconPlacement.PLAYER_R);
                    }
                    invalidate();
                }
                return true;
            }
            if (wasDragging) {
                finishDrag(cancelled);
            }
            // Gesto cancelado por moverse: ni menú ni movimiento.
            dragKind = -1;
            snapshotPending = false;
            invalidate();
            return true;
        }
        if (mode == MODE_MOVE && dragKind >= 0) {
            finishDrag(cancelled);
            dragKind = -1;
            snapshotPending = false;
            return true;
        }
        if (tempDrawing != null) {
            float len = 0;
            for (int i = 1; i < tempDrawing.pts.size(); i++) {
                float[] a = tempDrawing.pts.get(i - 1), b = tempDrawing.pts.get(i);
                len += dist(a[0], a[1], b[0], b[1]);
            }
            if (!cancelled && len > 0.3f && tempDrawing.pts.size() >= 2) {
                pushUndo();
                state.drawings.add(tempDrawing);
                notifyChanged();
            }
            tempDrawing = null;
            invalidate();
            return true;
        }
        return true;
    }

    /** Fin de un arrastre (jugador tras pulsación larga, balón o icono). */
    private void finishDrag(boolean cancelled) {
        if (cancelled) {
            // Arrastre cancelado: vuelve a su sitio y no cuenta como acción.
            setDragPos(dragStartX, dragStartY);
            if (snapshotPending && !undoStack.isEmpty()) undoStack.pop();
            invalidate();
        } else if (!dragMoved && snapshotPending && !undoStack.isEmpty()) {
            undoStack.pop(); // sin desplazamiento: no ensuciar el deshacer
        } else if (dragMoved) {
            if (dragKind == 2) {
                // Icono soltado: se recoloca en un hueco libre (pegado
                // al jugador cercano si lo hay); sin hueco, vuelve a
                // donde estaba en vez de quedarse superpuesto.
                BoardState.Icon ic = state.icons.get(dragIndex);
                float[] spot = placementFor(ic.x, ic.y, dragIndex);
                if (spot != null) {
                    ic.x = spot[0];
                    ic.y = spot[1];
                } else {
                    ic.x = dragStartX;
                    ic.y = dragStartY;
                    Toast.makeText(getContext(),
                            "No hay hueco libre: el icono vuelve a su sitio",
                            Toast.LENGTH_SHORT).show();
                }
            } else {
                // Jugador o balón soltado encima de iconos: se mueven
                // al lado o se eliminan si no hay hueco. Todo dentro
                // del mismo paso de deshacer que el arrastre.
                float[] pos = dragPos();
                int removed = resolveIconsUnder(pos[0], pos[1],
                        dragKind == 0 ? IconPlacement.PLAYER_R : IconPlacement.BALL_R);
                if (removed > 0) {
                    Toast.makeText(getContext(), removed == 1
                                    ? "Icono eliminado: no había hueco libre"
                                    : removed + " iconos eliminados: no había hueco libre",
                            Toast.LENGTH_SHORT).show();
                }
            }
            invalidate();
            notifyChanged();
        }
    }

    private void eraseAt(float u, float v) {
        float best = 0.65f;
        int iconIdx = -1;
        for (int i = 0; i < state.icons.size(); i++) {
            float d = visualDist(u, v, state.icons.get(i).x, state.icons.get(i).y);
            if (d < best) { best = d; iconIdx = i; }
        }
        int drawIdx = -1;
        float bestDraw = 0.4f;
        for (int i = 0; i < state.drawings.size(); i++) {
            BoardState.Drawing d = state.drawings.get(i);
            for (int j = 1; j < d.pts.size(); j++) {
                float[] a = BoardLayout.toVisual(d.pts.get(j - 1)[0], d.pts.get(j - 1)[1]);
                float[] b = BoardLayout.toVisual(d.pts.get(j)[0], d.pts.get(j)[1]);
                float dd = distToSegment(u, v, a, b);
                if (dd < bestDraw) { bestDraw = dd; drawIdx = i; }
            }
        }
        if (iconIdx >= 0 && (drawIdx < 0 || best <= bestDraw)) {
            pushUndo();
            state.icons.remove(iconIdx);
        } else if (drawIdx >= 0) {
            pushUndo();
            state.drawings.remove(drawIdx);
        } else {
            return;
        }
        invalidate();
        notifyChanged();
    }

    private static float dist(float x1, float y1, float x2, float y2) {
        return (float) Math.hypot(x1 - x2, y1 - y2);
    }

    private static float distToSegment(float px, float py, float[] a, float[] b) {
        float dx = b[0] - a[0], dy = b[1] - a[1];
        float len2 = dx * dx + dy * dy;
        float t = len2 == 0 ? 0 : clamp(((px - a[0]) * dx + (py - a[1]) * dy) / len2, 0, 1);
        return dist(px, py, a[0] + t * dx, a[1] + t * dy);
    }
}
