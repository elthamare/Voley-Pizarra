import com.ithmn.voleypizarra.BoardGesture;

/**
 * Tests del gesto sobre un jugador y de la posición del menú de
 * acciones (1.7): toque corto = menú, pulsación larga corta =
 * arrastrar, moverse antes de tiempo cancela; el menú queda siempre
 * entero dentro de la vista, también en esquinas y banquillo.
 */
public class BoardGestureTest {
    static int failures = 0;

    static void check(String label, boolean cond) {
        System.out.println((cond ? "OK   " : "FAIL ") + label);
        if (!cond) failures++;
    }

    // Vista tipo Pixel: 1080 x 1980 px de pizarra; menú 540 x 660.
    static final float VW = 1080, VH = 1980, MW = 540, MH = 660;
    static final float MARGIN = 22, GAP = 22, R = 43;

    static boolean inside(float[] pos) {
        return pos[0] >= MARGIN - 0.01f && pos[1] >= MARGIN - 0.01f
                && pos[0] + MW <= VW - MARGIN + 0.01f
                && pos[1] + MH <= VH - MARGIN + 0.01f;
    }

    public static void main(String[] args) {
        // ---------- Gesto ----------
        BoardGesture g = new BoardGesture(33);

        g.down(1000);
        check("toque corto sin moverse = TAP",
                g.up(1150) == BoardGesture.UpResult.TAP);

        g.down(1000);
        check("temporizador antes de tiempo no arrastra", !g.timer(1200));
        check("y al soltar sigue siendo TAP",
                g.up(1250) == BoardGesture.UpResult.TAP);

        g.down(1000);
        check("pulsación larga entra en arrastre", g.timer(1000 + BoardGesture.LONG_PRESS_MS));
        check("arrastrando se puede mover lejos sin cancelar", !g.move(400));
        check("soltar tras arrastrar = DRAG_END",
                g.up(2000) == BoardGesture.UpResult.DRAG_END);

        g.down(1000);
        check("moverse antes de la pulsación larga cancela", g.move(80));
        check("cancelado: el temporizador ya no arrastra", !g.timer(2000));
        check("cancelado: al soltar ni menú ni arrastre",
                g.up(2100) == BoardGesture.UpResult.NONE);

        g.down(1000);
        check("moverse dentro de la tolerancia no cancela", !g.move(20));
        check("y el toque sigue valiendo",
                g.up(1100) == BoardGesture.UpResult.TAP);

        g.down(1000);
        check("soltar pasado el umbral sin temporizador no es toque",
                g.up(1000 + BoardGesture.LONG_PRESS_MS + 50) == BoardGesture.UpResult.NONE);

        g.down(1000);
        g.timer(1000 + BoardGesture.LONG_PRESS_MS);
        g.cancel();
        check("cancelación del sistema deja el gesto en reposo",
                g.phase() == BoardGesture.Phase.IDLE
                        && g.up(2000) == BoardGesture.UpResult.NONE);

        check("pulsación larga corta (250-300 ms)",
                BoardGesture.LONG_PRESS_MS >= 250 && BoardGesture.LONG_PRESS_MS <= 300);

        // ---------- Posición del menú ----------
        float[] pos = BoardGesture.menuPosition(540, 1400, R, MW, MH, VW, VH, MARGIN, GAP);
        check("jugador abajo: menú encima y centrado",
                pos[2] == 1 && inside(pos) && Math.abs(pos[0] + MW / 2 - 540) < 1);

        pos = BoardGesture.menuPosition(540, 300, R, MW, MH, VW, VH, MARGIN, GAP);
        check("jugador arriba: menú debajo", pos[2] == 0 && inside(pos));

        pos = BoardGesture.menuPosition(540, 990, R, MW, MH, VW, VH, MARGIN, GAP);
        check("jugador junto a la red (centro): menú encima y dentro",
                pos[2] == 1 && inside(pos));

        float[][] anchors = {
                {60, 60}, {1020, 60}, {60, 1920}, {1020, 1920}, // esquinas
                {60, 990}, {1020, 990},                          // laterales
                {540, 40}, {540, 1940},                          // fondos
                {990, 200}, {990, 990}, {990, 1800},             // banquillo
                {540, 990}, {200, 500}, {880, 1500},
        };
        boolean allInside = true;
        for (float[] a : anchors) {
            allInside &= inside(BoardGesture.menuPosition(
                    a[0], a[1], R, MW, MH, VW, VH, MARGIN, GAP));
        }
        check("menú entero dentro en esquinas, fondos, red y banquillo", allInside);

        pos = BoardGesture.menuPosition(990, 990, R, MW, MH, VW, VH, MARGIN, GAP);
        check("banquillo: menú desplazado a la izquierda, sin salirse",
                pos[0] + MW <= VW - MARGIN + 0.01f && pos[0] < 990 - MW / 2);

        pos = BoardGesture.menuPosition(60, 1400, R, MW, MH, VW, VH, MARGIN, GAP);
        check("esquina izquierda: menú pegado al margen izquierdo",
                Math.abs(pos[0] - MARGIN) < 0.01f && inside(pos));

        // Vista pequeña donde el menú no cabe entero ni encima ni debajo.
        pos = BoardGesture.menuPosition(300, 400, R, MW, MH, 600, 800, MARGIN, GAP);
        check("vista pequeña: menú recortado a los márgenes",
                pos[0] >= MARGIN - 0.01f && pos[1] >= MARGIN - 0.01f
                        && pos[0] + MW <= 600 - MARGIN + 0.01f
                        && pos[1] + MH <= 800 - MARGIN + 0.01f);

        System.out.println(failures == 0 ? "TODO OK" : failures + " FALLOS");
        if (failures > 0) System.exit(1);
    }
}
