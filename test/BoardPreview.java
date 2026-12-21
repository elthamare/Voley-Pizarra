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
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.io.File;

import javax.imageio.ImageIO;

/**
 * Previsualización del diseño vertical de la pizarra (1.6) en un
 * lienzo tipo Pixel 9a (1080x2400): campo de abajo hacia arriba,
 * banquillo en franja derecha, sin títulos y botones abajo.
 *
 * No es el código Canvas de la app: replica la escena con AWT usando
 * la misma transformación pura BoardLayout y la misma geometría de
 * iconos IconArt (vía IconPreview.AwtSink), con posiciones iniciales
 * como las de BoardState, un jugador aparcado, dos iconos y una
 * flecha. La zona de botones se esquematiza con las filas reales.
 * Uso: java BoardPreview [salida.png]
 */
public class BoardPreview {
    static final int W = 1080, H = 2400;
    static final int BOARD_H = 1980; // resto: botones abajo
    static float scale, offX, offY;

    static float px(float u) { return offX + (u - BoardLayout.WORLD_U0) * scale; }
    static float py(float v) { return offY + (v - BoardLayout.WORLD_V0) * scale; }
    static float sx(float x, float y) { return px(BoardLayout.toVisual(x, y)[0]); }
    static float sy(float x, float y) { return py(BoardLayout.toVisual(x, y)[1]); }

    static void rect(Graphics2D g, float u0, float v0, float u1, float v1, Color c) {
        g.setColor(c);
        g.fill(new Rectangle2D.Float(px(u0), py(v0), (u1 - u0) * scale, (v1 - v0) * scale));
    }

    static void line(Graphics2D g, float u0, float v0, float u1, float v1,
                     Color c, float wM, boolean dashed) {
        g.setColor(c);
        float w = Math.max(1f, wM * scale);
        g.setStroke(dashed
                ? new BasicStroke(w, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND, 10f,
                        new float[]{0.2f * scale, 0.15f * scale}, 0f)
                : new BasicStroke(w, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(new Line2D.Float(px(u0), py(v0), px(u1), py(v1)));
    }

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

    static void button(Graphics2D g, float x, float y, float w, float h,
                       String label, boolean selected, int iconType) {
        RoundRectangle2D rr = new RoundRectangle2D.Float(x, y, w, h, 22, 22);
        g.setColor(selected ? new Color(0x1565C0) : Color.WHITE);
        g.fill(rr);
        g.setColor(new Color(0x616161));
        g.setStroke(new BasicStroke(2.5f));
        g.draw(rr);
        g.setColor(selected ? Color.WHITE : new Color(0x212121));
        g.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 34));
        float textCx = x + w / 2f;
        if (iconType >= 0) {
            IconArt.draw(new IconPreview.AwtSink(g, x + 40, y + h / 2f, 30), iconType);
            textCx += 34;
        }
        centered(g, label, textCx, y + h / 2f);
    }

    public static void main(String[] args) throws Exception {
        String out = args.length > 0 ? args[0] : "pizarra-vertical-preview.png";
        BufferedImage img = new BufferedImage(W, H, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,
                RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        scale = Math.min(W / (BoardLayout.WORLD_U1 - BoardLayout.WORLD_U0),
                BOARD_H / (BoardLayout.WORLD_V1 - BoardLayout.WORLD_V0));
        offX = (W - scale * (BoardLayout.WORLD_U1 - BoardLayout.WORLD_U0)) / 2f;
        offY = (BOARD_H - scale * (BoardLayout.WORLD_V1 - BoardLayout.WORLD_V0)) / 2f;

        // Fondo y campo
        g.setColor(new Color(0x2E7D32));
        g.fillRect(0, 0, W, BOARD_H);
        rect(g, 0, 0, 9, 18, new Color(0xF0B26B));
        rect(g, 0, 6, 9, 12, new Color(0xE89B4E));

        // Banquillo: franja derecha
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

        // Líneas
        g.setColor(Color.WHITE);
        g.setStroke(new BasicStroke(0.07f * scale));
        g.draw(new Rectangle2D.Float(px(0), py(0), 9 * scale, 18 * scale));
        line(g, 0, 6, 9, 6, Color.WHITE, 0.06f, false);
        line(g, 0, 12, 9, 12, Color.WHITE, 0.06f, false);
        line(g, -0.5f, 6, 0, 6, Color.WHITE, 0.06f, true);
        line(g, 9, 6, 9.5f, 6, Color.WHITE, 0.06f, true);
        line(g, -0.5f, 12, 0, 12, Color.WHITE, 0.06f, true);
        line(g, 9, 12, 9.5f, 12, Color.WHITE, 0.06f, true);

        // Red horizontal
        rect(g, -0.35f, 8.93f, 9.35f, 9.07f, new Color(236, 239, 241, 200));
        for (float u = -0.2f; u <= 9.2f; u += 0.45f) {
            line(g, u, 8.93f, u, 9.07f, new Color(0x37474F), 0.035f, false);
        }
        circle(g, px(-0.45f), py(9), 0.14f * scale, new Color(0x263238), null, 0);
        circle(g, px(9.45f), py(9), 0.14f * scale, new Color(0x263238), null, 0);

        // Posiciones iniciales (como BoardState), con el 6 de abajo
        // aparcado en el banquillo para enseñar la franja en uso.
        float[][] a = {{1.6f, 7}, {7.8f, 7}, {7.8f, 4.5f},
                {7.8f, 2}, {1.6f, 2}, {1.6f, 4.5f}};
        Color[] team = {new Color(0x1565C0), new Color(0xC62828)};
        for (int i = 0; i < 12; i++) {
            float x, y;
            if (i < 6) { x = a[i][0]; y = a[i][1]; }
            else { x = 18 - a[i - 6][0]; y = 9 - a[i - 6][1]; }
            if (i == 5) { x = 20f; y = 7.5f; } // aparcado
            float cx = sx(x, y), cy = sy(x, y), r = 0.50f * scale;
            circle(g, cx + 0.05f * scale, cy + 0.07f * scale, r,
                    new Color(0, 0, 0, 70), null, 0);
            circle(g, cx, cy, r, team[i / 6], null, 0);
            circle(g, cx, cy, r - 0.03f * scale, null, Color.WHITE, 0.06f * scale);
            g.setColor(Color.WHITE);
            g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, Math.round(0.58f * scale)));
            centered(g, String.valueOf(i % 6 + 1), cx, cy);
        }

