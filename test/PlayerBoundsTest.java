import com.ithmn.voleypizarra.IconPlacement;
import com.ithmn.voleypizarra.PlayerBounds;

/** Tests de los límites por mitad y banquillo (1.5). */
public class PlayerBoundsTest {
    static int failures = 0;

    static void check(String label, boolean cond) {
        System.out.println((cond ? "OK   " : "FAIL ") + label);
        if (!cond) failures++;
    }

    static boolean near(float a, float b) { return Math.abs(a - b) < 0.001f; }

    public static void main(String[] args) {
        float r = IconPlacement.PLAYER_R;
        float leftEdge = PlayerBounds.NET_X - r;   // 8.5
        float rightEdge = PlayerBounds.NET_X + r;  // 9.5
        float benchMin = PlayerBounds.BENCH_CENTER_MIN_X; // 18.2

        // Izquierda no cruza la red: se pega a ella y desliza en vertical.
        float[] p = PlayerBounds.clampDrag(true, 12, 3, 5, 4.5f);
        check("izquierda no invade: x en el borde de la red",
                near(p[0], leftEdge) && near(p[1], 3));
        p = PlayerBounds.clampDrag(true, 9.4f, 8, leftEdge, 3);
        check("izquierda pegada a la red desliza en vertical",
                near(p[0], leftEdge) && near(p[1], 8));
        check("izquierda en su mitad se mueve libre",
                PlayerBounds.isAllowed(true, leftEdge, 4.5f)
                && !PlayerBounds.isAllowed(true, leftEdge + 0.1f, 4.5f));

        // Derecha no cruza la red.
        p = PlayerBounds.clampDrag(false, 4, 6, 13, 4.5f);
        check("derecha no invade: x en el borde de la red",
                near(p[0], rightEdge) && near(p[1], 6));
        check("derecha en su mitad se mueve libre",
                PlayerBounds.isAllowed(false, rightEdge, 4.5f)
                && !PlayerBounds.isAllowed(false, rightEdge - 0.1f, 4.5f));

        // Detrás de la línea de fondo propia y laterales, como antes.
        p = PlayerBounds.clampDrag(true, -2, -3, 2, 2);
        check("izquierda puede salir por su fondo/lateral",
                near(p[0], PlayerBounds.MIN_X) && near(p[1], PlayerBounds.MIN_Y));
        p = PlayerBounds.clampDrag(false, 18.4f, 10, 16, 4);
        check("derecha puede salir tras su fondo (hacia el banquillo)",
                near(p[0], 18.4f) && near(p[1], PlayerBounds.MAX_Y));

        // Banquillo para ambos: arrastre directo del izquierdo.
        p = PlayerBounds.clampDrag(true, 20, 2, leftEdge, 2);
        check("izquierda entra al banquillo con arrastre directo",
                near(p[0], 20) && near(p[1], 2)
                && PlayerBounds.isAllowed(true, 20, 2));
        p = PlayerBounds.clampDrag(true, 21.4f, 9.5f, 20, 2);
        check("izquierda se mueve por el banquillo y su esquina",
                near(p[0], 21.4f) && near(p[1], 9.5f));
        p = PlayerBounds.clampDrag(false, 20, 7, 16, 7);
        check("derecha entra al banquillo", near(p[0], 20) && near(p[1], 7));

        // Salir del banquillo: no queda en la mitad contraria.
        p = PlayerBounds.clampDrag(true, 12, 2, 20, 2);
        check("izquierda saliendo del banquillo no invade: espera en su entrada",
                near(p[0], benchMin) && near(p[1], 2));
        p = PlayerBounds.clampDrag(true, 12, 8, benchMin, 2);
        check("en la entrada del banquillo desliza en vertical (sin atasco)",
                near(p[0], benchMin) && near(p[1], 8));
        p = PlayerBounds.clampDrag(true, 6, 8, benchMin, 8);
        check("izquierda vuelve a su mitad con arrastre directo",
                near(p[0], 6) && near(p[1], 8));
        p = PlayerBounds.clampDrag(true, 18.0f, 4.5f, 20, 4.5f);
        check("hueco campo-banquillo: se queda en la entrada, no en la mitad",
                near(p[0], benchMin));

        // Recorrido simulado: ningún paso intermedio invade.
        boolean neverInvades = true;
        float[] pos = {4, 4.5f};
        for (float fx = 4; fx <= 20.5f; fx += 0.25f) { // dedo a la derecha
            pos = PlayerBounds.clampDrag(true, fx, 4.5f, pos[0], pos[1]);
            neverInvades &= PlayerBounds.isAllowed(true, pos[0], pos[1]);
        }
        check("recorrido mitad->banquillo nunca invade y acaba aparcado",
                neverInvades && pos[0] >= benchMin);
        for (float fx = 20.5f; fx >= 4; fx -= 0.25f) { // y de vuelta
            pos = PlayerBounds.clampDrag(true, fx, 4.5f, pos[0], pos[1]);
            neverInvades &= PlayerBounds.isAllowed(true, pos[0], pos[1]);
        }
        check("recorrido banquillo->mitad nunca invade y acaba en su mitad",
                neverInvades && near(pos[0], 4));

        // Saneado de jugadas guardadas antiguas.
        float[][] players = new float[12][2];
        for (int i = 0; i < 12; i++) { players[i][0] = i < 6 ? 4 : 14; players[i][1] = 4.5f; }
        players[0] = new float[]{12, 3};      // izquierdo invadiendo
        players[1] = new float[]{20, 2};      // izquierdo en el banquillo
        players[2] = new float[]{8.6f, 7};    // izquierdo cruzando la red
        players[6] = new float[]{5, 6};       // derecho invadiendo
        players[7] = new float[]{20.5f, 8};   // derecho en el banquillo
        players[8] = new float[]{-1, 12};     // derecho fuera de límites
        PlayerBounds.sanitize(players);
        check("saneado: izquierdo invasor al borde de su mitad, misma y",
                near(players[0][0], leftEdge) && near(players[0][1], 3));
        check("saneado: izquierdo en el banquillo se queda",
                near(players[1][0], 20) && near(players[1][1], 2));
        check("saneado: izquierdo cruzando la red retrocede a su borde",
                near(players[2][0], leftEdge) && near(players[2][1], 7));
        check("saneado: derecho invasor al borde de su mitad, misma y",
                near(players[6][0], rightEdge) && near(players[6][1], 6));
        check("saneado: derecho en el banquillo se queda",
                near(players[7][0], 20.5f) && near(players[7][1], 8));
        check("saneado: fuera de límites se recorta y va a su mitad",
                near(players[8][0], rightEdge) && near(players[8][1], PlayerBounds.MAX_Y));
        boolean allAllowed = true;
        for (int i = 0; i < 12; i++) {
            allAllowed &= PlayerBounds.isAllowed(i < 6, players[i][0], players[i][1]);
        }
        check("saneado: los 12 quedan en zona permitida", allAllowed);

        // La ficha más grande sigue cabiendo: 6 por mitad y en el banquillo.
        check("jugador 0.50: diámetro 1 m, caben 2 columnas en el banquillo",
                near(2 * r, 1.0f) && 21.3f - 18.7f >= 2 * 2 * r);

        System.out.println(failures == 0 ? "TODOS LOS TESTS OK" : failures + " FALLOS");
        System.exit(failures == 0 ? 0 : 1);
    }
}
