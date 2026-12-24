package com.serclaude.arcadelpacto;

import android.content.ContentValues;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.net.Uri;
import android.os.Build;
import android.provider.MediaStore;
import android.view.MotionEvent;
import android.view.View;

import org.json.JSONArray;
import org.json.JSONException;

import java.io.OutputStream;
import java.util.ArrayDeque;

/** Lienzo para colorear: tocar rellena una zona, o se pinta a mano con el dedo. */
final class Pintar extends View {
    private static final int LADO = 900;
    private final Bitmap hoja = Bitmap.createBitmap(LADO, LADO, Bitmap.Config.ARGB_8888);
    private final Canvas lienzo = new Canvas(hoja);
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint suave = new Paint(Paint.FILTER_BITMAP_FLAG);
    private final ArrayDeque<int[]> atras = new ArrayDeque<>();
    private Bitmap lineas;
    int color = 0xFFE53935;
    boolean aMano;
    private float antX, antY;

    Pintar(Context c) {
        super(c);
    }

    void dibujar(JSONArray formas) {
        lineas = Bitmap.createBitmap(LADO, LADO, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(lineas);
        Paint relleno = new Paint(), borde = new Paint(Paint.ANTI_ALIAS_FLAG);
        relleno.setColor(Color.WHITE);
        borde.setStyle(Paint.Style.STROKE);
        borde.setStrokeWidth(7);
        borde.setStrokeJoin(Paint.Join.ROUND);
        borde.setStrokeCap(Paint.Cap.ROUND);
        float k = LADO / 1000f;
        c.scale(k, k);
        c.drawColor(Color.WHITE);
        try {
            for (int i = 0; i < formas.length(); i++) {
                JSONArray f = formas.getJSONArray(i), v = f.getJSONArray(1);
                String tipo = f.getString(0);
                if (tipo.equals("c")) {
                    float x = v.getInt(0), y = v.getInt(1), r = v.getInt(2);
                    c.drawCircle(x, y, r, relleno);
                    c.drawCircle(x, y, r, borde);
                    continue;
                }
                Path camino = new Path();
                camino.moveTo(v.getInt(0), v.getInt(1));
                for (int j = 2; j < v.length(); j += 2) camino.lineTo(v.getInt(j), v.getInt(j + 1));
                if (tipo.equals("p")) {
                    camino.close();
                    c.drawPath(camino, relleno);
                }
                c.drawPath(camino, borde);
            }
        } catch (JSONException e) {
            throw new IllegalStateException(e);
        }
        atras.clear();
        lienzo.drawBitmap(lineas, 0, 0, null);
        invalidate();
    }

    private void recordar() {
        int[] px = new int[LADO * LADO];
        hoja.getPixels(px, 0, LADO, 0, 0, LADO, LADO);
        atras.push(px);
        if (atras.size() > 6) atras.removeLast();
    }

    void deshacer() {
        if (atras.isEmpty()) return;
        hoja.setPixels(atras.pop(), 0, LADO, 0, 0, LADO, LADO);
        invalidate();
    }

    private static boolean oscuro(int c) {
        return Color.red(c) < 110 && Color.green(c) < 110 && Color.blue(c) < 110;
    }

    /** Rellena la zona cerrada por líneas negras que contiene el punto. */
    private void rellenar(int x, int y) {
        int[] px = new int[LADO * LADO], base = new int[LADO * LADO];
        hoja.getPixels(px, 0, LADO, 0, 0, LADO, LADO);
        lineas.getPixels(base, 0, LADO, 0, 0, LADO, LADO);
        if (oscuro(base[y * LADO + x])) return;
        recordar();
        boolean[] visto = new boolean[LADO * LADO];
        int[] pila = new int[LADO * LADO];
        int n = 0;
        pila[n++] = y * LADO + x;
        visto[y * LADO + x] = true;
        while (n > 0) {
            int i = pila[--n], cx = i % LADO, cy = i / LADO;
            px[i] = color;
            int[] vecinos = {cx > 0 ? i - 1 : -1, cx < LADO - 1 ? i + 1 : -1,
                    cy > 0 ? i - LADO : -1, cy < LADO - 1 ? i + LADO : -1};
            for (int v : vecinos) {
                if (v < 0 || visto[v]) continue;
                visto[v] = true;
                if (!oscuro(base[v])) pila[n++] = v;
            }
        }
        hoja.setPixels(px, 0, LADO, 0, 0, LADO, LADO);
    }

    @Override
    protected void onMeasure(int ancho, int alto) {
        int w = MeasureSpec.getSize(ancho);
        setMeasuredDimension(w, w);
    }

    @Override
    protected void onDraw(Canvas c) {
        c.save();
        c.scale(getWidth() / (float) LADO, getWidth() / (float) LADO);
        c.drawBitmap(hoja, 0, 0, suave);
        c.restore();
    }

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        float k = LADO / (float) getWidth();
        float x = Math.max(0, Math.min(LADO - 1, e.getX() * k)), y = Math.max(0, Math.min(LADO - 1, e.getY() * k));
        getParent().requestDisallowInterceptTouchEvent(true);
        if (aMano) {
            p.setColor(color);
            p.setStrokeWidth(28);
            p.setStrokeCap(Paint.Cap.ROUND);
            if (e.getAction() == MotionEvent.ACTION_DOWN) {
                recordar();
                antX = x;
                antY = y;
            }
            lienzo.drawLine(antX, antY, x, y, p);
            antX = x;
            antY = y;
        } else if (e.getAction() == MotionEvent.ACTION_UP) {
            rellenar((int) x, (int) y);
        }
        invalidate();
        return true;
    }

    /** Guarda en la galería (Android 10 o superior). */
    boolean guardar() {
        if (Build.VERSION.SDK_INT < 29) return false;
        ContentValues v = new ContentValues();
        v.put(MediaStore.Images.Media.DISPLAY_NAME, "ArcaDelPacto_" + System.currentTimeMillis() + ".png");
        v.put(MediaStore.Images.Media.MIME_TYPE, "image/png");
        v.put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/ArcaDelPacto");
        Uri uri = getContext().getContentResolver().insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, v);
        if (uri == null) return false;
        try (OutputStream out = getContext().getContentResolver().openOutputStream(uri)) {
            return hoja.compress(Bitmap.CompressFormat.PNG, 100, out);
        } catch (Exception e) {
            return false;
        }
    }
}
