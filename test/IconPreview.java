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
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.io.File;

import javax.imageio.ImageIO;

/**
 * Lámina de previsualización de los iconos de acción (1.5): los dibuja
 * con AWT a partir de la misma geometría pura de IconArt que usa la
 * app con Canvas, en grande y en tamaño real aproximado.
 * Uso: java IconPreview [salida.png]
 */
public class IconPreview {
    static class AwtSink implements IconArt.Sink {
        private final Graphics2D g;
        private final float cx, cy, r;

        AwtSink(Graphics2D g, float cx, float cy, float r) {
            this.g = g;
            this.cx = cx;
            this.cy = cy;
            this.r = r;
        }

        private float x(float v) { return cx + v * r; }
        private float y(float v) { return cy + v * r; }

        private BasicStroke stroke(float w, boolean dashed) {
            float width = Math.max(1f, w * r);
            if (dashed) {
                return new BasicStroke(width, BasicStroke.CAP_ROUND,
                        BasicStroke.JOIN_ROUND, 10f,
                        new float[]{r * 0.16f, r * 0.13f}, 0f);
            }
            return new BasicStroke(width, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND);
        }

        public void circle(float x, float y, float rad, int fill, int stroke, float strokeW) {
            Ellipse2D e = new Ellipse2D.Float(x(x - rad), y(y - rad), 2 * rad * r, 2 * rad * r);
            if (fill != 0) {
                g.setColor(new Color(fill, true));
                g.fill(e);
            }
            if (stroke != 0) {
                g.setColor(new Color(stroke, true));
                g.setStroke(stroke(strokeW, false));
                g.draw(e);
            }
        }

        public void line(float x1, float y1, float x2, float y2, int color, float w) {
            g.setColor(new Color(color, true));
            g.setStroke(stroke(w, false));
            g.draw(new Line2D.Float(x(x1), y(y1), x(x2), y(y2)));
        }

        public void quad(float x1, float y1, float cxq, float cyq,
                         float x2, float y2, int color, float w, boolean dashed) {
            Path2D p = new Path2D.Float();
            p.moveTo(x(x1), y(y1));
            p.quadTo(x(cxq), y(cyq), x(x2), y(y2));
            g.setColor(new Color(color, true));
            g.setStroke(stroke(w, dashed));
            g.draw(p);
        }

        public void polygon(float[] xs, float[] ys, int fill) {
            Path2D p = new Path2D.Float();
            p.moveTo(x(xs[0]), y(ys[0]));
            for (int i = 1; i < xs.length; i++) p.lineTo(x(xs[i]), y(ys[i]));
            p.closePath();
            g.setColor(new Color(fill, true));
            g.fill(p);
        }

        public void roundRect(float x, float y, float w, float h, float rad,
                              int fill, int stroke, float strokeW) {
            RoundRectangle2D rr = new RoundRectangle2D.Float(
                    x(x), y(y), w * r, h * r, 2 * rad * r, 2 * rad * r);
            if (fill != 0) {
                g.setColor(new Color(fill, true));
                g.fill(rr);
            }
            if (stroke != 0) {
                g.setColor(new Color(stroke, true));
                g.setStroke(stroke(strokeW, false));
                g.draw(rr);
            }
        }

        public void text(String s, float x, float y, float size, int color) {
            g.setColor(new Color(color, true));
            g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, Math.round(size * r)));
            FontMetrics fm = g.getFontMetrics();
            g.drawString(s, x(x) - fm.stringWidth(s) / 2f,
                    y(y) + (fm.getAscent() - fm.getDescent()) / 2f);
        }
    }

    public static void main(String[] args) throws Exception {
        String out = args.length > 0 ? args[0] : "iconos-preview.png";
        String[] names = {"Saque", "Recepción", "Colocación", "Golpeo", "Bloqueo"};
        int w = 1250, h = 560;
        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        // Fondo tipo campo para juzgar el contraste real.
        g.setColor(new Color(0xF0B26B));
        g.fillRect(0, 0, w, h);
        g.setColor(new Color(0x2E7D32));
        g.fillRect(0, 430, w, h - 430);

        for (int i = 0; i < 5; i++) {
            float cx = 135 + i * 245;
            IconArt.draw(new AwtSink(g, cx, 150, 105), i); // grande
            g.setColor(new Color(0x263238));
            g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 30));
            FontMetrics fm = g.getFontMetrics();
            g.drawString(names[i], cx - fm.stringWidth(names[i]) / 2f, 310);
            // Tamaño real aprox. en la pizarra (~72 px) y en la barra (~56 px).
            IconArt.draw(new AwtSink(g, cx - 55, 375, 36), i);
            IconArt.draw(new AwtSink(g, cx + 45, 375, 28), i);
            // Sobre verde, como en la zona libre.
            IconArt.draw(new AwtSink(g, cx, 495, 32), i);
        }
        g.dispose();
        ImageIO.write(img, "png", new File(out));
        System.out.println("Escrito " + out);
    }
}
