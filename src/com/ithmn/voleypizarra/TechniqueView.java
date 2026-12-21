package com.ithmn.voleypizarra;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.view.View;

/**
 * Dibuja una ilustración de técnica (figura de palitos) a partir de la
 * geometría de TechniqueArt, en el color de la acción y respetando el
 * tema claro/oscuro.
 */
public class TechniqueView extends View {
    private final TechniqueArt.Pose pose;
    private final int accent;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);

    public TechniqueView(Context c, String poseId, int accent) {
        super(c);
        this.pose = TechniqueArt.get(poseId);
        this.accent = accent;
        setContentDescription("Ilustración del paso");
    }

    private float ox, oy, sc;

    private float x(float v) { return ox + v * sc; }
    private float y(float v) { return oy + v * sc; }

    private void line(Canvas c, float x1, float y1, float x2, float y2) {
        c.drawLine(x(x1), y(y1), x(x2), y(y2), paint);
    }

    private void stroke(int color, float widthUnits) {
        paint.setStyle(Paint.Style.STROKE);
        paint.setColor(color);
        paint.setStrokeWidth(widthUnits * sc);
        paint.setStrokeCap(Paint.Cap.ROUND);
        paint.setStrokeJoin(Paint.Join.ROUND);
    }

    @Override
    protected void onDraw(Canvas c) {
        super.onDraw(c);
        if (pose == null) return;
        sc = Math.min(getWidth(), getHeight()) / 100f;
        ox = (getWidth() - 100 * sc) / 2f;
        oy = (getHeight() - 100 * sc) / 2f;
        boolean dark = Ui.isDark(getContext());
        int limb = dark ? Color.parseColor("#CFD8DC") : Color.parseColor("#37474F");
        int limbFar = dark ? Color.parseColor("#78909C") : Color.parseColor("#90A4AE");
        int muted = Ui.muted(getContext());
        TechniqueArt.Pose p = pose;

        // Red (perfil): malla a la derecha del poste
        if (p.netX >= 0) {
            stroke(muted, 0.6f);
            for (float nx = p.netX; nx <= p.netX + 14; nx += 3.5f)
                line(c, nx, 30, nx, TechniqueArt.GROUND_Y);
            for (float ny = 30; ny <= TechniqueArt.GROUND_Y; ny += 7)
                line(c, p.netX, ny, p.netX + 14, ny);
            stroke(dark ? Color.parseColor("#B0BEC5") : Color.parseColor("#616161"), 1.6f);
            line(c, p.netX, 30, p.netX + 14, 30);
        }

        // Suelo y línea de fondo/ataque
        stroke(dark ? Color.parseColor("#616161") : Color.parseColor("#BDBDBD"), 1.3f);
        line(c, 2, TechniqueArt.GROUND_Y, 98, TechniqueArt.GROUND_Y);
        if (p.lineX >= 0) {
            stroke(accent, 1.8f);
            line(c, p.lineX, TechniqueArt.GROUND_Y - 2, p.lineX, TechniqueArt.GROUND_Y + 2);
        }

        // Flechas de movimiento/trayectoria
        stroke(accent, 1.4f);
        for (float[] a : p.arrows) {
            float mx = (a[0] + a[2]) / 2f, my = (a[1] + a[3]) / 2f + a[4];
            Path path = new Path();
            path.moveTo(x(a[0]), y(a[1]));
            path.quadTo(x(mx), y(my), x(a[2]), y(a[3]));
            c.drawPath(path, paint);
            double ang = Math.atan2(a[3] - my, a[2] - mx);
            for (double d : new double[]{2.65, -2.65}) {
                line(c, a[2], a[3],
                        a[2] + (float) (4.5 * Math.cos(ang + d)),
                        a[3] + (float) (4.5 * Math.sin(ang + d)));
            }
        }

        // Pierna y brazo lejanos (más claros, dan profundidad)
        stroke(limbFar, 2.3f);
        line(c, p.hipLX, p.hipLY, p.knLX, p.knLY);
        line(c, p.knLX, p.knLY, p.anLX, p.anLY);
        line(c, p.shLX, p.shLY, p.elLX, p.elLY);
        line(c, p.elLX, p.elLY, p.wrLX, p.wrLY);

        // Tronco con la camiseta del color de la acción
        stroke(accent, 3.6f);
        line(c, p.neckX, p.neckY, (p.hipLX + p.hipRX) / 2f, (p.hipLY + p.hipRY) / 2f);

        // Pierna y brazo cercanos
        stroke(limb, 2.4f);
        line(c, p.hipRX, p.hipRY, p.knRX, p.knRY);
        line(c, p.knRX, p.knRY, p.anRX, p.anRY);
        line(c, p.shRX, p.shRY, p.elRX, p.elRY);
        line(c, p.elRX, p.elRY, p.wrRX, p.wrRY);

        // Manos y, si toca, dedos abiertos
        float[][] wrists = {{p.wrLX, p.wrLY}, {p.wrRX, p.wrRY}};
        for (int i = 0; i < wrists.length; i++) {
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(i == 0 ? limbFar : limb);
            c.drawCircle(x(wrists[i][0]), y(wrists[i][1]), 1.7f * sc, paint);
            if (p.spreadHands) {
                stroke(i == 0 ? limbFar : limb, 0.9f);
                for (int k = -1; k <= 1; k++)
                    line(c, wrists[i][0], wrists[i][1],
                            wrists[i][0] + k * 2.2f, wrists[i][1] - 3.6f);
            }
        }

        // Cabeza
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(Color.parseColor("#FFE0B2"));
        c.drawCircle(x(p.headX), y(p.headY), 6 * sc, paint);
        stroke(limb, 1.1f);
        c.drawCircle(x(p.headX), y(p.headY), 6 * sc, paint);

        // Balón con costuras
        if (p.ballX >= 0) {
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(Color.parseColor("#FFF3E0"));
            c.drawCircle(x(p.ballX), y(p.ballY), p.ballR * sc, paint);
            stroke(Color.parseColor("#EF6C00"), 1.0f);
            c.drawCircle(x(p.ballX), y(p.ballY), p.ballR * sc, paint);
            RectF r1 = new RectF(x(p.ballX - p.ballR), y(p.ballY - p.ballR * 1.4f),
                    x(p.ballX + p.ballR), y(p.ballY + p.ballR * 0.6f));
            c.drawArc(r1, 20, 140, false, paint);
            RectF r2 = new RectF(x(p.ballX - p.ballR * 1.4f), y(p.ballY - p.ballR),
                    x(p.ballX + p.ballR * 0.6f), y(p.ballY + p.ballR));
            c.drawArc(r2, -70, 140, false, paint);
        }
    }
}
