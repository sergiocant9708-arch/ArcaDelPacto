package com.serclaude.arcadelpacto;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.view.View;

/** Título del testamento con rayos de luz y resplandor. */
final class Portada extends View {
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final String arriba;
    private final float d;
    private final ValueAnimator luz = ValueAnimator.ofFloat(0, 1);

    Portada(Context c, String arriba) {
        super(c);
        this.arriba = arriba;
        d = c.getResources().getDisplayMetrics().density;
        setContentDescription(arriba + " Testamento");
        luz.setDuration(2400);
        luz.setRepeatCount(ValueAnimator.INFINITE);
        luz.setRepeatMode(ValueAnimator.REVERSE);
        luz.addUpdateListener(a -> invalidate());
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        luz.start();
    }

    @Override
    protected void onDetachedFromWindow() {
        luz.cancel();
        super.onDetachedFromWindow();
    }

    @Override
    protected void onDraw(Canvas c) {
        float w = getWidth(), h = getHeight(), cx = w / 2, cy = h / 2;
        float t = (float) luz.getAnimatedValue();

        // resplandor y rayos, ovalados para que no se corten arriba ni abajo
        int a = Math.round(90 + 70 * t);
        c.save();
        c.scale(1, h / w, cx, cy);
        p.setShader(new RadialGradient(cx, cy, w / 2, (a << 24) | 0xFFD978, 0x00FFD978, Shader.TileMode.CLAMP));
        c.drawCircle(cx, cy, w / 2, p);
        Path rayo = new Path();
        for (int i = 0; i < 16; i++) {
            double g = Math.PI * 2 * i / 16 + t * 0.12;
            rayo.moveTo(cx, cy);
            rayo.lineTo(cx + (float) Math.cos(g - 0.05) * w / 2, cy + (float) Math.sin(g - 0.05) * w / 2);
            rayo.lineTo(cx + (float) Math.cos(g + 0.05) * w / 2, cy + (float) Math.sin(g + 0.05) * w / 2);
            rayo.close();
        }
        c.drawPath(rayo, p);
        p.setShader(null);
        c.restore();

        p.setTextAlign(Paint.Align.CENTER);
        p.setTypeface(Typeface.create(Typeface.SERIF, Typeface.BOLD));
        linea(c, arriba.toUpperCase(), cx, cy - 2 * d, 34 * d, w, t);
        linea(c, "TESTAMENTO", cx, cy + 28 * d, 24 * d, w, t);
        p.setColor(Ui.ORO);
        c.drawRect(cx - 80 * d, cy + 40 * d, cx - 12 * d, cy + 41.5f * d, p);
        c.drawRect(cx + 12 * d, cy + 40 * d, cx + 80 * d, cy + 41.5f * d, p);
        p.setTextSize(14 * d);
        c.drawText("✦", cx, cy + 45.5f * d, p);
    }

    private void linea(Canvas c, String s, float x, float y, float tam, float ancho, float t) {
        p.setTextSize(tam);
        float mide = p.measureText(s);
        if (mide > ancho * 0.9f) p.setTextSize(tam * ancho * 0.9f / mide);
        p.setColor(0xFFE8C468);
        p.setShadowLayer((8 + 14 * t) * d, 0, 0, 0xFFFFC94D);
        c.drawText(s, x, y, p);
        p.clearShadowLayer();
        p.setShader(new LinearGradient(0, y - tam, 0, y, new int[]{0xFFFFFBE8, 0xFFF4D684, 0xFFC08A26},
                null, Shader.TileMode.CLAMP));
        c.drawText(s, x, y, p);
        p.setShader(null);
    }
}
