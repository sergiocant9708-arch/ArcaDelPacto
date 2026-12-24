package com.serclaude.arcadelpacto;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Piezas visuales: colores, tarjetas y textos. */
final class Ui {
    static final int NOCHE = 0xFF0F0D1C, NOCHE2 = 0xFF231A3D, TARJETA = 0xFF1D1933;
    static final int ORO = 0xFFE8C468, ORO_OSCURO = 0xFF9A6F1E, CREMA = 0xFFF5EEDC, GRIS = 0xFFA9A2C0;
    static final int ROJO_NUMERO = 0xFF8C1C2B;

    static int dp(Context c, float v) {
        return Math.round(v * c.getResources().getDisplayMetrics().density);
    }

    static GradientDrawable fondo(Context c, int radio, int... colores) {
        GradientDrawable g = colores.length == 1 ? new GradientDrawable()
                : new GradientDrawable(GradientDrawable.Orientation.TL_BR, colores);
        if (colores.length == 1) g.setColor(colores[0]);
        g.setCornerRadius(dp(c, radio));
        return g;
    }

    static Drawable pulsable(GradientDrawable base) {
        return new RippleDrawable(ColorStateList.valueOf(0x55FFFFFF), base, null);
    }

    static TextView texto(Context c, String t, float sp, int color) {
        TextView v = new TextView(c);
        v.setText(t);
        v.setTextSize(sp);
        v.setTextColor(color);
        return v;
    }

    static TextView serif(Context c, String t, float sp, int color) {
        TextView v = texto(c, t, sp, color);
        v.setTypeface(Typeface.SERIF, Typeface.BOLD);
        return v;
    }

    /** Botón plano: texto centrado sobre un fondo redondeado. */
    static TextView boton(Context c, String t, float sp, int color, GradientDrawable fondo,
                          View.OnClickListener accion) {
        TextView v = texto(c, t, sp, color);
        v.setGravity(Gravity.CENTER);
        v.setPadding(dp(c, 8), dp(c, 12), dp(c, 8), dp(c, 12));
        v.setBackground(pulsable(fondo));
        v.setOnClickListener(accion);
        return v;
    }

    static LinearLayout columna(Context c) {
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.VERTICAL);
        return l;
    }

    static LinearLayout.LayoutParams margen(Context c, int ancho, int alto, int l, int t, int r, int b) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(ancho, alto);
        p.setMargins(dp(c, l), dp(c, t), dp(c, r), dp(c, b));
        return p;
    }
}
