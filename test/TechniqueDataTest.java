import com.ithmn.voleypizarra.TechniqueData;

import java.io.File;
import java.util.HashSet;
import java.util.Set;

public class TechniqueDataTest {
    static int failures = 0;

    static void check(String label, boolean cond) {
        System.out.println((cond ? "OK   " : "FAIL ") + label);
        if (!cond) failures++;
    }

    /** El recurso existe en res/drawable-nodpi (ejecutar desde la raíz del proyecto). */
    static boolean imageExists(String name) {
        if (name == null || !name.matches("tecnica_[a-z_]+_[1-6]")) return false;
        File f = new File("res/drawable-nodpi/" + name + ".jpg");
        return f.isFile() && f.length() > 1000;
    }

    public static void main(String[] args) {
        check("hay 10 fichas", TechniqueData.ACTIONS.length == 10);
        String[] expected = {"Saque", "Saque flotante en salto", "Saque en salto",
                "Recepción", "Recepción alta", "Colocación", "Remate", "Dejada",
                "Bloqueo", "Plancha"};
        for (int i = 0; i < expected.length; i++) {
            check("ficha " + (i + 1) + " es " + expected[i],
                    TechniqueData.ACTIONS[i].title.equals(expected[i]));
        }
        int totalSteps = 0;
        Set<String> images = new HashSet<>();
        for (TechniqueData.Action a : TechniqueData.ACTIONS) {
            check(a.title + ": 5-6 pasos",
                    a.steps.length >= 5 && a.steps.length <= 6);
            check(a.title + ": ilustración de cabecera existe (" + a.heroImage + ")",
                    imageExists(a.heroImage));
            check(a.title + ": clave/error típico presente",
                    a.tip != null && a.tip.length() > 20);
            for (TechniqueData.Step step : a.steps) {
                totalSteps++;
                images.add(step.image);
                check(a.title + " / " + step.title + ": texto e ilustración (" + step.image + ")",
                        step.text != null && step.text.length() > 20
                                && imageExists(step.image));
            }
        }
        check("60 pasos ilustrados en total", totalSteps == 60);
        check("60 ilustraciones distintas", images.size() == 60);
        System.out.println(failures == 0 ? "TODO OK" : failures + " FALLOS");
        if (failures > 0) System.exit(1);
    }
}
