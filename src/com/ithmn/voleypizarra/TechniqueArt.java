package com.ithmn.voleypizarra;

/**
 * Geometría de las ilustraciones de técnica: figuras de palitos definidas
 * por articulaciones en un lienzo lógico de 100x100 (suelo en y=88).
 * Sin dependencias de Android para poder probarla y previsualizarla en JVM.
 * El dibujo en pantalla lo hace TechniqueView a partir de estos datos.
 */
public final class TechniqueArt {
    private TechniqueArt() {}

    public static final float GROUND_Y = 88f;

    /** Una pose: articulaciones, balón, red/línea opcionales y flechas. */
    public static class Pose {
        public float headX, headY;
        public float neckX, neckY;
        public float shLX, shLY, shRX, shRY;   // hombros
        public float elLX, elLY, elRX, elRY;   // codos
        public float wrLX, wrLY, wrRX, wrRY;   // muñecas/manos
        public float hipLX, hipLY, hipRX, hipRY;
        public float knLX, knLY, knRX, knRY;   // rodillas
        public float anLX, anLY, anRX, anRY;   // tobillos
        public float ballX = -1, ballY = -1, ballR = 5.5f;
        public float netX = -1;                // x de la red (perfil), -1 sin red
        public float lineX = -1;               // x de línea del suelo (fondo/ataque)
        public boolean spreadHands;            // dedos abiertos (bloqueo/colocación)
        /** Flechas: {x1,y1,x2,y2,curvatura} curvatura 0 = recta. */
        public float[][] arrows = new float[0][];

        Pose ball(float x, float y) { ballX = x; ballY = y; return this; }
        Pose net(float x) { netX = x; return this; }
        Pose line(float x) { lineX = x; return this; }
        Pose spread() { spreadHands = true; return this; }
        Pose arrow(float x1, float y1, float x2, float y2) {
            return arrow(x1, y1, x2, y2, 0);
        }
        Pose arrow(float x1, float y1, float x2, float y2, float bend) {
            float[][] a = new float[arrows.length + 1][];
            System.arraycopy(arrows, 0, a, 0, arrows.length);
            a[arrows.length] = new float[]{x1, y1, x2, y2, bend};
            arrows = a;
            return this;
        }
        Pose armL(float ex, float ey, float wx, float wy) {
            elLX = ex; elLY = ey; wrLX = wx; wrLY = wy; return this;
        }
        Pose armR(float ex, float ey, float wx, float wy) {
            elRX = ex; elRY = ey; wrRX = wx; wrRY = wy; return this;
        }
        Pose legL(float kx, float ky, float ax, float ay) {
            knLX = kx; knLY = ky; anLX = ax; anLY = ay; return this;
        }
        Pose legR(float kx, float ky, float ax, float ay) {
            knRX = kx; knRY = ky; anRX = ax; anRY = ay; return this;
        }
        Pose lean(float dxHead, float dxNeck) {
            headX += dxHead; neckX += dxNeck;
            shLX += dxNeck; shRX += dxNeck;
            return this;
        }
    }

    /** Jugador de perfil mirando a la derecha, de pie en cx. jump>0 lo eleva. */
    private static Pose profile(float cx, float jump, float crouch) {
        Pose p = new Pose();
        float hipY = 52 + crouch - jump;
        p.headX = cx + 1; p.headY = 17 + crouch * 0.7f - jump;
        p.neckX = cx; p.neckY = 25 + crouch * 0.7f - jump;
        p.shLX = cx - 2; p.shLY = p.neckY + 2;
        p.shRX = cx + 2; p.shRY = p.neckY + 2;
        p.hipLX = cx - 2; p.hipLY = hipY;
        p.hipRX = cx + 2; p.hipRY = hipY;
        p.armL(cx - 6, hipY - 8, cx - 4, hipY + 4);
        p.armR(cx + 6, hipY - 8, cx + 5, hipY + 4);
        float kneeY = (hipY + GROUND_Y - jump) / 2 + crouch;
        p.legL(cx - 4 + crouch, kneeY, cx - 7, GROUND_Y - jump);
        p.legR(cx + 5 + crouch, kneeY, cx + 7, GROUND_Y - jump);
        return p;
    }

