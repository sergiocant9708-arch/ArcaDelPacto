package com.serclaude.arcadelpacto;

import android.animation.ValueAnimator;
import android.app.Activity;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Matrix;
import android.graphics.Shader;
import android.view.View;
import android.view.animation.AccelerateDecelerateInterpolator;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.ScrollView;
import android.widget.TextView;

/** Animaciones: abrir un libro, pasar la hoja y brillo en las letras. */
final class Efectos {
    static boolean ocupado;

    private static FrameLayout capa(Activity a) {
        return a.findViewById(android.R.id.content);
    }

    private static int[] lugar(Activity a, View v) {
        int[] p = new int[2], base = new int[2];
        v.getLocationInWindow(p);
        capa(a).getLocationInWindow(base);
        return new int[]{p[0] - base[0], p[1] - base[1]};
    }

    private static FrameLayout.LayoutParams en(int x, int y, int w, int h) {
        FrameLayout.LayoutParams p = new FrameLayout.LayoutParams(w, h);
        p.leftMargin = x;
        p.topMargin = y;
        return p;
    }

    /** El libro salta al centro, crece y abre la tapa; debajo queda la pantalla nueva. */
    static void abrirLibro(Activity a, Libro origen, String nombre, int color, Runnable siguiente) {
        if (ocupado) return;
        ocupado = true;
        int[] p = lugar(a, origen);
        int w = origen.getWidth(), h = origen.getHeight();
        int anchoTotal = capa(a).getWidth(), altoTotal = capa(a).getHeight();

        FrameLayout velo = new FrameLayout(a);
        velo.setClickable(true);
        velo.setBackgroundColor(0x00000000);
        View hoja = new View(a);
        hoja.setBackground(Ui.fondo(a, 6, 0xFFFFF9E8, 0xFFE9D9AE));
        Libro tapa = new Libro(a, nombre, color);
        velo.addView(hoja, en(p[0], p[1], w, h));
        velo.addView(tapa, en(p[0], p[1], w, h));
        capa(a).addView(velo, new FrameLayout.LayoutParams(-1, -1));

        float escala = Math.min(anchoTotal * 0.62f / w, altoTotal * 0.6f / h);
        float dx = anchoTotal / 2f - (p[0] + w / 2f) + w * escala * 0.18f;
        float dy = altoTotal / 2f - (p[1] + h / 2f);
        for (View v : new View[]{hoja, tapa}) {
            v.animate().translationX(dx).translationY(dy).scaleX(escala).scaleY(escala).setDuration(380)
                    .setInterpolator(new AccelerateDecelerateInterpolator());
        }
        velo.postDelayed(() -> {
            // girar sobre el lomo, sin que la tapa salte al cambiar el eje
            tapa.setPivotX(0);
            tapa.setTranslationX(dx - w * (escala - 1) / 2);
            tapa.setCameraDistance(a.getResources().getDisplayMetrics().density * 12000);
            tapa.animate().rotationY(-115).alpha(0.25f).setDuration(480);
        }, 390);
        velo.postDelayed(() -> {
            siguiente.run();                 // cambia la pantalla (quita el velo)
            capa(a).addView(velo, new FrameLayout.LayoutParams(-1, -1));
            tapa.setVisibility(View.GONE);
            hoja.animate().scaleX(escala * 2.6f).scaleY(escala * 2.2f).alpha(0).setDuration(320);
            velo.postDelayed(() -> {
                capa(a).removeView(velo);
                ocupado = false;
            }, 340);
        }, 880);
    }

    /** Fotografía la hoja actual, cambia de capítulo y la hace girar como una página. */
    static void pasarHoja(Activity a, ScrollView vieja, TextView texto, int fondo, int paso, Runnable cambiar) {
        if (ocupado) return;
        int w = vieja.getWidth(), h = vieja.getHeight();
        if (w <= 0 || h <= 0) {
            cambiar.run();
            return;
        }
        ocupado = true;
        Bitmap foto = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(foto);
        c.drawColor(fondo);
        c.translate(0, -vieja.getScrollY());
        texto.draw(c);
        int[] p = lugar(a, vieja);

        cambiar.run();

        ImageView hoja = new ImageView(a);
        hoja.setImageBitmap(foto);
        hoja.setClickable(true);
        capa(a).addView(hoja, en(p[0], p[1], w, h));
        hoja.setPivotX(paso > 0 ? 0 : w);
        hoja.setPivotY(h / 2f);
        hoja.setCameraDistance(a.getResources().getDisplayMetrics().density * 14000);
        ValueAnimator giro = ValueAnimator.ofFloat(0, 1);
        giro.setDuration(650);
        giro.setInterpolator(new AccelerateDecelerateInterpolator());
        giro.addUpdateListener(x -> {
            float t = (float) x.getAnimatedValue();
            hoja.setRotationY((paso > 0 ? -95 : 95) * t);
            int sombra = Math.round(150 * t) << 24;
            hoja.setColorFilter(sombra, android.graphics.PorterDuff.Mode.SRC_ATOP);
        });
        giro.start();
        hoja.postDelayed(() -> {
            capa(a).removeView(hoja);
            ocupado = false;
        }, 670);
    }

    /** Un destello que recorre las letras una y otra vez. */
    static void brillo(TextView t) {
        ValueAnimator v = ValueAnimator.ofFloat(-1, 2);
        v.setDuration(2800);
        v.setRepeatCount(ValueAnimator.INFINITE);
        Matrix m = new Matrix();
        final LinearGradient[] g = new LinearGradient[1];
        v.addUpdateListener(x -> {
            float w = t.getWidth();
            if (w <= 0) return;
            if (g[0] == null) {
                g[0] = new LinearGradient(0, 0, w * 0.5f, 0, new int[]{0xFFE8C468, 0xFFFFFFFF, 0xFFE8C468},
                        null, Shader.TileMode.CLAMP);
                t.getPaint().setShader(g[0]);
            }
            m.setTranslate(w * (float) x.getAnimatedValue(), 0);
            g[0].setLocalMatrix(m);
            t.invalidate();
        });
        t.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener() {
            public void onViewAttachedToWindow(View view) {
                v.start();
            }

            public void onViewDetachedFromWindow(View view) {
                v.cancel();
            }
        });
    }
}
