package com.serclaude.arcadelpacto;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.os.SystemClock;
import android.view.View;

import java.util.Random;

/** Presentación animada al abrir la app. Un toque la salta. */
final class Intro extends View {
    private static final long DURA = 5600;
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final float[][] estrellas = new float[110][4];
    private long inicio;
    private boolean cerrando;
    private final Runnable alTerminar;

    Intro(Context c, Runnable alTerminar) {
        super(c);
        this.alTerminar = alTerminar;
        setClickable(true);
        setBackgroundColor(0xFF050410);      // tapa por completo la app
        setOnClickListener(v -> cerrar());
        setContentDescription("Arca del Pacto. Toca para entrar");
        Random r = new Random(7);
        for (float[] e : estrellas) for (int i = 0; i < 4; i++) e[i] = r.nextFloat();
    }

    private void cerrar() {
        if (cerrando) return;
        cerrando = true;
        animate().alpha(0).scaleX(1.25f).scaleY(1.25f).setDuration(600).withEndAction(alTerminar);
    }

    /** Avance de 0 a 1 entre dos momentos, con final suave. */
    private static float tramo(long t, long desde, long hasta) {
        float x = Math.max(0, Math.min(1, (t - desde) / (float) (hasta - desde)));
        return 1 - (1 - x) * (1 - x) * (1 - x);
    }

    private static int alfa(float a, int color) {
        return (Math.round(Math.max(0, Math.min(1, a)) * 255) << 24) | (color & 0x00FFFFFF);
    }

