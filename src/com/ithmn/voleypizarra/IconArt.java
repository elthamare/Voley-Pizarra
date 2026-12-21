package com.ithmn.voleypizarra;

/**
 * Pictogramas de las acciones de la pizarra (desde la 1.5).
 *
 * No existe una simbología oficial de acciones para pizarras de voley
 * (las letras S/R/C/G/B son abreviaturas de scouting y cada entrenador
 * usa sus líneas), así que cada icono es un dibujo reconocible —
 * balón, manos, red — con la letra como distintivo pequeño en una
 * esquina inferior para no perder la referencia.
 *
 * La geometría es pura (coordenadas normalizadas: centro 0,0, radio
 * del icono 1, y hacia abajo) y se vuelca sobre un {@link Sink}; la
 * app lo implementa con Canvas y la lámina de previsualización de los
 * tests con AWT, así lo revisado es lo que se dibuja.
 */
public final class IconArt {
    public static final int[] COLORS = {
            0xFFF9A825, // saque, ámbar
            0xFF00838F, // recepción, turquesa
            0xFF6A1B9A, // colocación, morado
            0xFFC62828, // golpeo, rojo
            0xFF37474F}; // bloqueo, gris azulado
    public static final String[] LETTERS = {"S", "R", "C", "G", "B"};

    private static final int DARK = 0xFF263238;
    private static final int WHITE = 0xFFFFFFFF;
    private static final int ORANGE_DARK = 0xFFE65100; // el ámbar solo no contrasta
    private static final int GRID = 0xFF90A4AE;

    /** Destino de dibujo en coordenadas normalizadas del icono. */
    public interface Sink {
        /** Círculo; color 0 = no pintar esa parte. */
        void circle(float x, float y, float r, int fill, int stroke, float strokeW);

        void line(float x1, float y1, float x2, float y2, int color, float w);

        /** Curva cuadrática; dashed para trayectorias punteadas. */
        void quad(float x1, float y1, float cx, float cy, float x2, float y2,
                  int color, float w, boolean dashed);

        void polygon(float[] xs, float[] ys, int fill);

        void roundRect(float x, float y, float w, float h, float rad,
                       int fill, int stroke, float strokeW);

        /** Letra centrada en (x, y), con ese tamaño de fuente. */
        void text(String s, float x, float y, float size, int color);
    }

    private IconArt() {
    }

    /** Icono completo: fondo blanco, borde de color, pictograma y letra. */
    public static void draw(Sink sink, int type) {
        int color = COLORS[type];
        sink.circle(0, 0, 0.96f, WHITE, color, 0.13f);
        switch (type) {
            case 0: saque(sink); break;
            case 1: recepcion(sink, color); break;
            case 2: colocacion(sink, color); break;
            case 3: golpeo(sink, color); break;
            default: bloqueo(sink, color); break;
        }
        // Distintivo con la letra en la esquina inferior derecha
        // (en el saque, naranja oscuro: el ámbar no contrasta con blanco).
        sink.circle(0.68f, 0.68f, 0.30f, type == 0 ? ORANGE_DARK : color, WHITE, 0.06f);
        sink.text(LETTERS[type], 0.68f, 0.68f, 0.42f, WHITE);
    }

    /** Balón blanco con costuras de color. */
    private static void ball(Sink s, float x, float y, float r, int seam) {
        s.circle(x, y, r, WHITE, DARK, 0.08f);
        s.quad(x - r * 0.92f, y - r * 0.35f, x, y + r * 0.45f,
                x + r * 0.92f, y - r * 0.35f, seam, 0.09f, false);
        s.quad(x - r * 0.35f, y - r * 0.92f, x + r * 0.45f, y,
                x - r * 0.35f, y + r * 0.92f, seam, 0.09f, false);
    }

    /** Saque: balón que sale en arco punteado desde la línea de fondo. */
    private static void saque(Sink s) {
        s.line(-0.74f, 0.74f, -0.30f, 0.74f, DARK, 0.09f); // línea de fondo
        s.quad(-0.66f, 0.62f, -0.58f, -0.30f, 0.10f, -0.40f,
                ORANGE_DARK, 0.09f, true); // trayectoria
        s.polygon(new float[]{0.24f, -0.02f, 0.04f},
                new float[]{-0.42f, -0.52f, -0.18f}, ORANGE_DARK); // punta
        ball(s, 0.40f, -0.38f, 0.32f, ORANGE_DARK);
    }

