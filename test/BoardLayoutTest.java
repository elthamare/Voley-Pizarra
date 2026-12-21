import com.ithmn.voleypizarra.BoardLayout;
import com.ithmn.voleypizarra.PlayerBounds;

/**
 * Tests de la vista vertical de la pizarra (1.6): transformación
 * interno <-> visual, mitades arriba/abajo y franja del banquillo.
 * Las coordenadas internas no cambian, así que los datos de la 1.5
 * se ven igual pero en vertical, sin migración.
 */
public class BoardLayoutTest {
    static int failures = 0;

    static void check(String label, boolean cond) {
        System.out.println((cond ? "OK   " : "FAIL ") + label);
        if (!cond) failures++;
    }

    static boolean near(float a, float b) { return Math.abs(a - b) < 0.001f; }

    public static void main(String[] args) {
        // Equipo antes a la izquierda (x<9) -> mitad de abajo (v>9).
        float[] uv = BoardLayout.toVisual(1.6f, 7.0f); // zona 1 equipo A
        check("equipo A abajo a la derecha (zona 1)",
                near(uv[0], 7.0f) && near(uv[1], 16.4f));
        uv = BoardLayout.toVisual(7.8f, 2.0f); // zona 4 equipo A
        check("equipo A junto a la red, a la izquierda (zona 4)",
                near(uv[0], 2.0f) && near(uv[1], 10.2f));

        // Equipo antes a la derecha (x>9) -> mitad de arriba (v<9).
        uv = BoardLayout.toVisual(16.4f, 2.0f); // zona 1 equipo B
        check("equipo B arriba (zona 1 en su esquina)",
                near(uv[0], 2.0f) && near(uv[1], 1.6f));
        uv = BoardLayout.toVisual(10.2f, 7.0f); // zona 4 equipo B
        check("equipo B junto a la red (zona 4)",
                near(uv[0], 7.0f) && near(uv[1], 7.8f));

        // Red horizontal en el centro; líneas de 3 m a v=6 y v=12.
        check("red en v=9", near(BoardLayout.toVisual(9, 4.5f)[1], BoardLayout.NET_V));
        check("línea de 3 m de arriba en v=6",
                near(BoardLayout.toVisual(12, 4.5f)[1], 6f));
        check("línea de 3 m de abajo en v=12",
                near(BoardLayout.toVisual(6, 4.5f)[1], 12f));

        // Ida y vuelta exacta en la pista (datos 1.5 sin migración).
        float[][] court = {{0, 0}, {18, 9}, {4.5f, 4.5f}, {8.5f, 9.5f},
                {9.5f, -0.5f}, {-0.3f, 2}, {18, 4.5f}};
        boolean roundTrip = true;
        for (float[] p : court) {
            float[] v = BoardLayout.toVisual(p[0], p[1]);
            float[] back = BoardLayout.toInternal(v[0], v[1]);
            roundTrip &= near(back[0], p[0]) && near(back[1], p[1]);
        }
        check("ida y vuelta exacta en la pista", roundTrip);

        // Banquillo interno -> franja derecha a todo el alto.
        uv = BoardLayout.toVisual(18.7f, 0);
        check("banquillo: esquina interna a la franja (arriba)",
                near(uv[0], BoardLayout.BENCH_U0) && near(uv[1], 0));
        uv = BoardLayout.toVisual(21.3f, 9);
        check("banquillo: esquina interna a la franja (abajo)",
                near(uv[0], BoardLayout.BENCH_U1) && near(uv[1], 18));
        uv = BoardLayout.toVisual(20, 4.5f);
        check("banquillo: centro de la franja a media altura",
                uv[0] > BoardLayout.BENCH_U0 && uv[0] < BoardLayout.BENCH_U1
                && near(uv[1], 9));

        // Ida y vuelta exacta en el banquillo.
        float[][] bench = {{18.2f, 0}, {20, 4.5f}, {21.3f, 9}, {19, 7.5f}};
        roundTrip = true;
        for (float[] p : bench) {
            float[] v = BoardLayout.toVisual(p[0], p[1]);
            float[] back = BoardLayout.toInternal(v[0], v[1]);
            roundTrip &= near(back[0], p[0]) && near(back[1], p[1]);
        }
        check("ida y vuelta exacta en el banquillo", roundTrip);

        // El dedo en la franja es banquillo para ambos equipos, a la
        // altura del dedo; el dedo en la pista no.
        float[] xy = BoardLayout.toInternal(10.8f, 3); // franja, arriba
        check("dedo en la franja arriba: banquillo permitido a ambos",
                PlayerBounds.isAllowed(true, xy[0], xy[1])
                && PlayerBounds.isAllowed(false, xy[0], xy[1])
                && near(BoardLayout.toVisual(xy[0], xy[1])[1], 3));
        xy = BoardLayout.toInternal(10.8f, 15); // franja, abajo
        check("dedo en la franja abajo: banquillo a la altura del dedo",
                PlayerBounds.isBench(xy[0], xy[1])
                && near(BoardLayout.toVisual(xy[0], xy[1])[1], 15));
        check("dedo en la pista no es banquillo",
                !BoardLayout.isBenchVisual(9.4f, 9)
                && BoardLayout.isBenchVisual(BoardLayout.BENCH_ENTER_U, 9));

        // Arrastrar hacia la mitad contraria en vertical: la lógica
        // interna no cambia y la ficha se pega a la red (v=9.5 abajo,
        // v=8.5 arriba) deslizándose en horizontal.
        float[] desired = BoardLayout.toInternal(3, 4); // dedo arriba
        float[] pos = PlayerBounds.clampDrag(true, desired[0], desired[1], 4, 3);
        uv = BoardLayout.toVisual(pos[0], pos[1]);
        check("equipo de abajo no invade arriba: pegado a la red",
                near(uv[1], 9.5f) && near(uv[0], 3));
        desired = BoardLayout.toInternal(6, 14); // dedo abajo
        pos = PlayerBounds.clampDrag(false, desired[0], desired[1], 14, 6);
        uv = BoardLayout.toVisual(pos[0], pos[1]);
        check("equipo de arriba no invade abajo: pegado a la red",
                near(uv[1], 8.5f) && near(uv[0], 6));

        // Aparcar desde abajo y desde arriba con arrastre lateral:
        // dedo a la franja -> posición permitida a esa altura.
        desired = BoardLayout.toInternal(10.8f, 16);
        pos = PlayerBounds.clampDrag(true, desired[0], desired[1], 2, 7);
        check("aparcar desde la mitad de abajo",
                PlayerBounds.isBench(pos[0], pos[1])
                && near(BoardLayout.toVisual(pos[0], pos[1])[1], 16));
        desired = BoardLayout.toInternal(10.8f, 2);
        pos = PlayerBounds.clampDrag(false, desired[0], desired[1], 16, 2);
        check("aparcar desde la mitad de arriba",
                PlayerBounds.isBench(pos[0], pos[1])
                && near(BoardLayout.toVisual(pos[0], pos[1])[1], 2));

        // Salir del banquillo a la mitad propia; hacia la contraria
        // el equipo de abajo espera en la entrada de la franja (lo
        // resuelve BoardView con la altura del dedo) y el de arriba
        // se pega a la red.
        desired = BoardLayout.toInternal(4, 15);
        pos = PlayerBounds.clampDrag(true, desired[0], desired[1], 20, 7.5f);
        check("desaparcar a la mitad de abajo",
                near(pos[0], 3) && near(pos[1], 4));
        desired = BoardLayout.toInternal(4, 3);
        pos = PlayerBounds.clampDrag(false, desired[0], desired[1], 20, 1.5f);
        check("desaparcar a la mitad de arriba",
                near(pos[0], 15) && near(pos[1], 4));

        // Mundo visual vertical y campo lo más grande posible: el
        // ancho manda en un móvil en vertical.
        float worldW = BoardLayout.WORLD_U1 - BoardLayout.WORLD_U0;
        float worldH = BoardLayout.WORLD_V1 - BoardLayout.WORLD_V0;
        check("mundo visual vertical (más alto que ancho)",
                worldH > worldW && near(worldW, 12.6f) && near(worldH, 19.6f));

        System.out.println(failures == 0 ? "TODOS LOS TESTS OK" : failures + " FALLOS");
        System.exit(failures == 0 ? 0 : 1);
    }
}