    @Override
    protected void onDraw(Canvas c) {
        if (inicio == 0) inicio = SystemClock.uptimeMillis();
        long t = SystemClock.uptimeMillis() - inicio;
        float w = getWidth(), h = getHeight(), u = Math.min(w, h / 1.8f) / 360f;
        float cx = w / 2, cy = h * 0.38f;

        p.setStyle(Paint.Style.FILL);
        p.setColor(0xFF000000);             // el degradado hereda la opacidad del pincel
        p.setShader(new LinearGradient(0, 0, 0, h, new int[]{0xFF050410, 0xFF1C1338, 0xFF0F0D1C}, null,
                Shader.TileMode.CLAMP));
        c.drawRect(0, 0, w, h, p);
        p.setShader(null);

        for (float[] e : estrellas) {                                     // estrellas que titilan
            float brillo = 0.45f + 0.55f * (float) Math.sin(t / 300.0 + e[3] * 20);
            p.setColor(alfa(brillo * tramo(t, 0, 900), 0xFFF5EEDC));
            c.drawCircle(e[0] * w, e[1] * h, (0.5f + e[2] * 1.6f) * u, p);
        }

        float luz = tramo(t, 700, 2200);                                  // resplandor y rayos
        float radio = Math.max(w, h) * 0.7f * (0.3f + 0.7f * luz);
        p.setColor(0xFF000000);             // el degradado hereda la opacidad del pincel
        p.setShader(new RadialGradient(cx, cy, radio, new int[]{alfa(0.75f * luz, 0xFFFFDF85),
                alfa(0.18f * luz, 0xFFC9962F), 0}, new float[]{0, 0.35f, 1}, Shader.TileMode.CLAMP));
        c.drawCircle(cx, cy, radio, p);
        Path rayos = new Path();
        for (int i = 0; i < 18; i++) {
            double g = Math.PI * 2 * i / 18 + t / 4200.0;
            rayos.moveTo(cx, cy);
            rayos.lineTo(cx + (float) Math.cos(g - 0.045) * radio, cy + (float) Math.sin(g - 0.045) * radio);
            rayos.lineTo(cx + (float) Math.cos(g + 0.045) * radio, cy + (float) Math.sin(g + 0.045) * radio);
            rayos.close();
        }
        c.drawPath(rayos, p);
        p.setShader(null);

        float sube = tramo(t, 900, 2500);                                 // el Arca
        if (sube > 0) {
            c.save();
            c.translate(cx, cy + (1 - sube) * 120 * u + (float) Math.sin(t / 500.0) * 4 * u);
            c.scale(u * (0.6f + 0.4f * sube), u * (0.6f + 0.4f * sube));
            arca(c, sube);
            c.restore();
        }

        for (int i = 0; i < 45; i++) {                                    // chispas que suben
            float[] e = estrellas[i];
            float vida = (t / (2200f + e[2] * 1800) + e[3]) % 1;
            p.setColor(alfa((1 - vida) * tramo(t, 1500, 2500), 0xFFFFD978));
            c.drawCircle(cx + (e[0] - 0.5f) * 280 * u + (float) Math.sin(vida * 8 + i) * 8 * u,
                    cy + 80 * u - vida * 260 * u, (1 + e[2] * 2) * u, p);
        }

        float onda = tramo(t, 2300, 3100);                                // destello
        if (onda > 0 && onda < 1) {
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(10 * u * (1 - onda));
            p.setColor(alfa(1 - onda, 0xFFFFF4D6));
            c.drawCircle(cx, cy, onda * w, p);
            p.setStyle(Paint.Style.FILL);
        }

        p.setTypeface(Typeface.create(Typeface.SERIF, Typeface.BOLD));
        letras(c, "ARCA DEL PACTO", cx, h * 0.63f, 36 * u, w, t, 2400, u);
        float linea = tramo(t, 3400, 4100);
        p.setColor(Ui.ORO);
        c.drawRect(cx - 110 * u * linea, h * 0.63f + 16 * u, cx + 110 * u * linea, h * 0.63f + 18 * u, p);

        p.setTextAlign(Paint.Align.CENTER);
        p.setTypeface(Typeface.create(Typeface.SERIF, Typeface.ITALIC));
        p.setTextSize(17 * u);
        p.setColor(alfa(tramo(t, 3600, 4500), 0xFFF5EEDC));
        c.drawText("\u00ABAntorcha para mis pies es tu palabra\u00BB", cx, h * 0.71f, p);
        p.setTextSize(13 * u);
        p.setColor(alfa(tramo(t, 3900, 4700), 0xFFA9A2C0));
        c.drawText("Salmo 118", cx, h * 0.71f + 22 * u, p);

        p.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD));
        p.setLetterSpacing(0.3f);
        p.setTextSize(12 * u);
        p.setColor(alfa(tramo(t, 4100, 4900), Ui.ORO));
        c.drawText("SERCLAUDE STUDIOS", cx, h * 0.91f, p);
        p.setLetterSpacing(0);
        p.setTextSize(11 * u);
        p.setColor(alfa(0.7f * tramo(t, 4300, 5000), 0xFFA9A2C0));
        c.drawText("Toca para entrar", cx, h * 0.945f, p);

        if (t >= DURA) cerrar();
        if (!cerrando) postInvalidateOnAnimation();
    }

    private void caja(Canvas c, float l, float t, float r, float b, float radio) {
        c.drawRoundRect(l, t, r, b, radio, radio, p);
    }

    /** Cofre dorado con sus dos querubines y las varas para cargarlo. */
    private void arca(Canvas c, float a) {
        Shader oro = new LinearGradient(-100, -60, 100, 90, new int[]{alfa(a, 0xFFFFF0B8), alfa(a, 0xFFD9A93C),
                alfa(a, 0xFF7A4E12), alfa(a, 0xFFE8C468)}, null, Shader.TileMode.CLAMP);
        p.setColor(0xFFFFFFFF);
        p.setShader(oro);
        caja(c, -135, 42, 135, 50, 4);                  // vara
        c.drawCircle(-135, 46, 7, p);
        c.drawCircle(135, 46, 7, p);
        caja(c, -82, 8, 82, 78, 6);                     // cofre
        caja(c, -92, -4, 92, 12, 5);                    // propiciatorio
        caja(c, -74, 76, -58, 94, 3);
        caja(c, 58, 76, 74, 94, 3);
        for (int lado = -1; lado <= 1; lado += 2) {     // querubines
            c.save();
            c.scale(lado, 1);
            Path ala = new Path();
            ala.moveTo(52, -34);
            ala.cubicTo(40, -82, 16, -84, 3, -66);
            ala.cubicTo(20, -66, 22, -56, 14, -52);
            ala.cubicTo(28, -52, 30, -42, 24, -38);
            ala.cubicTo(36, -38, 46, -32, 52, -20);
            ala.close();
            c.drawPath(ala, p);
            Path cuerpo = new Path();
            cuerpo.moveTo(54, -36);
            cuerpo.quadTo(70, -26, 74, -4);
            cuerpo.lineTo(40, -4);
            cuerpo.quadTo(44, -24, 54, -36);
            c.drawPath(cuerpo, p);
            c.drawCircle(53, -44, 9, p);
            c.restore();
        }
        p.setShader(null);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(2.5f);
        p.setColor(alfa(a, 0xFF5A3A0C));
        caja(c, -70, 20, 70, 66, 4);
        c.drawLine(0, 28, 0, 58, p);
        c.drawLine(-11, 38, 11, 38, p);
        p.setStyle(Paint.Style.FILL);
    }

    /** El nombre aparece letra por letra, cayendo y brillando. */
    private void letras(Canvas c, String s, float cx, float y, float tam, float ancho, long t, long desde, float u) {
        p.setTextAlign(Paint.Align.LEFT);
        p.setTextSize(tam);
        if (p.measureText(s) > ancho * 0.9f) {
            tam *= ancho * 0.9f / p.measureText(s);
            p.setTextSize(tam);
        }
        float x = cx - p.measureText(s) / 2;
        for (int i = 0; i < s.length(); i++) {
            String letra = s.substring(i, i + 1);
            float e = tramo(t, desde + i * 80L, desde + i * 80L + 600);
            if (e > 0) {
                float ly = y + (1 - e) * 40 * u;
                p.setColor(alfa(e, 0xFFFFE6A3));
                p.setShadowLayer(16 * u, 0, 0, alfa(e, 0xFFFFC94D));
                c.drawText(letra, x, ly, p);
                p.clearShadowLayer();
            }
            x += p.measureText(letra);
        }
    }
}