    /** Recepción: plataforma de antebrazos con el balón encima. */
    private static void recepcion(Sink s, int color) {
        ball(s, 0, -0.50f, 0.33f, color);
        // Antebrazos en V abierta, manos juntas en el centro.
        s.line(-0.76f, -0.04f, -0.04f, 0.36f, DARK, 0.20f);
        s.line(0.76f, -0.04f, 0.04f, 0.36f, DARK, 0.20f);
        // Mangas de color en los extremos.
        s.line(-0.76f, -0.04f, -0.54f, 0.08f, color, 0.22f);
        s.line(0.76f, -0.04f, 0.54f, 0.08f, color, 0.22f);
        s.circle(0, 0.38f, 0.15f, WHITE, DARK, 0.07f); // manos unidas
    }

    /** Colocación: cestita de manos sobre la cabeza, balón encima. */
    private static void colocacion(Sink s, int color) {
        ball(s, 0, -0.50f, 0.34f, color);
        // Manos abiertas bajo el balón, dedos hacia arriba.
        for (int sign = -1; sign <= 1; sign += 2) {
            s.quad(sign * 0.58f, -0.04f, sign * 0.48f, 0.34f,
                    sign * 0.12f, 0.30f, DARK, 0.17f, false); // palma
            s.line(sign * 0.58f, -0.04f, sign * 0.66f, -0.30f, DARK, 0.10f);
            s.line(sign * 0.50f, 0.04f, sign * 0.52f, -0.26f, DARK, 0.10f);
            s.line(sign * 0.41f, 0.10f, sign * 0.38f, -0.18f, DARK, 0.10f);
        }
        s.circle(0, 0.54f, 0.22f, WHITE, DARK, 0.08f); // cabeza
    }

    /** Golpeo: mano que remata el balón hacia abajo, con impacto. */
    private static void golpeo(Sink s, int color) {
        // Líneas de impacto a la izquierda del balón.
        s.line(-0.68f, -0.68f, -0.52f, -0.52f, color, 0.09f);
        s.line(-0.80f, -0.28f, -0.64f, -0.28f, color, 0.09f);
        s.line(-0.68f, 0.10f, -0.52f, -0.04f, color, 0.09f);
        ball(s, -0.24f, -0.24f, 0.37f, color);
        // Brazo desde arriba a la derecha y mano sobre el balón.
        s.line(0.62f, -0.68f, 0.06f, -0.46f, DARK, 0.18f);
        s.line(0.62f, -0.68f, 0.42f, -0.59f, color, 0.20f); // manga
        s.circle(0.02f, -0.44f, 0.15f, WHITE, DARK, 0.07f); // mano
        // Flecha del golpe, diagonal hacia abajo.
        s.line(-0.14f, 0.14f, 0.14f, 0.44f, color, 0.15f);
        s.polygon(new float[]{0.34f, -0.06f, 0.36f},
                new float[]{0.66f, 0.56f, 0.30f}, color);
    }

    /** Bloqueo: dos manos abiertas sobre la red, formando muro. */
    private static void bloqueo(Sink s, int color) {
        // Red: banda superior y malla.
        for (float x = -0.66f; x <= 0.67f; x += 0.22f) {
            s.line(x, 0.20f, x, 0.76f, GRID, 0.05f);
        }
        s.line(-0.78f, 0.39f, 0.78f, 0.39f, GRID, 0.05f);
        s.line(-0.78f, 0.58f, 0.78f, 0.58f, GRID, 0.05f);
        s.line(-0.78f, 0.76f, 0.78f, 0.76f, GRID, 0.05f);
        s.line(-0.78f, 0.20f, 0.78f, 0.20f, color, 0.14f); // banda
        // Manos sobre la red.
        for (int sign = -1; sign <= 1; sign += 2) {
            float cx = sign * 0.40f;
            s.line(cx, 0.04f, cx, 0.20f, DARK, 0.16f); // muñeca
            s.roundRect(cx - 0.21f, -0.44f, 0.42f, 0.50f, 0.10f,
                    WHITE, DARK, 0.08f); // palma
            // Dedos extendidos hacia arriba.
            s.line(cx - 0.14f, -0.42f, cx - 0.17f, -0.74f, DARK, 0.10f);
            s.line(cx, -0.44f, cx, -0.78f, DARK, 0.10f);
            s.line(cx + 0.14f, -0.42f, cx + 0.17f, -0.74f, DARK, 0.10f);
            // Pulgar hacia el centro.
            s.line(cx - sign * 0.20f, -0.18f, cx - sign * 0.34f, -0.38f, DARK, 0.09f);
        }
    }
}