    /** Jugador de frente centrado en cx. jump>0 lo eleva, crouch lo agacha. */
    private static Pose front(float cx, float jump, float crouch) {
        Pose p = new Pose();
        float hipY = 52 + crouch - jump;
        p.headX = cx; p.headY = 16 + crouch * 0.7f - jump;
        p.neckX = cx; p.neckY = 24 + crouch * 0.7f - jump;
        p.shLX = cx - 9; p.shLY = p.neckY + 3;
        p.shRX = cx + 9; p.shRY = p.neckY + 3;
        p.hipLX = cx - 5; p.hipLY = hipY;
        p.hipRX = cx + 5; p.hipRY = hipY;
        p.armL(cx - 13, hipY - 10, cx - 12, hipY + 4);
        p.armR(cx + 13, hipY - 10, cx + 12, hipY + 4);
        float kneeY = (hipY + GROUND_Y - jump) / 2 + crouch;
        p.legL(cx - 14 + crouch * 0.4f, kneeY, cx - 12, GROUND_Y - jump);
        p.legR(cx + 14 + crouch * 0.4f, kneeY, cx + 12, GROUND_Y - jump);
        return p;
    }

    public static Pose get(String id) {
        switch (id) {
            // ---------- Saque de pie ----------
            case "serve1": // postura tras la línea, pie contrario adelantado
                return profile(42, 0, 2).line(30)
                        .legL(52, 71, 56, GROUND_Y).legR(38, 71, 34, GROUND_Y)
                        .armL(52, 44, 60, 46).armR(44, 44, 42, 56)
                        .ball(65, 44);
            case "serve2": // balón delante en la mano no dominante
                return profile(42, 0, 1).line(30)
                        .legL(52, 71, 56, GROUND_Y).legR(38, 71, 34, GROUND_Y)
                        .armL(54, 38, 64, 38).armR(40, 46, 38, 58)
                        .ball(69, 36).arrow(69, 28, 69, 18);
            case "serve3": // lanzamiento corto, brazo empieza atrás
                return profile(42, 0, 2).line(30)
                        .legL(52, 71, 56, GROUND_Y).legR(38, 71, 34, GROUND_Y)
                        .armL(52, 30, 58, 20).armR(32, 34, 30, 22)
                        .ball(60, 12).arrow(60, 20, 60, 6);
            case "serve4": // arco tensado, codo alto
                return profile(42, 0, 4).line(30).lean(-3, -2)
                        .legL(52, 73, 56, GROUND_Y).legR(38, 73, 34, GROUND_Y)
                        .armL(52, 40, 58, 34).armR(28, 30, 26, 14)
                        .ball(60, 11);
            case "serve5": // contacto alto, mano firme
                return profile(44, 0, -2).line(30).lean(2, 1)
                        .legL(50, 68, 54, GROUND_Y - 2).legR(40, 68, 38, GROUND_Y)
                        .armL(40, 42, 36, 54).armR(56, 18, 63, 9)
                        .ball(68, 7).arrow(74, 9, 94, 26, -6);
            case "serve6": // paso adelante y a defender
                return profile(46, 0, 5).lean(5, 4)
                        .legL(58, 72, 64, GROUND_Y).legR(44, 70, 36, GROUND_Y - 4)
                        .armL(52, 48, 58, 58).armR(50, 50, 44, 62)
                        .ball(90, 20).arrow(66, 82, 80, 82);
            // ---------- Saque en salto ----------
            case "jump1": // lejos de la línea, balón en mano
                return profile(30, 0, 2).line(74)
                        .armL(40, 44, 47, 46).armR(32, 44, 30, 56)
                        .ball(52, 44).arrow(40, 82, 66, 82);
            case "jump2": // lanzamiento alto y adelantado
                return profile(32, 0, 1).line(74)
                        .armL(44, 28, 52, 16).armR(28, 46, 26, 58)
                        .ball(60, 8).arrow(52, 16, 59, 9, 4);
            case "jump3": // carrera de remate, brazos atrás
                return profile(40, 0, 4).line(74).lean(6, 5)
                        .legL(52, 70, 60, GROUND_Y - 2).legR(36, 68, 26, GROUND_Y - 8)
                        .armL(36, 48, 26, 56).armR(40, 50, 30, 60)
                        .ball(66, 9);
            case "jump4": // batida con dos pies antes de la línea
                return profile(56, 2, 8).line(74).lean(2, 1)
                        .legL(60, 74, 52, GROUND_Y - 2).legR(64, 74, 60, GROUND_Y - 2)
                        .armL(48, 34, 44, 20).armR(68, 34, 72, 20)
                        .ball(68, 10);
            case "jump5": // golpe en el aire, muñeca cierra
                return profile(58, 16, -2).line(74).lean(3, 2)
                        .legL(52, 58, 44, 70).legR(60, 60, 52, 74)
                        .armL(50, 24, 44, 36).armR(70, 12, 77, 5)
                        .ball(82, 5).arrow(86, 10, 96, 34, -4);
            case "jump6": // caída dentro y a defender
                return profile(70, 0, 9).line(58).lean(3, 2)
                        .legL(66, 76, 62, GROUND_Y).legR(76, 76, 80, GROUND_Y)
                        .armL(62, 52, 58, 64).armR(78, 52, 82, 64)
                        .ball(94, 30).arrow(84, 82, 94, 82);
            // ---------- Recepción ----------
            case "rec1": // espera baja, brazos sueltos sin juntar
                return front(50, 0, 8)
                        .armL(36, 52, 38, 66).armR(64, 52, 62, 66)
                        .ball(14, 14).arrow(20, 20, 34, 34);
            case "rec2": // salto de activación al golpeo
                return front(50, 5, 6)
                        .armL(35, 48, 37, 62).armR(65, 48, 63, 62)
                        .ball(16, 12).arrow(22, 18, 38, 36);
            case "rec3": // desplazamiento con pasos cortos
                return front(46, 0, 8)
                        .legL(34, 74, 28, GROUND_Y).legR(54, 72, 62, GROUND_Y - 4)
                        .armL(32, 52, 34, 66).armR(60, 52, 58, 66)
                        .ball(20, 18).arrow(26, 24, 40, 42)
                        .arrow(30, 82, 44, 82);
            case "rec4": // plataforma formada, manos juntas
                return front(50, 0, 9)
                        .armL(38, 54, 49, 68).armR(62, 54, 51, 68)
                        .ball(50, 52).arrow(50, 58, 50, 64);
            case "rec5": // contacto y plataforma orientada al colocador
                return profile(38, 0, 6).lean(3, 2)
                        .legL(42, 74, 36, GROUND_Y).legR(48, 72, 52, GROUND_Y)
                        .armL(50, 50, 60, 56).armR(52, 54, 61, 58)
                        .ball(63, 50).arrow(68, 44, 88, 24, -5);
            case "rec6": // recuperar posición
                return front(50, 0, 4)
                        .armL(36, 48, 38, 62).armR(64, 48, 62, 62)
                        .ball(84, 16).arrow(50, 80, 50, 70);
            // ---------- Colocación ----------
            case "set1": // llegar pronto debajo del balón
                return profile(40, 0, 4).lean(4, 3)
                        .legL(50, 72, 58, GROUND_Y).legR(38, 70, 30, GROUND_Y - 4)
                        .armL(44, 48, 50, 58).armR(46, 50, 40, 60)
                        .ball(58, 12).arrow(58, 20, 54, 30);
            case "set2": // orientarse, manos subiendo
                return front(50, 0, 4)
                        .legL(42, 72, 40, GROUND_Y).legR(58, 70, 60, GROUND_Y - 2)
                        .armL(34, 40, 43, 28).armR(66, 40, 57, 28)
                        .ball(50, 10).arrow(50, 16, 50, 22);
            case "set3": // cestita sobre la frente, ventana
                return front(50, 0, 5).spread()
                        .armL(32, 32, 43, 18).armR(68, 32, 57, 18)
                        .ball(50, 8);
            case "set4": // contacto con las yemas, balón sobre la frente
                return profile(44, 0, 6).spread()
                        .armL(48, 30, 54, 18).armR(52, 32, 57, 19)
                        .ball(57, 11);
            case "set5": // extensión piernas-tronco-brazos
                return profile(44, 3, -2).lean(2, 1)
                        .legL(42, 66, 40, GROUND_Y - 3).legR(48, 66, 50, GROUND_Y - 3)
                        .armL(52, 20, 58, 8).armR(55, 21, 60, 9)
                        .ball(63, 6).arrow(66, 8, 78, 4, -3);
            case "set6": // terminar hacia el objetivo
                return profile(42, 0, 0).lean(2, 1)
                        .armL(54, 22, 64, 14).armR(56, 24, 65, 16)
                        .ball(84, 12).arrow(68, 16, 80, 13, -4);
            // ---------- Remate ----------
            case "hit1": // espera y lectura
                return profile(34, 0, 7).net(84)
                        .armL(28, 50, 30, 62).armR(40, 50, 42, 62)
                        .ball(62, 12).arrow(60, 20, 56, 30);
            case "hit2": // arranque, primer paso
                return profile(38, 0, 5).net(84).lean(4, 3)
                        .legL(48, 72, 56, GROUND_Y).legR(36, 70, 30, GROUND_Y - 2)
                        .armL(36, 50, 30, 60).armR(40, 52, 34, 62)
                        .ball(64, 11);
            case "hit3": // penúltimo paso largo, brazos atrás
                return profile(48, 0, 6).net(84).lean(6, 5)
                        .legL(60, 72, 70, GROUND_Y).legR(44, 68, 34, GROUND_Y - 8)
                        .armL(44, 50, 34, 58).armR(48, 52, 38, 62)
                        .ball(68, 10);
            case "hit4": // batida dos pies, brazos arriba
                return profile(62, 3, 8).net(84).lean(1, 0)
                        .legL(60, 74, 54, GROUND_Y - 3).legR(66, 74, 62, GROUND_Y - 3)
                        .armL(52, 32, 48, 18).armR(72, 32, 76, 18)
                        .ball(70, 9);
            case "hit5": // armado en el aire, codo alto
                return profile(64, 16, -2).net(86).lean(-2, -1)
                        .legL(58, 58, 50, 70).legR(66, 60, 58, 74)
                        .armL(72, 14, 79, 9).armR(52, 10, 61, 6)
                        .ball(80, 7);
            case "hit6": // golpe en lo más alto sobre la red
                return profile(66, 16, -2).net(84).lean(3, 2)
                        .legL(60, 58, 52, 70).legR(68, 60, 60, 74)
                        .armL(60, 22, 54, 34).armR(78, 10, 85, 4)
                        .ball(90, 6).arrow(92, 12, 97, 36, -3);
            // ---------- Bloqueo ----------
            case "block1": // espera junto a la red, manos altas
                return profile(58, 0, 6).net(80)
                        .armL(64, 36, 68, 26).armR(68, 38, 72, 28)
                        .ball(92, 16);
            case "block2": // desplazamiento lateral hacia la red
                return profile(56, 0, 7).net(80)
                        .legL(48, 74, 42, GROUND_Y).legR(64, 74, 72, GROUND_Y)
                        .armL(62, 38, 66, 28).armR(66, 40, 70, 30)
                        .ball(92, 15).arrow(48, 82, 62, 82);
            case "block3": // carga y timing, mirando al atacante
                return profile(64, 0, 11).net(80).lean(2, 1)
                        .legL(60, 76, 56, GROUND_Y).legR(70, 76, 74, GROUND_Y)
                        .armL(68, 48, 66, 60).armR(74, 48, 74, 60)
                        .ball(90, 13);
            case "block4": // salto vertical, brazos subiendo
                return profile(66, 10, -2).net(80)
                        .legL(62, 62, 60, 74).legR(70, 62, 72, 74)
                        .armL(71, 14, 75, 4).armR(75, 15, 78, 5)
                        .ball(89, 10);
            case "block5": // manos por encima de la red, dedos abiertos
                return profile(66, 16, -2).net(80).spread().lean(3, 2)
                        .legL(62, 58, 58, 70).legR(70, 58, 68, 72)
                        .armL(78, 12, 86, 6).armR(80, 15, 87, 10)
                        .ball(90, 12);
            case "block6": // caída retirando las manos
                return profile(64, 0, 10).net(80)
                        .legL(60, 76, 56, GROUND_Y).legR(70, 76, 74, GROUND_Y)
                        .armL(68, 40, 72, 30).armR(72, 42, 75, 33)
                        .ball(92, 34).arrow(90, 40, 94, 58);
            default:
                return null;
        }
    }
}
