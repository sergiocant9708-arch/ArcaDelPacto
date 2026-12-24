package com.serclaude.arcadelpacto;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.os.Bundle;
import android.speech.RecognizerIntent;
import android.speech.tts.TextToSpeech;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONObject;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Random;

/** Juegos bíblicos: sopa de letras, crucigrama, pronunciación y enseñanzas. */
public class Juegos extends Activity {
    private static final int N = 11, VERDE = 0xFF2F8F5B, ROJO = 0xFF8C3540;
    private final Random azar = new Random();
    private boolean enMenu = true;
    private Biblia biblia;
    private TextToSpeech voz;
    private JSONObject ensenanzas;
    private String esperado;
    private TextView resultado;

    // sopa
    private char[][] letras;
    private List<String> pendientes;
    private boolean[][] halladas;
    private TextView lista;
    private String[] tema;
    private int inicioF, inicioC, finF = -1, finC = -1;

    // crucigrama
    private List<Puzzle.Palabra> palabras;
    private char[][] solucion, escrito;
    private boolean[][] correctas;
    private Puzzle.Palabra activa;
    private int selF, selC;
    private TextView pista;
    private View tablero;

    @Override
    protected void onCreate(Bundle estado) {
        super.onCreate(estado);
        biblia = new Biblia(this);
        voz = new TextToSpeech(this, r -> {
            if (r == TextToSpeech.SUCCESS) voz.setLanguage(new Locale("es", "US"));
        });
        try (InputStream in = getAssets().open("ensenanzas.json")) {
            byte[] b = new byte[in.available()];
            int n = 0, k;
            while (n < b.length && (k = in.read(b, n, b.length - n)) > 0) n += k;
            ensenanzas = new JSONObject(new String(b, 0, n, "UTF-8"));
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
        menu();
    }

    @Override
    protected void onDestroy() {
        voz.shutdown();
        super.onDestroy();
    }

    @Override
    @SuppressWarnings("deprecation")
    public void onBackPressed() {
        if (enMenu) super.onBackPressed();
        else menu();
    }

    // ---------- Menú ----------

    private void menu() {
        LinearLayout v = pantalla("Juegos bíblicos", "Aprende jugando");
        enMenu = true;
        opcion(v, "Sopa de letras", "Personas, lugares y libros", 0xFF27506B, x -> sopa());
        opcion(v, "Crucigrama", "Pistas sobre la historia sagrada", 0xFF5B2F6E, x -> crucigrama());
        opcion(v, "Pronunciación", "Escucha y repite nombres difíciles", 0xFF2F5E47, x -> pronunciacion());
        opcion(v, "Enseñanzas", "Lo que nos deja cada libro", 0xFF6B4A1E, x -> libros());
        int mejor = getSharedPreferences("arca", MODE_PRIVATE).getInt("reto", 0);
        opcion(v, "Reto: ¿qué libro es?", "Mejor puntaje: " + mejor + " de 10", 0xFF7A2E35, x -> reto(1, 0));
    }

    private void opcion(LinearLayout v, String titulo, String detalle, int color, View.OnClickListener al) {
        LinearLayout c = Ui.columna(this);
        c.setPadding(dp(20), dp(18), dp(20), dp(18));
        c.setBackground(Ui.pulsable(Ui.fondo(this, 20, color, Ui.TARJETA)));
        c.addView(Ui.serif(this, titulo, 21, Ui.CREMA));
        c.addView(Ui.texto(this, detalle, 13, Ui.GRIS));
        c.setOnClickListener(al);
        v.addView(c, Ui.margen(this, -1, -2, 0, 12, 0, 0));
        c.setAlpha(0);
        c.setTranslationX(dp(60));
        c.animate().alpha(1).translationX(0).setStartDelay(v.getChildCount() * 60L).setDuration(300);
    }

    private LinearLayout pantalla(String titulo, String detalle) {
        enMenu = false;
        voz.stop();
        LinearLayout v = Ui.columna(this);
        v.setPadding(dp(16), dp(16), dp(16), dp(28));
        v.addView(Ui.boton(this, "‹  Volver", 14, Ui.ORO, Ui.fondo(this, 20, Ui.TARJETA), x -> onBackPressed()),
                Ui.margen(this, dp(110), -2, 0, 0, 0, 8));
        v.addView(Ui.serif(this, titulo, 28, Ui.CREMA));
        v.addView(Ui.texto(this, detalle, 13, Ui.GRIS));
        ScrollView s = new ScrollView(this);
        s.setBackground(Ui.fondo(this, 0, Ui.NOCHE2, Ui.NOCHE, Ui.NOCHE));
        s.setFillViewport(true);
        s.addView(v);
        setContentView(s);
        return v;
    }

    private TextView boton(String t, View.OnClickListener al) {
        return Ui.boton(this, t, 15, Ui.NOCHE, Ui.fondo(this, 24, 0xFFF2D488, 0xFFC9962F), al);
    }

    private void felicitar(String mensaje, Runnable otra) {
        new AlertDialog.Builder(this).setTitle("¡Muy bien!").setMessage(mensaje)
                .setPositiveButton("Jugar otra", (d, w) -> otra.run()).setNegativeButton("Menú", (d, w) -> menu())
                .show();
    }

    // ---------- Sopa de letras ----------

    private void sopa() {
        String[] nuevo;
        do nuevo = Banco.TEMAS[azar.nextInt(Banco.TEMAS.length)];
        while (nuevo == tema);
        tema = nuevo;
        pendientes = new ArrayList<>(Arrays.asList(tema).subList(1, tema.length));
        letras = Puzzle.sopa(pendientes, N, azar);
        halladas = new boolean[N][N];
        finF = -1;

        LinearLayout v = pantalla("Sopa de letras", tema[0] + " · desliza el dedo sobre la palabra");
        v.addView(new Tablero(this, true), Ui.margen(this, -1, -2, 0, 14, 0, 14));
        lista = Ui.texto(this, "", 17, Ui.CREMA);
        lista.setGravity(Gravity.CENTER);
        v.addView(lista);
        v.addView(boton("Otro tema", x -> sopa()), Ui.margen(this, -1, -2, 0, 16, 0, 0));
        listar();
    }

    private void listar() {
        StringBuilder t = new StringBuilder();
        for (int i = 1; i < tema.length; i++)
            t.append(pendientes.contains(tema[i]) ? tema[i] : "✓ " + tema[i].toLowerCase()).append(i < tema.length - 1 ? "   " : "");
        lista.setText(t);
    }

    /** Celdas entre el inicio y el fin, si forman una línea recta. */
    private List<int[]> trazo() {
        List<int[]> l = new ArrayList<>();
        if (finF < 0) return l;
        int df = finF - inicioF, dc = finC - inicioC;
        if (df != 0 && dc != 0 && Math.abs(df) != Math.abs(dc)) return l;
        int n = Math.max(Math.abs(df), Math.abs(dc));
        for (int i = 0; i <= n; i++)
            l.add(new int[]{inicioF + Integer.signum(df) * i, inicioC + Integer.signum(dc) * i});
        return l;
    }

    private void revisarTrazo() {
        StringBuilder a = new StringBuilder();
        for (int[] c : trazo()) a.append(letras[c[0]][c[1]]);
        String p = a.toString(), r = a.reverse().toString();
        String hallada = pendientes.contains(p) ? p : pendientes.contains(r) ? r : null;
        if (hallada != null) {
            for (int[] c : trazo()) halladas[c[0]][c[1]] = true;
            pendientes.remove(hallada);
            listar();
            if (pendientes.isEmpty()) felicitar("Encontraste todas las palabras de " + tema[0] + ".", this::sopa);
        }
        finF = -1;
    }

    // ---------- Crucigrama ----------

    private void crucigrama() {
        palabras = Puzzle.crucigrama(Arrays.asList(Banco.CRUCIGRAMA), N, N, 9, azar);
        solucion = new char[N][N];
        escrito = new char[N][N];
        correctas = new boolean[N][N];
        for (Puzzle.Palabra p : palabras)
            for (int i = 0; i < p.texto.length(); i++)
                solucion[p.fila + (p.horizontal ? 0 : i)][p.col + (p.horizontal ? i : 0)] = p.texto.charAt(i);

        LinearLayout v = pantalla("Crucigrama", "Toca una casilla y escribe. Tócala otra vez para cambiar de dirección.");
        tablero = new Tablero(this, false);
        v.addView(tablero, Ui.margen(this, -1, -2, 0, 10, 0, 10));
        pista = Ui.texto(this, "", 16, Ui.CREMA);
        pista.setPadding(dp(14), dp(10), dp(14), dp(10));
        pista.setBackground(Ui.fondo(this, 14, Ui.TARJETA));
        v.addView(pista, Ui.margen(this, -1, -2, 0, 0, 0, 8));
        for (String fila : new String[]{"QWERTYUIOP", "ASDFGHJKLÑ", "ZXCVBNM⌫"}) {
            LinearLayout f = new LinearLayout(this);
            f.setGravity(Gravity.CENTER);
            for (char c : fila.toCharArray()) {
                TextView t = Ui.boton(this, String.valueOf(c), 17, Ui.CREMA, Ui.fondo(this, 8, Ui.TARJETA),
                        x -> teclear(c));
                t.setPadding(0, dp(12), 0, dp(12));
                LinearLayout.LayoutParams p = Ui.margen(this, 0, -2, 2, 2, 2, 2);
                p.weight = c == '⌫' ? 2 : 1;
                f.addView(t, p);
            }
            v.addView(f);
        }
        v.addView(boton("Otro crucigrama", x -> crucigrama()), Ui.margen(this, -1, -2, 0, 14, 0, 0));
        activa = palabras.get(0);
        selF = activa.fila;
        selC = activa.col;
        mostrarPista();
    }

    private boolean contiene(Puzzle.Palabra p, int f, int c) {
        return p.horizontal ? f == p.fila && c >= p.col && c < p.col + p.texto.length()
                : c == p.col && f >= p.fila && f < p.fila + p.texto.length();
    }

    private void tocar(int f, int c) {
        if (solucion[f][c] == 0) return;
        boolean repetida = f == selF && c == selC;
        Puzzle.Palabra elegida = null;
        for (Puzzle.Palabra p : palabras) {
            if (!contiene(p, f, c)) continue;
            if (elegida == null || (repetida ? p != activa : p.horizontal == activa.horizontal)) elegida = p;
        }
        activa = elegida;
        selF = f;
        selC = c;
        mostrarPista();
    }

    private void mostrarPista() {
        pista.setText(activa.numero + (activa.horizontal ? " horizontal: " : " vertical: ") + activa.pista
                + " (" + activa.texto.length() + " letras)");
        tablero.invalidate();
    }

    private void teclear(char t) {
        int df = activa.horizontal ? 0 : 1, dc = activa.horizontal ? 1 : 0;
        if (t == '⌫') {
            if ((escrito[selF][selC] == 0 || correctas[selF][selC]) && contiene(activa, selF - df, selC - dc)) {
                selF -= df;
                selC -= dc;
            }
            if (!correctas[selF][selC]) escrito[selF][selC] = 0;
        } else {
            if (!correctas[selF][selC]) escrito[selF][selC] = t;
            if (contiene(activa, selF + df, selC + dc)) {
                selF += df;
                selC += dc;
            }
        }
        boolean todo = true;
        for (Puzzle.Palabra p : palabras) {
            boolean bien = true;
            for (int i = 0; i < p.texto.length(); i++)
                bien &= escrito[p.fila + (p.horizontal ? 0 : i)][p.col + (p.horizontal ? i : 0)] == p.texto.charAt(i);
            if (bien)
                for (int i = 0; i < p.texto.length(); i++)
                    correctas[p.fila + (p.horizontal ? 0 : i)][p.col + (p.horizontal ? i : 0)] = true;
            todo &= bien;
        }
        tablero.invalidate();
        if (todo) felicitar("Completaste el crucigrama.", this::crucigrama);
    }

    /** Cuadrícula de la sopa o del crucigrama. */
    private final class Tablero extends View {
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final boolean esSopa;

        Tablero(Context c, boolean esSopa) {
            super(c);
            this.esSopa = esSopa;
            p.setTypeface(Typeface.create(Typeface.SERIF, Typeface.BOLD));
        }

        @Override
        protected void onMeasure(int ancho, int alto) {
            int w = MeasureSpec.getSize(ancho);
            setMeasuredDimension(w, w);
        }

        @Override
        protected void onDraw(Canvas c) {
            float t = getWidth() / (float) N;
            List<int[]> marcadas = esSopa ? trazo() : Collections.<int[]>emptyList();
            for (int f = 0; f < N; f++)
                for (int k = 0; k < N; k++) {
                    int color = Ui.TARJETA;
                    char letra;
                    if (esSopa) {
                        letra = letras[f][k];
                        if (halladas[f][k]) color = VERDE;
                        for (int[] m : marcadas) if (m[0] == f && m[1] == k) color = Ui.ORO_OSCURO;
                    } else {
                        if (solucion[f][k] == 0) continue;
                        letra = escrito[f][k];
                        color = 0xFFF5EEDC;
                        if (contiene(activa, f, k)) color = 0xFFF2D488;
                        if (correctas[f][k]) color = 0xFFA8DDB8;
                        if (f == selF && k == selC) color = 0xFFE0A93A;
                    }
                    p.setColor(color);
                    c.drawRoundRect(k * t + 1.5f, f * t + 1.5f, (k + 1) * t - 1.5f, (f + 1) * t - 1.5f,
                            t * 0.18f, t * 0.18f, p);
                    if (letra != 0) {
                        p.setColor(esSopa ? Ui.CREMA : Ui.NOCHE);
                        p.setTextSize(t * 0.6f);
                        p.setTextAlign(Paint.Align.CENTER);
                        c.drawText(String.valueOf(letra), (k + 0.5f) * t, (f + 0.72f) * t, p);
                    }
                }
            if (!esSopa) {
                p.setColor(Ui.ROJO_NUMERO);
                p.setTextSize(t * 0.28f);
                p.setTextAlign(Paint.Align.LEFT);
                for (Puzzle.Palabra w : palabras)
                    c.drawText(String.valueOf(w.numero), w.col * t + 4, w.fila * t + t * 0.3f, p);
            }
        }

        @Override
        public boolean onTouchEvent(MotionEvent e) {
            float t = getWidth() / (float) N;
            int f = Math.max(0, Math.min(N - 1, (int) (e.getY() / t)));
            int c = Math.max(0, Math.min(N - 1, (int) (e.getX() / t)));
            if (!esSopa) {
                if (e.getAction() == MotionEvent.ACTION_UP) tocar(f, c);
                return true;
            }
            getParent().requestDisallowInterceptTouchEvent(true);
            if (e.getAction() == MotionEvent.ACTION_DOWN) {
                inicioF = finF = f;
                inicioC = finC = c;
            } else if (e.getAction() == MotionEvent.ACTION_MOVE) {
                finF = f;
                finC = c;
            } else if (e.getAction() == MotionEvent.ACTION_UP) {
                revisarTrazo();
            } else if (e.getAction() == MotionEvent.ACTION_CANCEL) {
                finF = -1;
            }
            invalidate();
            return true;
        }
    }

    // ---------- Pronunciación ----------

    private void pronunciacion() {
        LinearLayout v = pantalla("Pronunciación", "La sílaba en MAYÚSCULAS suena más fuerte");
        for (String[] n : Banco.NOMBRES) {
            LinearLayout c = Ui.columna(this);
            c.setPadding(dp(16), dp(14), dp(16), dp(14));
            c.setBackground(Ui.fondo(this, 16, Ui.TARJETA));
            c.addView(Ui.serif(this, n[0], 21, Ui.ORO));
            c.addView(Ui.texto(this, n[1], 15, Ui.CREMA));
            TextView r = Ui.texto(this, "", 13, Ui.GRIS);
            LinearLayout f = new LinearLayout(this);
            LinearLayout.LayoutParams a = Ui.margen(this, 0, -2, 0, 8, 6, 4), b = Ui.margen(this, 0, -2, 6, 8, 0, 4);
            a.weight = b.weight = 1;
            f.addView(boton("Escuchar", x -> {
                voz.setSpeechRate(0.7f);
                voz.speak(n[0], TextToSpeech.QUEUE_FLUSH, null, "n");
            }), a);
            f.addView(boton("Ahora tú", x -> repetir(n[0], r)), b);
            c.addView(f);
            c.addView(r);
            v.addView(c, Ui.margen(this, -1, -2, 0, 10, 0, 0));
        }
    }

    private void repetir(String nombre, TextView donde) {
        voz.stop();
        esperado = nombre;
        resultado = donde;
        Intent i = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
                .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                .putExtra(RecognizerIntent.EXTRA_LANGUAGE, "es-CO")
                .putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 5)
                .putExtra(RecognizerIntent.EXTRA_PROMPT, "Di: " + nombre);
        try {
            startActivityForResult(i, 7);
        } catch (ActivityNotFoundException e) {
            Toast.makeText(this, "Este celular no tiene reconocimiento de voz", Toast.LENGTH_LONG).show();
        }
    }

