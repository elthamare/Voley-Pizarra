package com.ithmn.voleypizarra;

/**
 * Contenido del apartado «Técnica»: 6 fichas con pasos numerados.
 * Cada paso referencia una ilustración anime original en res/drawable-nodpi.
 * Sin dependencias de Android (color como entero ARGB) para poder probarlo en JVM.
 */
public final class TechniqueData {
    private TechniqueData() {}

    public static class Step {
        public final String title;
        public final String text;
        public final String image;
        Step(String title, String text, String image) {
            this.title = title; this.text = text; this.image = image;
        }
    }

    public static class Action {
        public final String title;
        public final String subtitle;
        public final int color;
        public final String heroImage;
        public final String tipTitle;
        public final String tip;
        public final Step[] steps;
        Action(String title, String subtitle, int color, String heroImage,
               String tipTitle, String tip, Step[] steps) {
            this.title = title; this.subtitle = subtitle; this.color = color;
            this.heroImage = heroImage; this.tipTitle = tipTitle;
            this.tip = tip; this.steps = steps;
        }
    }

    private static Step s(String title, String text, String image) {
        return new Step(title, text, image);
    }

    public static final Action[] ACTIONS = {
        new Action("Saque", "De mano alta, flotante de pie", 0xFFEF6C00, "tecnica_saque_5",
            "Error típico",
            "Lanzar el balón muy alto o hacia atrás: el lanzamiento manda. "
            + "Corto, delante del hombro y siempre igual, y el resto sale solo.",
            new Step[]{
                s("Colócate tras la línea",
                  "Detrás de la línea de fondo, con el pie contrario al brazo de golpeo "
                  + "adelantado y el peso repartido entre los dos pies.", "tecnica_saque_1"),
                s("Balón delante",
                  "Sujeta el balón con la mano no dominante, extendida delante del cuerpo, "
                  + "a la altura del hombro.", "tecnica_saque_2"),
                s("Lanzamiento corto",
                  "Lánzalo suave y sin efecto, justo delante del hombro de golpeo. "
                  + "Si tienes que moverte para cogerlo, el lanzamiento no vale.", "tecnica_saque_3"),
                s("Arma el brazo",
                  "Lleva el brazo de golpeo atrás con el codo alto, como tensando un arco, "
                  + "y gira un poco el tronco.", "tecnica_saque_4"),
                s("Golpe seco y firme",
                  "Golpea con la mano abierta y firme en el centro posterior del balón, "
                  + "con el brazo extendido en el contacto más alto. Para que flote, "
                  + "frena el brazo justo tras el golpe, sin acompañar con la muñeca. "
                  + "Con efecto, en cambio, la muñeca cierra sobre el balón.", "tecnica_saque_5"),
                s("Entra a defender",
                  "Da un paso adelante dentro del campo y colócate en tu posición de defensa.", "tecnica_saque_6"),
            }),
        new Action("Saque en salto", "Con carrera, como un remate", 0xFFD84315, "tecnica_saque_salto_6",
            "Variante flotante en salto",
            "Carrera corta, salto pequeño y golpe seco sin efecto, frenando el brazo "
            + "tras el contacto: el balón flota y se mueve en el aire.",
            new Step[]{
                s("Sitúate lejos",
                  "Empieza unos 3-4 metros detrás de la línea de fondo para tener sitio "
                  + "para la carrera.", "tecnica_saque_salto_1"),
                s("Lanzamiento alto y adelantado",
                  "Lanza el balón alto y hacia delante, con un ligero efecto, para que "
                  + "caiga cerca de la línea de fondo.", "tecnica_saque_salto_2"),
                s("Carrera de remate",
                  "Corre como para rematar (diestro: izquierda-derecha-izquierda), "
                  + "con los últimos pasos rápidos y los brazos yendo atrás.", "tecnica_saque_salto_3"),
                s("Batida antes de la línea",
                  "Salta con los dos pies antes de la línea, sin pisarla. En el aire sí "
                  + "puedes pasarla y caer dentro del campo.", "tecnica_saque_salto_4"),
                s("Golpe en lo más alto",
                  "Golpea delante del hombro en el punto más alto y cierra la muñeca "
                  + "sobre el balón para que baje con efecto hacia el campo rival.", "tecnica_saque_salto_5"),
                s("Caída y a defender",
                  "Cae con los dos pies, amortigua con las rodillas y ve rápido a tu "
                  + "posición de defensa.", "tecnica_saque_salto_6"),
            }),
        new Action("Recepción", "Plataforma de antebrazos", 0xFF00838F, "tecnica_recepcion_5",
            "Clave",
            "Los brazos no golpean: forman una plataforma quieta y el impulso viene "
            + "de las piernas. Si balanceas los brazos, el balón se descontrola.",
            new Step[]{
                s("Posición de espera baja",
                  "Pies más abiertos que los hombros, rodillas flexionadas, peso en las "
                  + "puntas y brazos sueltos delante, todavía sin juntar.", "tecnica_recepcion_1"),
                s("Lee al sacador",
                  "Mira el lanzamiento y el brazo del sacador. Al golpeo, da un pequeño "
                  + "salto de activación para arrancar rápido.", "tecnica_recepcion_2"),
                s("Muévete y llega quieto",
                  "Desplázate con pasos cortos para ponerte delante del balón y llega "
                  + "parado al contacto: recibir en movimiento resta control.", "tecnica_recepcion_3"),
                s("Forma la plataforma",
                  "Junta las manos con los pulgares paralelos, estira los codos y crea "
                  + "una superficie plana con los antebrazos.", "tecnica_recepcion_4"),
                s("Contacto y orientación",
                  "El balón toca la parte interna del antebrazo, justo sobre las muñecas, "
                  + "con los brazos quietos. Orienta la plataforma hacia la zona del "
                  + "colocador (entre 2 y 3, a 1 metro de la red) e impulsa con las piernas.", "tecnica_recepcion_5"),
                s("Recupera la posición",
                  "Tras el contacto, vuelve a la posición de espera listo para la "
                  + "siguiente jugada.", "tecnica_recepcion_6"),
            }),
        new Action("Colocación", "Toque de dedos", 0xFF6A1B9A, "tecnica_colocacion_5",
            "Clave",
            "Una buena colocación es repetible: a 0,5-1 metro de la red y siempre "
            + "en el mismo sitio, para que el atacante pueda confiar en ella.",
            new Step[]{
                s("Llega pronto",
                  "Corre a la zona de colocación y párate debajo del balón. Primero se "
                  + "colocan los pies; las manos vienen después.", "tecnica_colocacion_1"),
                s("Oriéntate al objetivo",
                  "Gira el cuerpo hacia donde vas a colocar, con el pie derecho "
                  + "ligeramente adelantado.", "tecnica_colocacion_2"),
                s("La cestita",
                  "Sube las manos antes de que llegue el balón, sobre la frente, con "
                  + "pulgares e índices formando un triángulo o ventana.", "tecnica_colocacion_3"),
                s("Contacto con las yemas",
                  "Toca el balón con las yemas de los diez dedos, nunca con las palmas, "
                  + "justo sobre la frente.", "tecnica_colocacion_4"),
                s("Extensión en ola",
                  "Empuja extendiendo piernas, tronco, brazos y dedos en una sola ola: "
                  + "la fuerza sale de las piernas, no solo de los brazos.", "tecnica_colocacion_5"),
                s("Termina hacia el objetivo",
                  "Acaba con los brazos extendidos apuntando a donde quieres que vaya "
                  + "el balón.", "tecnica_colocacion_6"),
            }),
        new Action("Remate", "Carrera, salto y golpeo", 0xFFC62828, "tecnica_remate_6",
            "Error típico",
            "Entrar demasiado pegado a la red: la carrera debe dejarte saltar casi "
            + "vertical y golpear delante, no encima de la red.",
            new Step[]{
                s("Espera y lee la colocación",
                  "Observa la recepción y la colocación. Arranca cuando el balón se "
                  + "acerca a lo alto; si la colocación es rápida, arranca antes.", "tecnica_remate_1"),
                s("Primer paso de dirección",
                  "Carrera de 3 pasos (diestro: izquierda-derecha-izquierda). El primero "
                  + "es corto y marca la dirección.", "tecnica_remate_2"),
                s("Penúltimo paso largo",
                  "El segundo paso es largo y rápido, con los brazos yendo atrás para "
                  + "cargar el salto. El tercero cierra la batida.", "tecnica_remate_3"),
                s("Batida y salto vertical",
                  "Salta con los dos pies lanzando los brazos arriba. El salto es casi "
                  + "vertical, sin irte contra la red.", "tecnica_remate_4"),
                s("Armado en el aire",
                  "Brazo de golpeo atrás con el codo alto y la mano junto a la oreja; "
                  + "el otro brazo apunta al balón y el tronco gira un poco.", "tecnica_remate_5"),
                s("Golpe y caída segura",
                  "Golpea en el punto más alto, delante del hombro, con la palma abierta "
                  + "y firme cerrando la muñeca sobre el balón. Cae con los dos pies y "
                  + "las rodillas flexionadas, sin tocar la red ni pasar la línea central.", "tecnica_remate_6"),
            }),
        new Action("Bloqueo", "Manos sobre la red", 0xFF1565C0, "tecnica_bloqueo_5",
            "Error típico",
            "Saltar de lado persiguiendo el balón: desplázate por el suelo, frena de "
            + "frente a la red y salta vertical.",
            new Step[]{
                s("Posición inicial",
                  "Cerca de la red y de frente a ella, pies a la anchura de los hombros, "
                  + "rodillas semiflexionadas y manos a la altura de los hombros o más. "
                  + "Mira al colocador rival.", "tecnica_bloqueo_1"),
                s("Desplazamiento lateral",
                  "Para distancias cortas, pasos laterales sin cruzar los pies; para "
                  + "largas, paso cruzado. Llega y frena de frente a la red.", "tecnica_bloqueo_2"),
                s("Carga y timing",
                  "Flexiona para cargar el salto y calcula el momento: en balón alto, "
                  + "salta un instante después del atacante; en balón rápido, casi a la vez.", "tecnica_bloqueo_3"),
                s("Salto vertical",
                  "Salta con los dos pies hacia arriba, sin desplazarte de lado en el aire.", "tecnica_bloqueo_4"),
                s("Manos sobre la red",
                  "Pasa las manos por encima de la red hacia el campo rival, dedos "
                  + "abiertos, pulgares casi juntos, muñecas firmes y palmas ligeramente "
                  + "hacia abajo.", "tecnica_bloqueo_5"),
                s("Caída sin tocar la red",
                  "Cae con los dos pies retirando las manos hacia atrás, sin tocar la red.", "tecnica_bloqueo_6"),
            }),
    };
}
