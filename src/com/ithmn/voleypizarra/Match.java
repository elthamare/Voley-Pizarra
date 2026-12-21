package com.ithmn.voleypizarra;

import java.util.ArrayList;
import java.util.List;

/**
 * Lógica pura de puntuación de un partido de voleibol (sin Android,
 * para poder probarla en la JVM).
 *
 * Reglas: partido al mejor de 3 o de 5 sets. Sets a 25 puntos con
 * diferencia mínima de 2 y sin techo; el set decisivo (3.º o 5.º)
 * a 15 con diferencia de 2. El estado se deriva reproduciendo la
 * secuencia de puntos, así deshacer es quitar el último punto.
 */
public class Match {
    public static final int NONE = 0;
    public static final int SET_WON = 1;
    public static final int MATCH_WON = 2;

    public final int format; // 3 o 5
    public final String[] names = new String[2];
    public final int[] colors = new int[2];
    public final List<Integer> points = new ArrayList<>(); // 0 o 1 por punto

    // Estado derivado (se recalcula en recompute())
    public final List<int[]> closedSets = new ArrayList<>(); // [puntosA, puntosB]
    public int currentA, currentB;
    public int setsA, setsB;
    public boolean finished;
    public int winner = -1;

    public Match(int format, String nameA, String nameB, int colorA, int colorB) {
        this.format = (format == 5) ? 5 : 3;
        names[0] = nameA;
        names[1] = nameB;
        colors[0] = colorA;
        colors[1] = colorB;
        recompute();
    }

    public int setsToWin() {
        return format / 2 + 1;
    }

    /** Puntos objetivo del set en curso (25, o 15 en el decisivo). */
    public int currentTarget() {
        int setIndex = closedSets.size(); // 0-based
        return (setIndex == format - 1) ? 15 : 25;
    }

    public int currentSetNumber() {
        return Math.min(closedSets.size() + 1, format);
    }

    /** Añade un punto al equipo (0 o 1). Devuelve NONE/SET_WON/MATCH_WON. */
    public int addPoint(int team) {
        if (finished) return NONE;
        points.add(team);
        recompute();
        if (finished) return MATCH_WON;
        // Si el último punto cerró un set, el marcador actual está a 0-0
        // y hay un set cerrado más que puntos de set en curso.
        if (currentA == 0 && currentB == 0 && !closedSets.isEmpty()) return SET_WON;
        return NONE;
    }

    /** Revierte el último punto, aunque hubiera cerrado set o partido. */
    public boolean undo() {
        if (points.isEmpty()) return false;
        points.remove(points.size() - 1);
        recompute();
        return true;
    }

    public boolean canUndo() {
        return !points.isEmpty();
    }

    private void recompute() {
        closedSets.clear();
        currentA = 0;
        currentB = 0;
        setsA = 0;
        setsB = 0;
        finished = false;
        winner = -1;
        for (int team : points) {
            if (finished) break;
            if (team == 0) currentA++; else currentB++;
            int target = (closedSets.size() == format - 1) ? 15 : 25;
            int hi = Math.max(currentA, currentB);
            int diff = Math.abs(currentA - currentB);
            if (hi >= target && diff >= 2) {
                closedSets.add(new int[]{currentA, currentB});
                if (currentA > currentB) setsA++; else setsB++;
                currentA = 0;
                currentB = 0;
                if (setsA >= setsToWin() || setsB >= setsToWin()) {
                    finished = true;
                    winner = (setsA > setsB) ? 0 : 1;
                }
            }
        }
    }

    /** Serializa la secuencia de puntos como cadena de '0'/'1'. */
    public String pointsToString() {
        StringBuilder sb = new StringBuilder(points.size());
        for (int p : points) sb.append(p == 0 ? '0' : '1');
        return sb.toString();
    }

    public void loadPoints(String s) {
        points.clear();
        if (s != null) {
            for (int i = 0; i < s.length(); i++) {
                char c = s.charAt(i);
                if (c == '0' || c == '1') points.add(c - '0');
            }
        }
        recompute();
    }
}
