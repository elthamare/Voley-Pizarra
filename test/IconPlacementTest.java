import com.ithmn.voleypizarra.IconPlacement;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** Tests de la colocación de iconos sin superposiciones (1.1). */
public class IconPlacementTest {
    static int failures = 0;

    static void check(String label, boolean cond) {
        System.out.println((cond ? "OK   " : "FAIL ") + label);
        if (!cond) failures++;
    }

    static float dist(float x1, float y1, float x2, float y2) {
        return (float) Math.hypot(x1 - x2, y1 - y2);
    }

    static List<float[]> obstacles(float[]... obs) {
        return new ArrayList<>(Arrays.asList(obs));
    }

    static float[] player(float x, float y) {
        return new float[]{x, y, IconPlacement.PLAYER_R};
    }

    static float[] ball(float x, float y) {
        return new float[]{x, y, IconPlacement.BALL_R};
    }

    static float[] icon(float x, float y) {
        return new float[]{x, y, IconPlacement.ICON_R};
    }

    /** Obstáculos en rejilla que tapan toda el área alrededor de (cx,cy). */
    static List<float[]> crowded(float cx, float cy) {
        List<float[]> obs = new ArrayList<>();
        for (float x = cx - 3; x <= cx + 3; x += 0.75f) {
            for (float y = cy - 3; y <= cy + 3; y += 0.75f) {
                obs.add(player(x, y));
            }
        }
        return obs;
    }

