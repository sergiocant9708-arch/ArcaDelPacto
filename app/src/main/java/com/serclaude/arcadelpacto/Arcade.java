package com.serclaude.arcadelpacto;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.os.SystemClock;
import android.view.MotionEvent;
import android.view.View;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;
import java.util.function.Consumer;

/** Juegos de acción: La honda de David y Lluvia de maná. Medidas en un campo de 1000 de ancho. */
abstract class Arcade extends View {
    final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    final int nivel;
    final Random azar;
    float alto = 1400;
    private final Consumer<Boolean> fin;
    private long antes;
    private boolean terminado;

    Arcade(Context c, int nivel, Consumer<Boolean> fin) {
        super(c);
        this.nivel = nivel;
        this.fin = fin;
        azar = new Random(nivel);
    }

    void terminar(boolean gano) {
        if (terminado) return;
        terminado = true;
        postDelayed(() -> {
            if (isAttachedToWindow()) fin.accept(gano);
        }, 500);
    }

    abstract void avanzar(float dt);

    abstract void pintar(Canvas c);

    abstract void toque(int accion, float x, float y);

    @Override
    protected void onDraw(Canvas c) {
        float k = getWidth() / 1000f;
        alto = getHeight() / k;
        long ahora = SystemClock.uptimeMillis();
        float dt = antes == 0 ? 0 : Math.min(0.05f, (ahora - antes) / 1000f);
        antes = ahora;
        if (!terminado) avanzar(dt);
        c.save();
        c.scale(k, k);
        pintar(c);
        c.restore();
        if (!terminado) postInvalidateOnAnimation();
    }

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        getParent().requestDisallowInterceptTouchEvent(true);
        float k = getWidth() / 1000f;
        if (!terminado) toque(e.getAction(), e.getX() / k, e.getY() / k);
        return true;
    }

    void cielo(Canvas c, int arriba, int abajo) {
        p.setStyle(Paint.Style.FILL);
        p.setColor(0xFF000000);
        p.setShader(new LinearGradient(0, 0, 0, alto, arriba, abajo, Shader.TileMode.CLAMP));
        c.drawRect(0, 0, 1000, alto, p);
        p.setShader(null);
    }

    void rotulo(Canvas c, String t, float y, int color) {
        p.setColor(color);
        p.setTextSize(44);
        p.setTypeface(Typeface.create(Typeface.SERIF, Typeface.BOLD));
        p.setTextAlign(Paint.Align.CENTER);
        c.drawText(t, 500, y, p);
    }

    /** Arrastra la honda hacia atrás y suelta para darle a Goliat en la cabeza. */
    static final class Honda extends Arcade {
        private final int meta;
        private int aciertos, piedras;
        private float gx = 500, sentido = 1, tiempo, destello;
        private boolean volando, apuntando;
        private float px, py, vx, vy, dx, dy;

        Honda(Context c, int nivel, Consumer<Boolean> fin) {
            super(c, nivel, fin);
            meta = 1 + (nivel - 1) / 12;
            piedras = meta + 5;
        }

        private float hondaY() {
            return alto - 260;
        }

        @Override
        void avanzar(float dt) {
            tiempo += dt;
            destello = Math.max(0, destello - dt);
            gx += sentido * (90 + nivel * 7) * dt;
            if (gx > 860) sentido = -1;
            if (gx < 140) sentido = 1;
            if (!volando) return;
            px += vx * dt;
            py += vy * dt;
            vy += 900 * dt;
            boolean fuera = px < -50 || px > 1050 || py > alto + 50;
            if (Math.hypot(px - gx, py - 210) < 80 - nivel * 0.4f) {
                aciertos++;
                destello = 0.4f;
                fuera = true;
            } else if (nivel >= 15) {                          // escudos que estorban
                for (int i = 0; i < 1 + (nivel - 15) / 20; i++) {
                    float ex = 500 + (float) Math.sin(tiempo * (1 + i * 0.4f) + i * 2) * 330, ey = 520 + i * 140;
                    if (Math.abs(px - ex) < 90 && Math.abs(py - ey) < 30) fuera = true;
                }
            }
            if (!fuera) return;
            volando = false;
            if (aciertos >= meta) terminar(true);
            else if (piedras == 0) terminar(false);
        }

        @Override
        void pintar(Canvas c) {
            cielo(c, 0xFF3C6FB5, 0xFFF2C879);
            p.setColor(0xFFB98A4A);
            c.drawOval(-200, alto - 190, 1200, alto + 250, p);
            // Goliat
            p.setColor(destello > 0 ? 0xFFFFFFFF : 0xFF6B4A33);
            c.drawRoundRect(gx - 75, 270, gx + 75, 440, 30, 30, p);
            p.setColor(0xFFD9A06B);
            c.drawCircle(gx, 210, 70, p);
            p.setColor(0xFF8C8F96);
            c.drawArc(gx - 80, 125, gx + 80, 270, 180, 180, true, p);
            p.setColor(0xFF2A1E0E);
            c.drawCircle(gx - 25, 215, 9, p);
            c.drawCircle(gx + 25, 215, 9, p);
            c.drawRoundRect(gx - 40, 245, gx + 40, 290, 20, 20, p);
            c.drawRect(gx - 60, 440, gx - 20, 520, p);
            c.drawRect(gx + 20, 440, gx + 60, 520, p);
            if (nivel >= 15) {
                for (int i = 0; i < 1 + (nivel - 15) / 20; i++) {
                    float ex = 500 + (float) Math.sin(tiempo * (1 + i * 0.4f) + i * 2) * 330, ey = 520 + i * 140;
                    p.setColor(0xFF9A6F1E);
                    c.drawRoundRect(ex - 90, ey - 22, ex + 90, ey + 22, 20, 20, p);
                }
            }
            float hy = hondaY();
            p.setStrokeWidth(18);
            p.setColor(0xFF5A3A0C);
            c.drawLine(440, hy - 40, 500, hy + 60, p);
            c.drawLine(560, hy - 40, 500, hy + 60, p);
            c.drawLine(500, hy + 60, 500, hy + 150, p);
            float sx = 500 + (apuntando ? dx : 0), sy = hy + (apuntando ? dy : 0);
            p.setStrokeWidth(6);
            p.setColor(0xFF2A1E0E);
            c.drawLine(440, hy - 40, sx, sy, p);
            c.drawLine(560, hy - 40, sx, sy, p);
            p.setColor(0xFF5F5F66);
            if (volando) c.drawCircle(px, py, 24, p);
            else if (piedras > 0) c.drawCircle(sx, sy, 24, p);
            if (apuntando) {                                   // guía de puntería
                p.setColor(0xAAFFFFFF);
                for (int i = 1; i <= 7; i++) {
                    float t = i * 0.07f;
                    c.drawCircle(sx - dx * 7 * t, sy - dy * 7 * t + 450 * t * t, 7, p);
                }
            }
            rotulo(c, "Aciertos " + aciertos + "/" + meta + "   Piedras " + piedras, 60, 0xFFFFFFFF);
        }

        @Override
        void toque(int accion, float x, float y) {
            if (volando || piedras == 0) return;
            if (accion == MotionEvent.ACTION_DOWN) apuntando = true;
            if (!apuntando) return;
            dx = Math.max(-260, Math.min(260, x - 500));
            dy = Math.max(0, Math.min(250, y - hondaY()));
            if (accion == MotionEvent.ACTION_UP) {
                apuntando = false;
                if (dy < 40) return;                           // sin tensar no dispara
                volando = true;
                piedras--;
                px = 500 + dx;
                py = hondaY() + dy;
                vx = -dx * 7;
                vy = -dy * 7;
            } else if (accion == MotionEvent.ACTION_CANCEL) apuntando = false;
        }
    }

    /** Mueve la canasta para recoger el maná y esquivar las piedras. */
    static final class Mana extends Arcade {
        private final int meta;
        private int juntado, vidas = 3;
        private float canasta = 500, espera;
        private final List<float[]> cosas = new ArrayList<>();  // x, y, velocidad, tipo

        Mana(Context c, int nivel, Consumer<Boolean> fin) {
            super(c, nivel, fin);
            meta = 10 + nivel / 3;
        }

        @Override
        void avanzar(float dt) {
            espera -= dt;
            if (espera <= 0) {
                espera = Math.max(0.3f, 0.85f - nivel * 0.008f);
                float piedra = azar.nextFloat() < 0.2f + Math.min(0.25f, nivel * 0.004f) ? 1 : 0;
                cosas.add(new float[]{80 + azar.nextFloat() * 840, -40,
                        330 + nivel * 9 + azar.nextFloat() * 120, piedra});
            }
            for (Iterator<float[]> i = cosas.iterator(); i.hasNext(); ) {
                float[] o = i.next();
                o[1] += o[2] * dt;
                if (Math.abs(o[1] - (alto - 170)) < 45 && Math.abs(o[0] - canasta) < 125) {
                    if (o[3] == 1) vidas--;
                    else juntado++;
                    i.remove();
                } else if (o[1] > alto) i.remove();
            }
            if (juntado >= meta) terminar(true);
            else if (vidas <= 0) terminar(false);
        }

        @Override
        void pintar(Canvas c) {
            cielo(c, 0xFF1C1338, 0xFFD98E4A);
            p.setColor(0xFFC9A064);
            c.drawOval(-300, alto - 140, 900, alto + 300, p);
            c.drawOval(300, alto - 110, 1400, alto + 300, p);
            for (float[] o : cosas) {
                if (o[3] == 1) {
                    p.setColor(0xFF4A4750);
                    c.drawCircle(o[0], o[1], 42, p);
                } else {
                    p.setColor(0x55FFF4C2);
                    c.drawCircle(o[0], o[1], 52, p);
                    p.setColor(0xFFFFF4D6);
                    c.drawCircle(o[0], o[1], 30, p);
                }
            }
            Path cesta = new Path();
            float y = alto - 180;
            cesta.moveTo(canasta - 115, y);
            cesta.lineTo(canasta + 115, y);
            cesta.lineTo(canasta + 75, y + 100);
            cesta.lineTo(canasta - 75, y + 100);
            cesta.close();
            p.setColor(0xFF8A5A22);
            c.drawPath(cesta, p);
            p.setColor(Ui.ORO);
            c.drawRoundRect(canasta - 125, y - 12, canasta + 125, y + 12, 12, 12, p);
            rotulo(c, "Maná " + juntado + "/" + meta + "   Vidas " + vidas, 60, 0xFFFFFFFF);
        }

        @Override
        void toque(int accion, float x, float y) {
            canasta = Math.max(125, Math.min(875, x));
        }
    }

    /** Lluvia de papelitos dorados al ganar. */
    static final class Confeti extends View {
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final float[][] d = new float[140][5];
        private final long inicio = SystemClock.uptimeMillis();

        Confeti(Context c) {
            super(c);
            Random r = new Random();
            for (float[] f : d) for (int i = 0; i < 5; i++) f[i] = r.nextFloat();
        }

        @Override
        protected void onDraw(Canvas c) {
            float t = (SystemClock.uptimeMillis() - inicio) / 1000f, w = getWidth(), h = getHeight();
            int[] colores = {0xFFE8C468, 0xFFFFF4D6, 0xFFE53935, 0xFF43A047, 0xFF1E88E5, 0xFF8E24AA};
            for (int i = 0; i < d.length; i++) {
                float[] f = d[i];
                float x = f[0] * w + (float) Math.sin(t * 4 + i) * 30;
                float y = -f[1] * h * 0.6f + t * h * (0.45f + f[2] * 0.4f);
                p.setColor(colores[i % colores.length]);
                c.save();
                c.rotate(t * 360 * (f[3] - 0.5f) * 2 + i * 30, x, y);
                c.drawRect(x - 10, y - 5, x + 10 + f[4] * 8, y + 7, p);
                c.restore();
            }
            if (t < 2.6f) postInvalidateOnAnimation();
        }
    }
}
