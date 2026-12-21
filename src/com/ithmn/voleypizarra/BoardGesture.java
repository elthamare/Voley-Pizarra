package com.ithmn.voleypizarra;

/**
 * Gesto sobre un jugador y posición del menú de acciones (1.7).
 *
 * Lógica pura sin dependencias de Android, para probarla en JVM:
 *
 * - Toque corto sobre un jugador: abre el menú de acciones junto a
 *   él. Pulsación larga corta: entra en arrastre para moverlo. Si
 *   el dedo se desplaza más que el umbral de tolerancia antes de
 *   cumplirse la pulsación larga, el gesto se cancela: ni menú ni
 *   movimiento al soltar.
 * - El menú flotante se coloca preferentemente encima del jugador;
 *   si no cabe, debajo, y siempre entero dentro de la vista
 *   (jugadores en esquinas, junto a la red, en la línea de fondo o
 *   en el banquillo de la derecha).
 */
public final class BoardGesture {
    /** Pulsación larga corta para empezar a mover un jugador. */
    public static final long LONG_PRESS_MS = 280;

    public enum Phase { IDLE, PENDING, DRAGGING, CANCELLED }

    public enum UpResult { NONE, TAP, DRAG_END }

    private final float slopPx;
    private Phase phase = Phase.IDLE;
    private long downTime;

    /** @param slopPx desplazamiento máximo del dedo sin cancelar. */
    public BoardGesture(float slopPx) {
        this.slopPx = slopPx;
    }

    public Phase phase() { return phase; }
    public boolean isPending() { return phase == Phase.PENDING; }
    public boolean isDragging() { return phase == Phase.DRAGGING; }

    /** El dedo baja sobre un jugador: empieza la espera. */
    public void down(long now) {
        phase = Phase.PENDING;
        downTime = now;
    }

    /**
     * El dedo se ha desplazado {@code distPx} desde donde bajó.
     * Devuelve true si el gesto acaba de cancelarse por moverse
     * antes de la pulsación larga.
     */
    public boolean move(float distPx) {
        if (phase == Phase.PENDING && distPx > slopPx) {
            phase = Phase.CANCELLED;
            return true;
        }
        return false;
    }

    /**
     * Vence el temporizador de pulsación larga. Devuelve true si se
     * entra en arrastre (el dedo sigue quieto sobre el jugador).
     */
    public boolean timer(long now) {
        if (phase == Phase.PENDING && now - downTime >= LONG_PRESS_MS) {
            phase = Phase.DRAGGING;
            return true;
        }
        return false;
    }

    /**
     * El dedo se levanta: TAP si fue un toque corto sin moverse,
     * DRAG_END si se estaba arrastrando, NONE si el gesto se había
     * cancelado o no había gesto. Si el dedo se levanta pasado el
     * umbral sin que el temporizador hubiera entrado aún, no cuenta
     * como toque (era una pulsación larga).
     */
    public UpResult up(long now) {
        Phase before = phase;
        phase = Phase.IDLE;
        if (before == Phase.PENDING) {
            return now - downTime < LONG_PRESS_MS ? UpResult.TAP : UpResult.NONE;
        }
        if (before == Phase.DRAGGING) return UpResult.DRAG_END;
        return UpResult.NONE;
    }

    /** Cancelación del sistema (ACTION_CANCEL) o cambio de modo. */
    public void cancel() {
        phase = Phase.IDLE;
    }

    /**
     * Posición (esquina superior izquierda, en píxeles) del menú
     * flotante junto a un jugador, siempre entero dentro de la
     * vista. Preferencia: encima del jugador; si no cabe, debajo;
     * si no cabe en ninguno de los dos lados, el lado con más sitio
     * y recorte a los márgenes. En horizontal se centra sobre el
     * jugador y se recorta a los márgenes (banquillo a la derecha,
     * esquinas).
     *
     * @return {x, y, encima ? 1 : 0}
     */
    public static float[] menuPosition(float anchorX, float anchorY, float anchorR,
                                       float menuW, float menuH,
                                       float viewW, float viewH,
                                       float margin, float gap) {
        float x = clamp(anchorX - menuW / 2f, margin,
                Math.max(margin, viewW - margin - menuW));
        float yAbove = anchorY - anchorR - gap - menuH;
        float yBelow = anchorY + anchorR + gap;
        boolean above;
        float y;
        if (yAbove >= margin) {
            above = true;
            y = yAbove;
        } else if (yBelow + menuH <= viewH - margin) {
            above = false;
            y = yBelow;
        } else {
            // No cabe entero ni encima ni debajo: lado con más sitio.
            above = anchorY > viewH / 2f;
            y = clamp(above ? yAbove : yBelow, margin,
                    Math.max(margin, viewH - margin - menuH));
        }
        return new float[]{x, y, above ? 1f : 0f};
    }

    private static float clamp(float v, float lo, float hi) {
        return Math.max(lo, Math.min(hi, v));
    }
}
