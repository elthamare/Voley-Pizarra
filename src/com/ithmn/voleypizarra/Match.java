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
 * secuencia de acciones (sumar o restar un punto), así deshacer es
 * quitar la última acción, también si fue una resta.
 */
public class Match {
    public static final int NONE = 0;
    public static final int SET_WON = 1;
    public static final int MATCH_WON = 2;

    public final int format; // 3 o 5
    public final String[] names = new String[2];
    public final int[] colors = new int[2];
    // Acciones: 0/1 = punto para A/B; 2/3 = resta un punto a A/B (1.5).
    public final List<Integer> actions = new ArrayList<>();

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
        actions.add(team);
        recompute();
        if (finished) return MATCH_WON;
        // Si el último punto cerró un set, el marcador actual está a 0-0
        // y hay un set cerrado más que puntos de set en curso.
        if (currentA == 0 && currentB == 0 && !closedSets.isEmpty()) return SET_WON;
        return NONE;
    }

    /**
     * Resta un punto del set en curso a ese equipo, para corregir un
     * despiste. No reabre sets cerrados ni toca su historial: si el
     * equipo está a 0 en el set actual (incluido justo tras cerrarse
     * un set) o el partido ya terminó, no hace nada y devuelve false.
     * Restar tampoco cierra un set aunque deje diferencia de 2 con el
     * objetivo alcanzado (p. ej. 25-24 -> 25-23): el cierre solo se
     * comprueba al sumar. La resta queda en el historial de acciones,
     * así que Deshacer la revierte como cualquier punto.
     */
    public boolean subtractPoint(int team) {
        if (!canSubtract(team)) return false;
        actions.add(team + 2);
        recompute();
        return true;
    }

    public boolean canSubtract(int team) {
        if (finished) return false;
        return (team == 0 ? currentA : currentB) > 0;
    }

    /** Revierte la última acción, aunque hubiera cerrado set o partido. */
    public boolean undo() {
        if (actions.isEmpty()) return false;
        actions.remove(actions.size() - 1);
        recompute();
        return true;
    }

    public boolean canUndo() {
        return !actions.isEmpty();
    }

    private void recompute() {
        closedSets.clear();
        currentA = 0;
        currentB = 0;
        setsA = 0;
        setsB = 0;
        finished = false;
        winner = -1;
        for (int action : actions) {
            if (finished) break;
            if (action >= 2) {
                // Resta sobre el set en curso; nunca bajo cero y sin
                // comprobar cierre de set (solo se cierra al sumar).
                if (action == 2) currentA = Math.max(0, currentA - 1);
                else currentB = Math.max(0, currentB - 1);
                continue;
            }
            if (action == 0) currentA++; else currentB++;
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

    /**
     * Serializa las acciones como cadena de dígitos '0'..'3'
     * (0/1 sumar a A/B, 2/3 restar a A/B). Las cadenas guardadas por
     * versiones anteriores solo traen '0'/'1' y se leen igual.
     */
    public String pointsToString() {
        StringBuilder sb = new StringBuilder(actions.size());
        for (int a : actions) sb.append((char) ('0' + a));
        return sb.toString();
    }

    public void loadPoints(String s) {
        actions.clear();
        if (s != null) {
            for (int i = 0; i < s.length(); i++) {
                char c = s.charAt(i);
                if (c >= '0' && c <= '3') actions.add(c - '0');
            }
        }
        recompute();
    }
}