    @Override
    protected void onActivityResult(int pedido, int codigo, Intent datos) {
        super.onActivityResult(pedido, codigo, datos);
        if (pedido != 7 || codigo != RESULT_OK || datos == null) return;
        ArrayList<String> oido = datos.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS);
        if (oido == null || oido.isEmpty()) return;
        boolean bien = false;
        for (String o : oido) bien |= Puzzle.limpiar(o).equals(Puzzle.limpiar(esperado));
        resultado.setText(bien ? "✓ ¡Te entendí bien!" : "Escuché «" + oido.get(0) + "». Inténtalo otra vez.");
        resultado.setTextColor(bien ? 0xFF7FD39B : 0xFFFFA2A2);
    }

    // ---------- Enseñanzas ----------

    private void libros() {
        LinearLayout v = pantalla("Enseñanzas", "Una idea central de cada libro, resumida para recordar");
        for (Biblia.Libro l : biblia.libros) {
            LinearLayout c = Ui.columna(this);
            c.setPadding(dp(16), dp(12), dp(16), dp(12));
            c.setBackground(Ui.fondo(this, 16, Ui.TARJETA));
            c.addView(Ui.serif(this, l.nombre, 17, Ui.ORO));
            c.addView(Ui.texto(this, ensenanzas.optString(l.codigo), 15, Ui.CREMA));
            v.addView(c, Ui.margen(this, -1, -2, 0, 8, 0, 0));
        }
    }

    private void reto(int numero, int puntos) {
        Biblia.Libro bueno = biblia.libros.get(azar.nextInt(biblia.libros.size()));
        List<Biblia.Libro> opciones = new ArrayList<>();
        opciones.add(bueno);
        while (opciones.size() < 4) {
            Biblia.Libro l = biblia.libros.get(azar.nextInt(biblia.libros.size()));
            if (!opciones.contains(l)) opciones.add(l);
        }
        Collections.shuffle(opciones, azar);

        LinearLayout v = pantalla("¿Qué libro es?", "Pregunta " + numero + " de 10 · Puntos: " + puntos);
        TextView q = Ui.serif(this, "«" + ensenanzas.optString(bueno.codigo) + "»", 20, Ui.CREMA);
        q.setGravity(Gravity.CENTER);
        q.setPadding(dp(18), dp(24), dp(18), dp(24));
        q.setBackground(Ui.fondo(this, 20, Ui.TARJETA));
        v.addView(q, Ui.margen(this, -1, -2, 0, 14, 0, 8));
        List<TextView> botones = new ArrayList<>();
        final boolean[] listo = {false};
        for (Biblia.Libro l : opciones) {
            TextView b = Ui.boton(this, l.nombre, 17, Ui.CREMA, Ui.fondo(this, 18, Ui.TARJETA), null);
            botones.add(b);
            b.setOnClickListener(x -> {
                if (listo[0]) return;
                listo[0] = true;
                boolean acierto = l == bueno;
                if (!acierto) b.setBackground(Ui.fondo(this, 18, ROJO));
                botones.get(opciones.indexOf(bueno)).setBackground(Ui.fondo(this, 18, VERDE));
                int total = puntos + (acierto ? 1 : 0);
                View pantallaActual = v;
                pantallaActual.postDelayed(() -> {
                    if (!pantallaActual.isAttachedToWindow()) return;     // salió del reto
                    if (numero < 10) {
                        reto(numero + 1, total);
                        return;
                    }
                    if (total > getSharedPreferences("arca", MODE_PRIVATE).getInt("reto", 0))
                        getSharedPreferences("arca", MODE_PRIVATE).edit().putInt("reto", total).apply();
                    felicitar("Acertaste " + total + " de 10.", () -> reto(1, 0));
                }, 1100);
            });
            v.addView(b, Ui.margen(this, -1, -2, 0, 8, 0, 0));
        }
    }

    private int dp(int v) {
        return Ui.dp(this, v);
    }
}