    public static void main(String[] args) {
        float minPlayerIcon = IconPlacement.PLAYER_R + IconPlacement.ICON_R + IconPlacement.GAP;
        float minIconIcon = 2 * IconPlacement.ICON_R + IconPlacement.GAP;

        // 1. Icono tocado encima de un jugador: va a un hueco pegado a él,
        //    hacia el lado tocado, sin solaparse.
        List<float[]> obs = obstacles(player(5, 4.5f), ball(9, 4.5f));
        float[] spot = IconPlacement.findSpotBeside(5, 4.5f, IconPlacement.PLAYER_R,
                5.2f, 4.5f, obs);
        check("icono sobre jugador encuentra hueco", spot != null);
        check("hueco pegado al jugador", spot != null
                && Math.abs(dist(spot[0], spot[1], 5, 4.5f) - minPlayerIcon) < 0.01f);
        check("hueco hacia el lado tocado (derecha)", spot != null && spot[0] > 5);
        check("hueco sin solapar", spot != null && IconPlacement.isFree(spot[0], spot[1], obs));

        // Toque justo en el centro del jugador también se resuelve.
        float[] spotC = IconPlacement.findSpotBeside(5, 4.5f, IconPlacement.PLAYER_R,
                5, 4.5f, obs);
        check("toque en el centro del jugador se recoloca", spotC != null
                && IconPlacement.isFree(spotC[0], spotC[1], obs));

        // 2. Dos iconos no se solapan: el segundo en el mismo sitio se desplaza.
        List<float[]> obs2 = obstacles(player(2, 2), icon(7, 4.5f));
        float[] spot2 = IconPlacement.findSpot(7, 4.5f, obs2);
        check("segundo icono en el mismo sitio se desplaza", spot2 != null
                && dist(spot2[0], spot2[1], 7, 4.5f) >= minIconIcon - 0.01f
                && IconPlacement.isFree(spot2[0], spot2[1], obs2));

        // Junto a un jugador con el primer hueco ocupado: usa el siguiente.
        List<float[]> obs2b = obstacles(player(5, 4.5f), icon(5 + minPlayerIcon, 4.5f));
        float[] spot2b = IconPlacement.findSpotBeside(5, 4.5f, IconPlacement.PLAYER_R,
                5.3f, 4.5f, obs2b);
        check("hueco preferido ocupado: usa otro junto al jugador", spot2b != null
                && IconPlacement.isFree(spot2b[0], spot2b[1], obs2b)
                && dist(spot2b[0], spot2b[1], 5, 4.5f) < minPlayerIcon + 0.5f);

        // 3. Jugador soltado encima de un icono: el icono se recoloca al lado.
        List<float[]> icons = new ArrayList<>(Arrays.asList(
                new float[]{6, 4.5f}, new float[]{12, 2}));
        List<float[]> fixed = obstacles(player(6, 4.5f), ball(9, 4.5f));
        List<Integer> kept = IconPlacement.resolveOverlapping(
                6, 4.5f, IconPlacement.PLAYER_R, icons, fixed);
        check("jugador sobre icono: icono sobrevive", kept.size() == 2);
        check("jugador sobre icono: recolocado al lado sin solapar",
                dist(icons.get(0)[0], icons.get(0)[1], 6, 4.5f) >= minPlayerIcon - 0.01f
                        && dist(icons.get(0)[0], icons.get(0)[1], 6, 4.5f) < minPlayerIcon + 0.5f);
        check("icono no afectado no se mueve",
                icons.get(1)[0] == 12 && icons.get(1)[1] == 2);

        // Varios iconos bajo el mismo jugador: todos recolocados sin solaparse.
        List<float[]> icons3 = new ArrayList<>(Arrays.asList(
                new float[]{6, 4.5f}, new float[]{6.2f, 4.4f}, new float[]{5.8f, 4.6f}));
        List<Integer> kept3 = IconPlacement.resolveOverlapping(
                6, 4.5f, IconPlacement.PLAYER_R, icons3, fixed);
        boolean allFree = kept3.size() == 3;
        for (int i = 0; i < icons3.size() && allFree; i++) {
            List<float[]> o = obstacles(player(6, 4.5f), ball(9, 4.5f));
            for (int j = 0; j < icons3.size(); j++) {
                if (j != i) o.add(icon(icons3.get(j)[0], icons3.get(j)[1]));
            }
            allFree = IconPlacement.isFree(icons3.get(i)[0], icons3.get(i)[1], o);
        }
        check("tres iconos bajo un jugador: recolocados sin solaparse", allFree);

        // Balón soltado encima de un icono: igual.
        List<float[]> iconsB = new ArrayList<>(Arrays.asList(new float[]{9, 4.5f}));
        List<Integer> keptB = IconPlacement.resolveOverlapping(
                9, 4.5f, IconPlacement.BALL_R, iconsB,
                obstacles(player(2, 2), ball(9, 4.5f)));
        check("balón sobre icono: recolocado al lado", keptB.size() == 1
                && dist(iconsB.get(0)[0], iconsB.get(0)[1], 9, 4.5f)
                        >= IconPlacement.BALL_R + IconPlacement.ICON_R + IconPlacement.GAP - 0.01f);

        // 4. Sin hueco libre alrededor, el icono se elimina.
        List<float[]> icons4 = new ArrayList<>(Arrays.asList(new float[]{9, 4.5f}));
        List<Integer> kept4 = IconPlacement.resolveOverlapping(
                9, 4.5f, IconPlacement.PLAYER_R, icons4, crowded(9, 4.5f));
        check("sin hueco libre: icono eliminado", kept4.isEmpty());
        check("sin hueco libre: findSpotBeside devuelve null",
                IconPlacement.findSpotBeside(9, 4.5f, IconPlacement.PLAYER_R,
                        9.2f, 4.5f, crowded(9, 4.5f)) == null);
        check("sin hueco libre: findSpot devuelve null",
                IconPlacement.findSpot(9, 4.5f, crowded(9, 4.5f)) == null);

        // 5. Icono lejos de jugadores: se coloca donde se toca si cabe.
        float[] spot5 = IconPlacement.findSpot(3, 7, obstacles(player(8, 2), ball(9, 4.5f)));
        check("icono lejos se coloca donde se toca",
                spot5 != null && spot5[0] == 3 && spot5[1] == 7);

        // Lejos de jugadores pero encima del balón: se desplaza al hueco cercano.
        float[] spot5b = IconPlacement.findSpot(9, 4.5f, obstacles(ball(9, 4.5f)));
        check("icono sobre el balón se desplaza sin solapar", spot5b != null
                && dist(spot5b[0], spot5b[1], 9, 4.5f)
                        >= IconPlacement.BALL_R + IconPlacement.ICON_R + IconPlacement.GAP - 0.01f);

        // Jugador en el banquillo (borde derecho): el hueco queda dentro del área.
        List<float[]> obsBench = obstacles(player(21.0f, 4.5f));
        float[] spotBench = IconPlacement.findSpotBeside(21.0f, 4.5f,
                IconPlacement.PLAYER_R, 21.2f, 4.5f, obsBench);
        check("jugador en banquillo: hueco dentro del área", spotBench != null
                && spotBench[0] <= IconPlacement.MAX_X
                && IconPlacement.isFree(spotBench[0], spotBench[1], obsBench));

        // Jugada antigua con iconos superpuestos: sanitize los recoloca.
        List<float[]> old = new ArrayList<>(Arrays.asList(
                new float[]{5, 4.5f},   // bajo el jugador
                new float[]{5, 4.5f},   // bajo el jugador y sobre el anterior
                new float[]{12, 2}));   // correcto, no se mueve
        List<Integer> keptOld = IconPlacement.sanitize(old,
                obstacles(player(5, 4.5f), ball(9, 4.5f)));
        boolean oldFree = keptOld.size() == 3;
        for (int i = 0; i < old.size() && oldFree; i++) {
            List<float[]> o = obstacles(player(5, 4.5f), ball(9, 4.5f));
            for (int j = 0; j < old.size(); j++) {
                if (j != i) o.add(icon(old.get(j)[0], old.get(j)[1]));
            }
            oldFree = IconPlacement.isFree(old.get(i)[0], old.get(i)[1], o);
        }
        check("jugada antigua superpuesta: sanitize recoloca sin solapar", oldFree);
        check("sanitize no mueve el icono correcto",
                old.get(2)[0] == 12 && old.get(2)[1] == 2);

        System.out.println(failures == 0 ? "TODOS LOS TESTS OK" : failures + " FALLOS");
        System.exit(failures == 0 ? 0 : 1);
    }
}
