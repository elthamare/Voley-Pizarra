import com.ithmn.voleypizarra.TechniqueArt;
import com.ithmn.voleypizarra.TechniqueData;

public class TechniqueDataTest {
    static int failures = 0;

    static void check(String label, boolean cond) {
        System.out.println((cond ? "OK   " : "FAIL ") + label);
        if (!cond) failures++;
    }

    static boolean inBounds(float v) { return v >= -8 && v <= 108; }

    static boolean poseSane(TechniqueArt.Pose p) {
        if (p == null) return false;
        float[] coords = {
            p.headX, p.headY, p.neckX, p.neckY,
            p.shLX, p.shLY, p.shRX, p.shRY, p.elLX, p.elLY, p.elRX, p.elRY,
            p.wrLX, p.wrLY, p.wrRX, p.wrRY, p.hipLX, p.hipLY, p.hipRX, p.hipRY,
            p.knLX, p.knLY, p.knRX, p.knRY, p.anLX, p.anLY, p.anRX, p.anRY};
        for (float v : coords) if (!inBounds(v)) return false;
        if (p.ballX >= 0 && (!inBounds(p.ballX) || !inBounds(p.ballY))) return false;
        for (float[] a : p.arrows) {
            if (a.length != 5) return false;
            for (int i = 0; i < 4; i++) if (!inBounds(a[i])) return false;
        }
        return true;
    }

    public static void main(String[] args) {
        check("hay 6 fichas", TechniqueData.ACTIONS.length == 6);
        String[] expected = {"Saque", "Saque en salto", "Recepción",
                "Colocación", "Remate", "Bloqueo"};
        for (int i = 0; i < expected.length; i++) {
            check("ficha " + (i + 1) + " es " + expected[i],
                    TechniqueData.ACTIONS[i].title.equals(expected[i]));
        }
        int totalSteps = 0;
        for (TechniqueData.Action a : TechniqueData.ACTIONS) {
            check(a.title + ": 5-6 pasos",
                    a.steps.length >= 5 && a.steps.length <= 6);
            check(a.title + ": ilustración de cabecera válida",
                    poseSane(TechniqueArt.get(a.heroPoseId)));
            check(a.title + ": clave/error típico presente",
                    a.tip != null && a.tip.length() > 20);
            for (TechniqueData.Step step : a.steps) {
                totalSteps++;
                check(a.title + " / " + step.title + ": texto e ilustración",
                        step.text != null && step.text.length() > 20
                                && poseSane(TechniqueArt.get(step.poseId)));
            }
        }
        check("36 pasos ilustrados en total", totalSteps == 36);
        System.out.println(failures == 0 ? "TODO OK" : failures + " FALLOS");
        if (failures > 0) System.exit(1);
    }
}