        // Iconos de ejemplo: colocación junto al 3 de abajo, bloqueo arriba.
        IconArt.draw(new IconPreview.AwtSink(g, sx(7.8f, 3.3f), sy(7.8f, 3.3f),
                0.46f * scale), 2);
        IconArt.draw(new IconPreview.AwtSink(g, sx(10.2f, 5.7f), sy(10.2f, 5.7f),
                0.46f * scale), 4);

        // Balón
        float bx = sx(8.1f, 4.5f), by = sy(8.1f, 4.5f), br = 0.36f * scale;
        circle(g, bx + 0.04f * scale, by + 0.06f * scale, br,
                new Color(0, 0, 0, 70), null, 0);
        circle(g, bx, by, br, Color.WHITE, new Color(0x37474F), 0.045f * scale);

        // Flecha de ejemplo, encima de todo: remate del 4 de abajo.
        float ax0 = sx(6.5f, 2), ay0 = sy(6.5f, 2);
        float ax1 = sx(11.5f, 6.5f), ay1 = sy(11.5f, 6.5f);
        g.setColor(new Color(0x212121));
        g.setStroke(new BasicStroke(0.09f * scale, BasicStroke.CAP_ROUND,
                BasicStroke.JOIN_ROUND));
        g.draw(new Line2D.Float(ax0, ay0, ax1, ay1));
        double ang = Math.atan2(ay1 - ay0, ax1 - ax0);
        float head = 0.36f * scale;
        Path2D tri = new Path2D.Float();
        tri.moveTo(ax1, ay1);
        tri.lineTo(ax1 - head * Math.cos(ang - 0.45), ay1 - head * Math.sin(ang - 0.45));
        tri.lineTo(ax1 - head * Math.cos(ang + 0.45), ay1 - head * Math.sin(ang + 0.45));
        tri.closePath();
        g.fill(tri);

        // Botones abajo (esquema de las 3 filas reales, sin títulos)
        g.setColor(new Color(0xFAFAFA));
        g.fillRect(0, BOARD_H, W, H - BOARD_H);
        float rowH = 118, gap = 14, x = 14, y = BOARD_H + 16;
        String[] row1 = {"✋ Mover", "➔ Flecha", "✎ Trazo", "🧽 Borrar", "S Saque", "R Recepc…"};
        float[] w1 = {205, 205, 185, 205, 185, 185};
        x = 14;
        for (int i = 0; i < row1.length; i++) {
            if (x + w1[i] > W - 150) break;
            button(g, x, y, w1[i], rowH, row1[i], i == 0, i >= 4 ? i - 4 : -1);
            x += w1[i] + gap;
        }
        button(g, W - 14 - 118, y, 118, rowH, "?", false, -1);

        y += rowH + gap;
        int[] colors = {0x212121, 0xC62828, 0x1565C0, 0x2E7D32, 0xF9A825, 0xFFFFFF};
        x = 14;
        for (int i = 0; i < colors.length; i++) {
            RoundRectangle2D rr = new RoundRectangle2D.Float(x, y + 8, 102, rowH - 16, 22, 22);
            g.setColor(new Color(colors[i]));
            g.fill(rr);
            g.setColor(i == 0 ? new Color(0x212121) : new Color(0x616161));
            g.setStroke(new BasicStroke(i == 0 ? 6f : 2.5f));
            g.draw(rr);
            if (i == 0) {
                g.setColor(Color.WHITE);
                g.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 40));
                centered(g, "✓", x + 51, y + rowH / 2f);
            }
            x += 102 + gap;
        }
        String[] row2 = {"Fino", "Medio", "Grueso", "↩ Desha…"};
        float[] w2 = {130, 155, 170, 205};
        for (int i = 0; i < row2.length; i++) {
            if (x + w2[i] > W - 14) break;
            button(g, x, y, w2[i], rowH, row2[i], i == 1, -1);
            x += w2[i] + gap;
        }

        y += rowH + gap;
        String[] row3 = {"Limpiar dibujos", "Posiciones ini…", "💾 Guardar…"};
        float[] w3 = {330, 330, 300};
        x = 14;
        for (int i = 0; i < row3.length; i++) {
            if (x + w3[i] > W - 14) break;
            button(g, x, y, w3[i], rowH, row3[i], false, -1);
            x += w3[i] + gap;
        }

        g.dispose();
        ImageIO.write(img, "png", new File(out));
        System.out.println("Escrito " + out + " (escala " + scale + " px/m)");
    }
}
