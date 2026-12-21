package com.ithmn.voleypizarra;

import java.util.ArrayList;
import java.util.List;

/**
 * Colocación de iconos de acción sin superposiciones (desde la 1.1).
 *
 * Lógica pura en coordenadas de campo (metros), sin dependencias de
 * Android, para poder probarla en JVM. Un obstáculo es {x, y, radio}.
 * Un hueco es válido si el centro del icono queda dentro del área de
 * la pizarra y no se solapa con ningún obstáculo (jugadores, balón u
 * otros iconos), dejando una pequeña separación visual.
 */
public final class IconPlacement {
    // Jugador algo más grande desde la 1.5 (0.42 -> 0.50, +19 %) para
    // moverlo mejor; el balón crece lo mínimo (0.34 -> 0.36).
    public static final float PLAYER_R = 0.50f;
    public static final float BALL_R = 0.36f;
    public static final float ICON_R = 0.46f;
    public static final float GAP = 0.05f;

    // Límites del centro de un icono (campo + banquillo), como en BoardView.
    public static final float MIN_X = -0.3f, MAX_X = 21.4f;
    public static final float MIN_Y = -0.5f, MAX_Y = 9.5f;

    /** Distancia máxima razonable a la que se busca un hueco alternativo. */
    private static final float MAX_SEARCH = 2.6f;
    private static final float EPS = 0.001f;

    private IconPlacement() {
    }

    public static float clampX(float x) { return Math.max(MIN_X, Math.min(MAX_X, x)); }
    public static float clampY(float y) { return Math.max(MIN_Y, Math.min(MAX_Y, y)); }

    private static float dist(float x1, float y1, float x2, float y2) {
        return (float) Math.hypot(x1 - x2, y1 - y2);
    }

    /** ¿Se solaparía un icono en (x,y) con ese obstáculo? */
    public static boolean overlaps(float x, float y, float[] obstacle) {
        return dist(x, y, obstacle[0], obstacle[1]) < ICON_R + obstacle[2] + GAP - EPS;
    }

    /** ¿Cabe un icono en (x,y) sin solaparse con nada y dentro del área? */
    public static boolean isFree(float x, float y, List<float[]> obstacles) {
        if (x < MIN_X - EPS || x > MAX_X + EPS || y < MIN_Y - EPS || y > MAX_Y + EPS) {
            return false;
        }
        for (float[] o : obstacles) {
            if (overlaps(x, y, o)) return false;
        }
        return true;
    }

    /**
     * Hueco libre en el punto deseado o el más cercano a él.
     * Devuelve {x, y} o null si no hay ninguno a distancia razonable.
     */
    public static float[] findSpot(float desiredX, float desiredY, List<float[]> obstacles) {
        float dx = clampX(desiredX);
        float dy = clampY(desiredY);
        if (isFree(dx, dy, obstacles)) return new float[]{dx, dy};
        return searchAround(dx, dy, obstacles, 0, 0, -1);
    }

    /**
     * Hueco libre pegado a un ancla (jugador o balón), preferentemente
     * hacia el lado del punto preferido (donde se tocó o donde estaba
     * el icono). Si el anillo pegado está lleno, prueba anillos algo
     * más alejados y, por último, el hueco libre más cercano al ancla.
     * Devuelve {x, y} o null si no hay hueco razonable.
     */
    public static float[] findSpotBeside(float anchorX, float anchorY, float anchorR,
                                         float preferredX, float preferredY,
                                         List<float[]> obstacles) {
        double base = Math.atan2(preferredY - anchorY, preferredX - anchorX);
        if (dist(preferredX, preferredY, anchorX, anchorY) < 0.05f) {
            // Toque justo encima: mirar hacia el centro de la pizarra.
            base = Math.atan2(4.5 - anchorY, 10.5 - anchorX);
        }
        float ring = anchorR + ICON_R + GAP;
        for (int extra = 0; extra < 3; extra++) {
            float r = ring + extra * 0.24f;
            for (int step = 0; step <= 12; step++) {
                for (int sign = 0; sign < (step == 0 || step == 12 ? 1 : 2); sign++) {
                    double ang = base + (sign == 0 ? 1 : -1) * step * Math.PI / 12;
                    float x = anchorX + r * (float) Math.cos(ang);
                    float y = anchorY + r * (float) Math.sin(ang);
                    if (isFree(x, y, obstacles)) return new float[]{x, y};
                }
            }
        }
        float px = clampX(anchorX + ring * (float) Math.cos(base));
        float py = clampY(anchorY + ring * (float) Math.sin(base));
        return searchAround(px, py, obstacles, anchorX, anchorY, MAX_SEARCH);
    }

