package com.ithmn.voleypizarra;

/**
 * Límites de movimiento de los jugadores (desde la 1.5).
 *
 * Lógica pura en coordenadas de campo (metros), sin dependencias de
 * Android, para poder probarla en JVM.
 *
 * Cada equipo queda en su mitad: la ficha completa (borde incluido)
 * no cruza la línea de red (x=9). Equipo izquierdo (A): centro
 * x &lt;= 9 - radio. Equipo derecho (B): centro x &gt;= 9 + radio.
 * Se mantienen los límites generales anteriores del centro
 * (x -0.3..21.4, y -0.5..9.5), así que se puede seguir saliendo por
 * detrás de la línea de fondo propia (zona de saque) y por los
 * laterales.
 *
 * Excepción: el banquillo lateral (x 18.7..21.3) sigue admitiendo
 * jugadores de ambos equipos. Para el equipo derecho es continuo con
 * su mitad (está tras su línea de fondo); para el izquierdo es una
 * zona permitida separada por la mitad contraria. Al arrastrar, la
 * ficha no atraviesa la mitad contraria: si el dedo entra en ella, la
 * ficha se queda pegada al borde por el que venía (la red si venía de
 * su mitad, la entrada del banquillo si venía del banquillo)
 * deslizándose en vertical, y en cuanto el dedo llega a una zona
 * permitida (su mitad o el banquillo) la ficha entra en ella. Así se
 * puede aparcar y desaparcar con un arrastre directo sin quedarse
 * atascado en las esquinas y sin invadir nunca la mitad contraria.
 */
public final class PlayerBounds {
    public static final float NET_X = 9f;

    // Límites generales del centro, como hasta la 1.4.
    public static final float MIN_X = -0.3f, MAX_X = 21.4f;
    public static final float MIN_Y = -0.5f, MAX_Y = 9.5f;

    // Banquillo dibujado: x 18.7..21.3, y 0..9. Se admite el centro
    // desde que la ficha toca el banquillo (18.7 - radio), para que
    // aparcar en el borde o en el hueco entre campo y banquillo
    // siga funcionando como hasta ahora.
    public static final float BENCH_X0 = 18.7f;
    public static final float BENCH_CENTER_MIN_X = BENCH_X0 - IconPlacement.PLAYER_R;

    private PlayerBounds() {
    }

    private static float clamp(float v, float lo, float hi) {
        return Math.max(lo, Math.min(hi, v));
    }

    /** ¿Está ese centro en la zona del banquillo? */
    public static boolean isBench(float x, float y) {
        return x >= BENCH_CENTER_MIN_X;
    }

    /** ¿Puede estar ahí un jugador de ese equipo? */
    public static boolean isAllowed(boolean leftTeam, float x, float y) {
        if (x < MIN_X || x > MAX_X || y < MIN_Y || y > MAX_Y) return false;
        if (isBench(x, y)) return true;
        return leftTeam ? x <= NET_X - IconPlacement.PLAYER_R
                : x >= NET_X + IconPlacement.PLAYER_R;
    }

    /**
     * Posición resultante de arrastrar un jugador hacia (desiredX,
     * desiredY) viniendo de (prevX, prevY). Devuelve {x, y} siempre
     * dentro de la zona permitida de su equipo (o el banquillo).
     */
    public static float[] clampDrag(boolean leftTeam,
                                    float desiredX, float desiredY,
                                    float prevX, float prevY) {
        float x = clamp(desiredX, MIN_X, MAX_X);
        float y = clamp(desiredY, MIN_Y, MAX_Y);
        if (leftTeam) {
            float ownEdge = NET_X - IconPlacement.PLAYER_R;
            if (x > ownEdge && x < BENCH_CENTER_MIN_X) {
                // Mitad contraria: pegado al borde por el que venía.
                // Si venía de una posición ya ilegal (datos viejos sin
                // sanear), se pega al borde más cercano.
                if (prevX >= BENCH_CENTER_MIN_X) {
                    x = BENCH_CENTER_MIN_X;
                } else if (prevX <= ownEdge) {
                    x = ownEdge;
                } else {
                    x = (x - ownEdge < BENCH_CENTER_MIN_X - x)
                            ? ownEdge : BENCH_CENTER_MIN_X;
                }
            }
        } else {
            float ownEdge = NET_X + IconPlacement.PLAYER_R;
            if (x < ownEdge) x = ownEdge;
        }
        return new float[]{x, y};
    }

    /**
     * Sanea posiciones guardadas por versiones anteriores: quien esté
     * en la mitad contraria pasa al borde de su mitad junto a la red,
     * con la misma y; quien esté en el banquillo se queda. También
     * recorta a los límites generales. Muta el array [12][2]
     * (0-5 equipo izquierdo, 6-11 equipo derecho).
     */
    public static void sanitize(float[][] players) {
        for (int i = 0; i < players.length; i++) {
            boolean leftTeam = i < 6;
            float x = clamp(players[i][0], MIN_X, MAX_X);
            float y = clamp(players[i][1], MIN_Y, MAX_Y);
            if (!isBench(x, y)) {
                if (leftTeam) {
                    x = Math.min(x, NET_X - IconPlacement.PLAYER_R);
                } else {
                    x = Math.max(x, NET_X + IconPlacement.PLAYER_R);
                }
            }
            players[i][0] = x;
            players[i][1] = y;
        }
    }
}
