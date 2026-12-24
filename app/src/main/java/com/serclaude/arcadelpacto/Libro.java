package com.serclaude.arcadelpacto;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.view.MotionEvent;
import android.view.View;

/** Un libro dibujado: lomo, hojas, marco dorado, cinta y nombre. */
final class Libro extends View {
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final String nombre;
    private final int color;
    private final float d;

    Libro(Context c, String nombre, int color) {
        super(c);
        this.nombre = nombre;
        this.color = color;
        d = c.getResources().getDisplayMetrics().density;
        setContentDescription(nombre);
    }

    private static int mezclar(int a, int b, float t) {
        int r = 0xFF000000;
        for (int s = 0; s <= 16; s += 8) {
            int x = (a >> s) & 255, y = (b >> s) & 255;
            r |= Math.round(x + (y - x) * t) << s;
        }
        return r;
    }

    private void caja(Canvas c, float l, float t, float r, float b, float radio, int col) {
        p.setColor(col);
        c.drawRoundRect(l, t, r, b, radio * d, radio * d, p);
    }

    @Override
    protected void onDraw(Canvas c) {
        float w = getWidth(), h = getHeight() - 6 * d;
        p.setStyle(Paint.Style.FILL);
        caja(c, 6 * d, 7 * d, w, h, 7, 0x66000000);                      // sombra
        caja(c, 3 * d, 4 * d, w - 3 * d, h - d, 6, 0xFFEFE3C2);          // hojas
        p.setStrokeWidth(d * 0.6f);
        p.setColor(0xFFC2AF82);
        for (int i = 1; i <= 3; i++) c.drawLine(8 * d, h - d - i * 2 * d, w - 5 * d, h - d - i * 2 * d, p);

        float fin = w - 8 * d, base = h - 8 * d;
        p.setShader(new LinearGradient(0, 0, fin, base, mezclar(color, 0xFFFFFFFF, 0.22f),
                mezclar(color, 0xFF000000, 0.45f), Shader.TileMode.CLAMP));
        c.drawRoundRect(0, 0, fin, base, 7 * d, 7 * d, p);               // tapa
        p.setShader(null);
        float lomo = 12 * d;
        caja(c, 0, 0, lomo, base, 6, 0x55000000);
        p.setColor(Ui.ORO);
        for (float y : new float[]{0.13f, 0.18f, 0.82f, 0.87f}) c.drawRect(0, base * y, lomo, base * y + 1.6f * d, p);

        p.setStyle(Paint.Style.STROKE);                                  // marco dorado
        p.setStrokeWidth(1.2f * d);
        float x0 = lomo + 4 * d, x1 = fin - 5 * d;
        c.drawRoundRect(x0, 6 * d, x1, base - 6 * d, 4 * d, 4 * d, p);
        float cx = (x0 + x1) / 2;
        p.setStrokeWidth(2.4f * d);                                      // cruz
        c.drawLine(cx, 15 * d, cx, 34 * d, p);
        c.drawLine(cx - 6 * d, 21 * d, cx + 6 * d, 21 * d, p);
        p.setStyle(Paint.Style.FILL);

        Path cinta = new Path();                                         // cinta roja
        float cl = fin - 20 * d;
        cinta.moveTo(cl, base);
        cinta.lineTo(cl + 8 * d, base);
        cinta.lineTo(cl + 8 * d, h + 5 * d);
        cinta.lineTo(cl + 4 * d, h + d);
        cinta.lineTo(cl, h + 5 * d);
        cinta.close();
        p.setColor(0xFFB3303F);
        c.drawPath(cinta, p);

        nombrar(c, cx, base * 0.62f, x1 - x0 - 6 * d);
    }

    /** Escribe el nombre en una o dos líneas, achicando la letra hasta que quepa. */
    private void nombrar(Canvas c, float cx, float cy, float ancho) {
        int corte = nombre.lastIndexOf(' ');
        String[] lineas = corte > 1 ? new String[]{nombre.substring(0, corte), nombre.substring(corte + 1)}
                : new String[]{nombre};
        p.setTypeface(Typeface.create(Typeface.SERIF, Typeface.BOLD));
        p.setTextAlign(Paint.Align.CENTER);
        float tam = 15 * d;
        p.setTextSize(tam);
        for (String l : lineas) {
            float mide = p.measureText(l);
            if (mide > ancho) {
                tam *= ancho / mide;
                p.setTextSize(tam);
            }
        }
        p.setColor(0xFFFFF4D6);
        p.setShadowLayer(3 * d, 0, d, 0xAA000000);
        float y = cy - (lineas.length - 1) * tam * 0.6f;
        for (String l : lineas) {
            c.drawText(l, cx, y, p);
            y += tam * 1.2f;
        }
        p.clearShadowLayer();
    }

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        boolean abajo = e.getAction() == MotionEvent.ACTION_DOWN || e.getAction() == MotionEvent.ACTION_MOVE;
        animate().scaleX(abajo ? 0.93f : 1).scaleY(abajo ? 0.93f : 1).setDuration(120);
        return super.onTouchEvent(e);
    }
}