    /** Búsqueda en anillos crecientes alrededor de un centro. */
    private static float[] searchAround(float cx, float cy, List<float[]> obstacles,
                                        float anchorX, float anchorY, float maxAnchorDist) {
        for (float r = 0.14f; r <= MAX_SEARCH; r += 0.14f) {
            int steps = Math.min(72, Math.max(16, (int) (2 * Math.PI * r / 0.14f)));
            for (int i = 0; i < steps; i++) {
                double ang = 2 * Math.PI * i / steps + r; // desfase entre anillos
                float x = cx + r * (float) Math.cos(ang);
                float y = cy + r * (float) Math.sin(ang);
                if (maxAnchorDist >= 0 && dist(x, y, anchorX, anchorY) > maxAnchorDist) continue;
                if (isFree(x, y, obstacles)) return new float[]{x, y};
            }
        }
        return null;
    }

    /**
     * Recoloca (o elimina) los iconos que queden bajo un ancla recién
     * soltada (jugador o balón). Muta las posiciones de {@code icons}
     * y devuelve los índices que sobreviven, en orden.
     *
     * @param fixedObstacles jugadores y balón, incluido el ancla
     */
    public static List<Integer> resolveOverlapping(float anchorX, float anchorY, float anchorR,
                                                   List<float[]> icons,
                                                   List<float[]> fixedObstacles) {
        List<Integer> kept = new ArrayList<>();
        float[] anchor = {anchorX, anchorY, anchorR};
        for (int i = 0; i < icons.size(); i++) {
            float[] icon = icons.get(i);
            if (!overlaps(icon[0], icon[1], anchor)) {
                kept.add(i);
                continue;
            }
            List<float[]> obstacles = new ArrayList<>(fixedObstacles);
            for (int j = 0; j < icons.size(); j++) {
                if (j == i) continue;
                // Los ya eliminados no cuentan como obstáculo.
                if (j < i && !kept.contains(j)) continue;
                obstacles.add(new float[]{icons.get(j)[0], icons.get(j)[1], ICON_R});
            }
            float[] spot = findSpotBeside(anchorX, anchorY, anchorR, icon[0], icon[1], obstacles);
            if (spot != null) {
                icon[0] = spot[0];
                icon[1] = spot[1];
                kept.add(i);
            }
            // Sin hueco: el icono se elimina (no entra en kept).
        }
        return kept;
    }

    /**
     * Deja una lista de iconos sin superposiciones con los obstáculos
     * fijos ni entre ellos (para cargar jugadas antiguas o tras
     * restablecer posiciones). Recoloca cada icono conflictivo junto
     * al obstáculo que lo tapa o en el hueco libre más cercano, y
     * elimina el que no tenga hueco. Muta posiciones y devuelve los
     * índices que sobreviven, en orden.
     */
    public static List<Integer> sanitize(List<float[]> icons, List<float[]> fixedObstacles) {
        List<Integer> kept = new ArrayList<>();
        for (int i = 0; i < icons.size(); i++) {
            float[] icon = icons.get(i);
            List<float[]> obstacles = new ArrayList<>(fixedObstacles);
            for (int j : kept) {
                obstacles.add(new float[]{icons.get(j)[0], icons.get(j)[1], ICON_R});
            }
            if (isFree(clampX(icon[0]), clampY(icon[1]), obstacles)) {
                icon[0] = clampX(icon[0]);
                icon[1] = clampY(icon[1]);
                kept.add(i);
                continue;
            }
            // Ancla: el obstáculo fijo que lo tapa, si lo hay.
            float[] spot = null;
            for (float[] o : fixedObstacles) {
                if (overlaps(icon[0], icon[1], o)) {
                    spot = findSpotBeside(o[0], o[1], o[2], icon[0], icon[1], obstacles);
                    break;
                }
            }
            if (spot == null) spot = findSpot(icon[0], icon[1], obstacles);
            if (spot != null) {
                icon[0] = spot[0];
                icon[1] = spot[1];
                kept.add(i);
            }
        }
        return kept;
    }
}
