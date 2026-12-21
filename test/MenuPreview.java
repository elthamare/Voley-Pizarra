import com.ithmn.voleypizarra.BoardGesture;
import com.ithmn.voleypizarra.BoardLayout;
import com.ithmn.voleypizarra.IconArt;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.io.File;

import javax.imageio.ImageIO;

/**
 * Previsualización del menú de acciones (1.7): dos pantallas tipo
 * Pixel 9a (1080x2400) lado a lado. Izquierda: menú abierto encima
 * de un jugador de abajo. Derecha: jugador en la esquina de arriba
 * del banquillo, con el menú volteado debajo y desplazado para no
 * salirse. Abajo, la barra sin botones de acción.
 *
 * No es el código Canvas/Android de la app: replica la escena con
 * AWT usando la misma transformación BoardLayout, la geometría de
 * iconos IconArt y la posición del menú de BoardGesture (la misma
 * lógica pura que usa la actividad). Uso: java MenuPreview [salida.png]
 */
public class MenuPreview {
    static final int PW = 1080, H = 2400, BOARD_H = 1980;
    static final String[] NAMES = {"Saque", "Recepción", "Colocación", "Golpeo", "Bloqueo"};
    static float scale, offX, offY;

    static float px(float u) { return offX + (u - BoardLayout.WORLD_U0) * scale; }
    static float py(float v) { return offY + (v - BoardLayout.WORLD_V0) * scale; }
    static float sx(float x, float y) { return px(BoardLayout.toVisual(x, y)[0]); }
    static float sy(float x, float y) { return py(BoardLayout.toVisual(x, y)[1]); }

    static void circle(Graphics2D g, float cx, float cy, float r,
                       Color fill, Color stroke, float strokeW) {
        Ellipse2D e = new Ellipse2D.Float(cx - r, cy - r, 2 * r, 2 * r);
        if (fill != null) { g.setColor(fill); g.fill(e); }
        if (stroke != null) {
            g.setColor(stroke);
            g.setStroke(new BasicStroke(Math.max(1f, strokeW)));
            g.draw(e);
        }
    }

    static void centered(Graphics2D g, String s, float cx, float cy) {
        FontMetrics fm = g.getFontMetrics();
        g.drawString(s, cx - fm.stringWidth(s) / 2f,
                cy + (fm.getAscent() - fm.getDescent()) / 2f);
    }

    static void rect(Graphics2D g, float u0, float v0, float u1, float v1, Color c) {
        g.setColor(c);
        g.fill(new Rectangle2D.Float(px(u0), py(v0), (u1 - u0) * scale, (v1 - v0) * scale));
    }

