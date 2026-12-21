import com.ithmn.voleypizarra.Match;

public class MatchTest {
    static int failures = 0;

    static void check(String label, boolean cond) {
        System.out.println((cond ? "OK   " : "FAIL ") + label);
        if (!cond) failures++;
    }

    static void points(Match m, int team, int n) {
        for (int i = 0; i < n; i++) m.addPoint(team);
    }

    /** Lleva el set actual a a-b alternando para no cerrar antes de tiempo. */
    static void toScore(Match m, int a, int b) {
        int ca = m.currentA, cb = m.currentB;
        while (ca < a || cb < b) {
            if (ca < a && (cb >= b || ca <= cb)) { m.addPoint(0); ca++; }
            else { m.addPoint(1); cb++; }
        }
    }

    public static void main(String[] args) {
        // 25-24 no cierra; 26-24 sí
        Match m = new Match(3, "A", "B", 0, 0);
        toScore(m, 24, 24);
        check("24-24 no cierra", m.closedSets.isEmpty());
        int r = m.addPoint(0); // 25-24
        check("25-24 no cierra", r == Match.NONE && m.closedSets.isEmpty());
        r = m.addPoint(0); // 26-24
        check("26-24 cierra set", r == Match.SET_WON && m.setsA == 1);
        check("set cerrado 26-24", m.closedSets.get(0)[0] == 26 && m.closedSets.get(0)[1] == 24);

        // Deshacer tras cierre de set
        check("undo tras cierre", m.undo() && m.setsA == 0 && m.currentA == 25 && m.currentB == 24);

        // Partido al mejor de 3: 2-0 termina, sin tercer set
        Match m2 = new Match(3, "A", "B", 0, 0);
        toScore(m2, 25, 10);
        check("set1 25-10", m2.setsA == 1 && !m2.finished);
        toScore(m2, 25, 12);
        check("2-0 gana partido a 3", m2.finished && m2.winner == 0);
        check("no suma tras fin", m2.addPoint(1) == Match.NONE);
        check("undo reabre partido", m2.undo() && !m2.finished && m2.currentA == 24);

        // Decisivo a 15 en formato a 3
        Match m3 = new Match(3, "A", "B", 0, 0);
        toScore(m3, 25, 20);
        toScore(m3, 20, 25);
        check("1-1, decisivo a 15", m3.currentTarget() == 15);
        toScore(m3, 14, 14);
        r = m3.addPoint(1); // 14-15
        check("14-15 no cierra decisivo", r == Match.NONE && !m3.finished);
        r = m3.addPoint(1); // 14-16
        check("16-14 cierra decisivo y partido", r == Match.MATCH_WON && m3.winner == 1);

        // Formato a 5: cuarto set sigue a 25, quinto a 15
        Match m4 = new Match(5, "A", "B", 0, 0);
        toScore(m4, 25, 20);
        toScore(m4, 25, 20);
        toScore(m4, 20, 25);
        check("2-1 en a5 no termina", !m4.finished && m4.currentTarget() == 25);
        toScore(m4, 20, 25);
        check("2-2 quinto a 15", m4.currentTarget() == 15 && m4.currentSetNumber() == 5);
        toScore(m4, 15, 13);
        check("3-2 gana partido a 5", m4.finished && m4.winner == 0);

        // Sin techo: 30-28
        Match m5 = new Match(5, "A", "B", 0, 0);
        toScore(m5, 28, 28);
        m5.addPoint(0);
        check("29-28 no cierra", m5.closedSets.isEmpty());
        m5.addPoint(0);
        check("30-28 cierra", m5.setsA == 1);

        // Serialización de puntos
        Match m6 = new Match(3, "A", "B", 0, 0);
        toScore(m6, 25, 18);
        points(m6, 1, 3);
        String s = m6.pointsToString();
        Match m7 = new Match(3, "A", "B", 0, 0);
        m7.loadPoints(s);
        check("serializar/recargar puntos", m7.setsA == 1 && m7.currentB == 3 && m7.points.size() == m6.points.size());

        System.out.println(failures == 0 ? "TODOS LOS TESTS OK" : failures + " FALLOS");
        System.exit(failures == 0 ? 0 : 1);
    }
}
