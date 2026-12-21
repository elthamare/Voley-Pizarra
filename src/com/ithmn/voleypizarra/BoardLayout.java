package com.ithmn.voleypizarra;

/**
 * Transformación entre coordenadas internas de campo y la vista
 * vertical de la pizarra (desde la 1.6).
 *
 * Las coordenadas internas NO cambian respecto a la 1.5 (campo
 * x 0..18, y 0..9, red en x=9, banquillo x 18.7..21.3), así que las
 * jugadas guardadas y el estado actual se cargan sin migración y la
 * lógica de mitades/banquillo/iconos sigue igual. Solo cambia cómo
 * se dibuja y cómo se interpreta el dedo:
 *
 * - Vista (u hacia la derecha, v hacia abajo, en metros): el largo
 *   del campo va en vertical, de abajo hacia arriba. El equipo que
 *   antes estaba a la izquierda (x&lt;9) queda en la mitad de abajo
 *   y el de la derecha (x&gt;9) en la de arriba; la red es la línea
 *   horizontal v=9. En la pista: u = y, v = 18 - x.
 * - Banquillo: en vez de quedar tras la línea de fondo de arriba
 *   (robaría mucho alto), se dibuja como franja vertical estrecha a
 *   la derecha del campo, a todo su alto (u 10..11.6, v 0..18). Su
 *   interior se mapea con x comprimida (18.7..21.3 -&gt; 10..11.6) e
 *   y estirada (0..9 -&gt; v 0..18), de modo que al arrastrar un
 *   jugador a la franja la ficha sigue al dedo a la misma altura y
 *   aparcar/desaparcar es un arrastre lateral directo desde
 *   cualquiera de las dos mitades, sin cruzar la contraria.
 *
 * Lógica pura sin dependencias de Android, para probarla en JVM.
 */
public final class BoardLayout {
    // Mundo visual (metros): pista u 0..9, v 0..18; franja del
    // banquillo a la derecha; márgenes para salir tras los fondos y
    // por los laterales como hasta ahora.
    public static final float WORLD_U0 = -0.7f, WORLD_U1 = 11.9f;
    public static final float WORLD_V0 = -0.8f, WORLD_V1 = 18.8f;

    public static final float COURT_U0 = 0f, COURT_U1 = 9f;
    public static final float COURT_V0 = 0f, COURT_V1 = 18f;
    public static final float NET_V = 9f;

    // Franja del banquillo dibujada.
    public static final float BENCH_U0 = 10.0f, BENCH_U1 = 11.6f;
    public static final float BENCH_V0 = 0f, BENCH_V1 = 18f;

    // Banquillo interno (como en la 1.5): x 18.7..21.3, y 0..9. El
    // centro se admite desde 18.2 (PlayerBounds.BENCH_CENTER_MIN_X).
    private static final float BENCH_X0 = PlayerBounds.BENCH_X0; // 18.7
    private static final float BENCH_X1 = 21.3f;
    /** u a partir de la cual el dedo está en la franja del banquillo. */
    public static final float BENCH_ENTER_U =
            BENCH_U0 + (PlayerBounds.BENCH_CENTER_MIN_X - BENCH_X0)
                    * (BENCH_U1 - BENCH_U0) / (BENCH_X1 - BENCH_X0);

    private BoardLayout() {
    }

    /** ¿Ese punto interno se dibuja en la franja del banquillo? */
    public static boolean isBenchInternal(float x, float y) {
        return x >= PlayerBounds.BENCH_CENTER_MIN_X;
    }

    /** ¿Ese punto visual está en la franja del banquillo? */
    public static boolean isBenchVisual(float u, float v) {
        return u >= BENCH_ENTER_U;
    }

    /** Interno (x,y) -> visual (u,v). */
    public static float[] toVisual(float x, float y) {
        if (isBenchInternal(x, y)) {
            float u = BENCH_U0 + (x - BENCH_X0)
                    * (BENCH_U1 - BENCH_U0) / (BENCH_X1 - BENCH_X0);
            float v = BENCH_V0 + y * (BENCH_V1 - BENCH_V0) / 9f;
            return new float[]{u, v};
        }
        return new float[]{y, 18f - x};
    }

    /** Visual (u,v) -> interno (x,y), sin recortar a los límites. */
    public static float[] toInternal(float u, float v) {
        if (isBenchVisual(u, v)) {
            float x = BENCH_X0 + (u - BENCH_U0)
                    * (BENCH_X1 - BENCH_X0) / (BENCH_U1 - BENCH_U0);
            float y = (v - BENCH_V0) * 9f / (BENCH_V1 - BENCH_V0);
            return new float[]{x, y};
        }
        return new float[]{18f - v, u};
    }
}