    static void line(Graphics2D g, float u0, float v0, float u1, float v1,
                     Color c, float wM) {
        g.setColor(c);
        g.setStroke(new BasicStroke(Math.max(1f, wM * scale),
                BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(new Line2D.Float(px(u0), py(v0), px(u1), py(v1)));
    }

    /** Campo, banquillo y jugadores; devuelve el centro px del jugador ancla. */
    static float[] drawCourt(Graphics2D g, int panelX, int anchorPlayer) {
        scale = Math.min(PW / (BoardLayout.WORLD_U1 - BoardLayout.WORLD_U0),
                BOARD_H / (BoardLayout.WORLD_V1 - BoardLayout.WORLD_V0));
        offX = panelX + (PW - scale * (BoardLayout.WORLD_U1 - BoardLayout.WORLD_U0)) / 2f;
        offY = (BOARD_H - scale * (BoardLayout.WORLD_V1 - BoardLayout.WORLD_V0)) / 2f;

        g.setColor(new Color(0x2E7D32));
        g.fillRect(panelX, 0, PW, BOARD_H);
        rect(g, 0, 0, 9, 18, new Color(0xF0B26B));
        rect(g, 0, 6, 9, 12, new Color(0xE89B4E));

        RoundRectangle2D bench = new RoundRectangle2D.Float(
                px(BoardLayout.BENCH_U0), py(0),
                (BoardLayout.BENCH_U1 - BoardLayout.BENCH_U0) * scale, 18 * scale,
                0.5f * scale, 0.5f * scale);
        g.setColor(new Color(0x455A64));
        g.fill(bench);
        g.setColor(Color.WHITE);
        g.setStroke(new BasicStroke(0.05f * scale, BasicStroke.CAP_ROUND,
                BasicStroke.JOIN_ROUND, 10f,
                new float[]{0.25f * scale, 0.18f * scale}, 0f));
        g.draw(bench);
        g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, Math.round(0.42f * scale)));
        Graphics2D g2 = (Graphics2D) g.create();
        g2.translate(px((BoardLayout.BENCH_U0 + BoardLayout.BENCH_U1) / 2f), py(9));
        g2.rotate(-Math.PI / 2);
        g2.setColor(Color.WHITE);
        centered(g2, "BANQUILLO", 0, 0);
        g2.dispose();

        g.setColor(Color.WHITE);
        g.setStroke(new BasicStroke(0.07f * scale));
        g.draw(new Rectangle2D.Float(px(0), py(0), 9 * scale, 18 * scale));
        line(g, 0, 6, 9, 6, Color.WHITE, 0.06f);
        line(g, 0, 12, 9, 12, Color.WHITE, 0.06f);
        rect(g, -0.35f, 8.93f, 9.35f, 9.07f, new Color(236, 239, 241, 200));
        for (float u = -0.2f; u <= 9.2f; u += 0.45f) {
            line(g, u, 8.93f, u, 9.07f, new Color(0x37474F), 0.035f);
        }
        circle(g, px(-0.45f), py(9), 0.14f * scale, new Color(0x263238), null, 0);
        circle(g, px(9.45f), py(9), 0.14f * scale, new Color(0x263238), null, 0);

        // Posiciones iniciales; el ancla de la derecha va aparcado
        // arriba del banquillo (esquina) para probar el volteo.
        float[][] a = {{1.6f, 7}, {7.8f, 7}, {7.8f, 4.5f},
                {7.8f, 2}, {1.6f, 2}, {1.6f, 4.5f}};
        Color[] team = {new Color(0x1565C0), new Color(0xC62828)};
        float[] anchor = null;
        for (int i = 0; i < 12; i++) {
            float x, y;
            if (i < 6) { x = a[i][0]; y = a[i][1]; }
            else { x = 18 - a[i - 6][0]; y = 9 - a[i - 6][1]; }
            if (i == anchorPlayer && panelX > 0) { x = 20f; y = 0.7f; }
            float cx = sx(x, y), cy = sy(x, y), r = 0.50f * scale;
            circle(g, cx + 0.05f * scale, cy + 0.07f * scale, r,
                    new Color(0, 0, 0, 70), null, 0);
            circle(g, cx, cy, r, team[i / 6], null, 0);
            circle(g, cx, cy, r - 0.03f * scale, null, Color.WHITE, 0.06f * scale);
            g.setColor(Color.WHITE);
            g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, Math.round(0.58f * scale)));
            centered(g, String.valueOf(i % 6 + 1), cx, cy);
            if (i == anchorPlayer) {
                circle(g, cx, cy, r + 0.09f * scale, null,
                        new Color(0xFFD54F), 0.07f * scale);
                anchor = new float[]{cx, cy, r};
            }
        }

        // Un icono ya colocado y el balón, como en una jugada real.
        IconArt.draw(new IconPreview.AwtSink(g, sx(7.8f, 3.3f), sy(7.8f, 3.3f),
                0.46f * scale), 2);
        float bx = sx(8.1f, 4.5f), by = sy(8.1f, 4.5f), br = 0.36f * scale;
        circle(g, bx, by, br, Color.WHITE, new Color(0x37474F), 0.045f * scale);
        return anchor;
    }

    /** Menú flotante con la misma posición que calcula BoardGesture. */
    static void drawMenu(Graphics2D g, int panelX, float[] anchor) {
        float density = PW / 392f; // ~2.75, como un Pixel 9a
        float menuW = 184 * density;
        float rowH = 48 * density;
        float menuH = 5 * rowH + 8 * density;
        float[] pos = BoardGesture.menuPosition(
                anchor[0] - panelX, anchor[1], anchor[2],
                menuW, menuH, PW, BOARD_H, 8 * density, 8 * density);
        float mx = panelX + pos[0], my = pos[1];
        System.out.println("Menú en panel x=" + panelX + ": pos=(" + pos[0] + ","
                + pos[1] + ") encima=" + (pos[2] == 1)
                + " dentro=" + (pos[0] >= 0 && pos[1] >= 0
                && pos[0] + menuW <= PW && pos[1] + menuH <= BOARD_H));

        RoundRectangle2D card = new RoundRectangle2D.Float(
                mx, my, menuW, menuH, 12 * density, 12 * density);
        g.setColor(new Color(0, 0, 0, 60));
        g.fill(new RoundRectangle2D.Float(mx, my + 6, menuW, menuH,
                12 * density, 12 * density));
        g.setColor(Color.WHITE);
        g.fill(card);
        g.setColor(new Color(0x616161));
        g.setStroke(new BasicStroke(2 * density));
        g.draw(card);

        for (int i = 0; i < 5; i++) {
            float cy = my + 4 * density + rowH * i + rowH / 2f;
            IconArt.draw(new IconPreview.AwtSink(g, mx + 30 * density, cy,
                    16 * density), i);
            g.setColor(new Color(0x212121));
            g.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, Math.round(16 * density)));
            FontMetrics fm = g.getFontMetrics();
            g.drawString(NAMES[i], mx + 56 * density,
                    cy + (fm.getAscent() - fm.getDescent()) / 2f);
        }
    }

    static void button(Graphics2D g, float x, float y, float w, float h,
                       String label, boolean selected) {
        RoundRectangle2D rr = new RoundRectangle2D.Float(x, y, w, h, 22, 22);
        g.setColor(selected ? new Color(0x1565C0) : Color.WHITE);
        g.fill(rr);
        g.setColor(new Color(0x616161));
        g.setStroke(new BasicStroke(2.5f));
        g.draw(rr);
        g.setColor(selected ? Color.WHITE : new Color(0x212121));
        g.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 34));
        centered(g, label, x + w / 2f, y + h / 2f);
    }

    /** Barra inferior sin botones de acción (esquema de las filas reales). */
    static void drawToolbar(Graphics2D g, int panelX) {
        g.setColor(new Color(0xFAFAFA));
        g.fillRect(panelX, BOARD_H, PW, H - BOARD_H);
        float rowH = 118, gap = 14, y = BOARD_H + 16;
        String[] row1 = {"✋ Mover", "➔ Flecha", "✎ Trazo", "🧽 Borrar"};
        float[] w1 = {215, 215, 195, 215};
        float x = panelX + 14;
        for (int i = 0; i < row1.length; i++) {
            button(g, x, y, w1[i], rowH, row1[i], i == 0);
            x += w1[i] + gap;
        }
        button(g, panelX + PW - 14 - 118, y, 118, rowH, "?", false);

        y += rowH + gap;
        int[] colors = {0x212121, 0xC62828, 0x1565C0, 0x2E7D32, 0xF9A825, 0xFFFFFF};
        x = panelX + 14;
        for (int i = 0; i < colors.length; i++) {
            RoundRectangle2D rr = new RoundRectangle2D.Float(x, y + 8, 102, rowH - 16, 22, 22);
            g.setColor(new Color(colors[i]));
            g.fill(rr);
            g.setColor(i == 0 ? new Color(0x212121) : new Color(0x616161));
            g.setStroke(new BasicStroke(i == 0 ? 6f : 2.5f));
            g.draw(rr);
            x += 102 + gap;
        }
        String[] row2 = {"Fino", "Medio", "Grueso"};
        float[] w2 = {130, 155, 170};
        for (int i = 0; i < row2.length; i++) {
            if (x + w2[i] > panelX + PW - 14) break;
            button(g, x, y, w2[i], rowH, row2[i], i == 1);
            x += w2[i] + gap;
        }

        y += rowH + gap;
        String[] row3 = {"Limpiar dibujos", "Posiciones ini…", "💾 Guardar…"};
        float[] w3 = {330, 330, 300};
        x = panelX + 14;
        for (int i = 0; i < row3.length; i++) {
            if (x + w3[i] > panelX + PW - 14) break;
            button(g, x, y, w3[i], rowH, row3[i], false);
            x += w3[i] + gap;
        }
    }

    public static void main(String[] args) throws Exception {
        String out = args.length > 0 ? args[0] : "pizarra-menu-preview.png";
        BufferedImage img = new BufferedImage(2 * PW, H, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,
                RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        // Izquierda: toque en el 3 de abajo, menú encima de él.
        float[] anchor = drawCourt(g, 0, 2);
        drawMenu(g, 0, anchor);
        drawToolbar(g, 0);

        // Derecha: jugador aparcado arriba del banquillo (esquina),
        // menú debajo y desplazado a la izquierda, sin salirse.
        anchor = drawCourt(g, PW, 5);
        drawMenu(g, PW, anchor);
        drawToolbar(g, PW);

        g.dispose();
        ImageIO.write(img, "png", new File(out));
        System.out.println("Escrito " + out);
    }
}
