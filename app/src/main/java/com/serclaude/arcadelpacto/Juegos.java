package com.serclaude.arcadelpacto;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.os.Bundle;
import android.speech.RecognizerIntent;
import android.speech.tts.TextToSpeech;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.widget.Chronometer;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import java.util.Set;

/** Juegos bíblicos: sopa de letras, crucigrama, pronunciación y enseñanzas. */
public class Juegos extends Activity {
    private static final int VERDE = 0xFF2F8F5B, ROJO = 0xFF8C3540;
    private Random azar = new Random();
    private String juego;                       // juego y nivel en curso
    private int num;
    private int n = 11, nivel = 1;
    private static final String[] NIVELES = {"Fácil", "Normal", "Difícil"};
    private static final int[] COLORES = {0xAAE53935, 0xAA1E88E5, 0xAA43A047, 0xAAFB8C00, 0xAA8E24AA,
            0xAA00ACC1, 0xAAD81B60, 0xAA7CB342, 0xAA5E35B1, 0xAAF4511E};
    private final List<int[]> hechas = new ArrayList<>();
    private boolean[][] malas;
    private TextView progreso;
    private boolean enMenu = true;
    private Biblia biblia;
    private TextToSpeech voz;
    private JSONObject ensenanzas;
    private String esperado;
    private TextView resultado;

    // sopa
    private char[][] letras;
    private List<String> pendientes;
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
        else if (juego != null && num > 0) elegirNivel(juego);
        else menu();
    }

    // ---------- Menú y niveles ----------

    private static final String[][] JUEGOS = {
        {"sopa", "🔤", "Sopa de letras"}, {"cruci", "✏️", "Crucigrama"}, {"honda", "🎯", "La honda de David"},
        {"mana", "🧺", "Lluvia de maná"}, {"trivia", "🏆", "Trivia bíblica"}, {"pintar", "🎨", "Pintar"},
        {"ahorcado", "🪢", "Ahorcado"}, {"memo", "🃏", "Memorama"}, {"orden", "📚", "Ordena los libros"},
        {"verso", "📝", "Completa el versículo"}, {"reto", "❓", "¿Qué libro es?"},
    };
    private static final int[] TONOS = {0xFF27506B, 0xFF5B2F6E, 0xFF8A3B22, 0xFF8A6A1F, 0xFF1F6F78,
            0xFFB4532A, 0xFF37474F, 0xFF2F5E47, 0xFF6D5A1E, 0xFF6D3B5E, 0xFF7A2E35};

    private int total(String j) {
        switch (j) {
            case "pintar": return 66;
            case "verso": return Banco.CLAVES.length;
            case "orden": return biblia.libros.size() - 5;
            case "ahorcado": return Banco.CRUCIGRAMA.length;
            default: return 60;
        }
    }

    private int hechos(String j) {
        return getSharedPreferences("arca", MODE_PRIVATE).getInt("n_" + j, 0);
    }

    private void menu() {
        LinearLayout v = pantalla("Juegos bíblicos", "Más de 600 niveles para aprender jugando");
        enMenu = true;
        juego = null;
        num = 0;
        LinearLayout f = null;
        int casillas = JUEGOS.length + 2;
        for (int i = 0; i < casillas; i++) {
            if (i % 2 == 0) {
                f = new LinearLayout(this);
                v.addView(f);
            }
            String icono, nombre, detalle;
            int color;
            Runnable accion;
            if (i < JUEGOS.length) {
                String id = JUEGOS[i][0];
                icono = JUEGOS[i][1];
                nombre = JUEGOS[i][2];
                detalle = id.equals("pintar") ? total(id) + " dibujos" : hechos(id) + " / " + total(id);
                color = TONOS[i];
                accion = () -> elegirNivel(id);
            } else {
                boolean voces = i == JUEGOS.length;
                icono = voces ? "🗣️" : "💡";
                nombre = voces ? "Pronunciación" : "Enseñanzas";
                detalle = voces ? Banco.NOMBRES.length + " nombres" : "73 libros";
                color = voces ? 0xFF2F5E47 : 0xFF6B4A1E;
                accion = voces ? this::pronunciacion : this::libros;
            }
            LinearLayout c = Ui.columna(this);
            c.setGravity(Gravity.CENTER);
            c.setPadding(dp(8), dp(14), dp(8), dp(14));
            c.setBackground(Ui.pulsable(Ui.fondo(this, 22, color, Ui.TARJETA)));
            for (String[] t : new String[][]{{icono, "34"}, {nombre, "15"}, {detalle, "12"}}) {
                TextView x = Ui.serif(this, t[0], Float.parseFloat(t[1]), t[1].equals("12") ? Ui.ORO : Ui.CREMA);
                x.setGravity(Gravity.CENTER);
                c.addView(x);
            }
            c.setOnClickListener(x -> accion.run());
            LinearLayout.LayoutParams p = Ui.margen(this, 0, -1, 5, 10, 5, 0);
            p.weight = 1;
            f.addView(c, p);
            c.setAlpha(0);
            c.setScaleX(0.7f);
            c.setScaleY(0.7f);
            c.animate().alpha(1).scaleX(1).scaleY(1).setStartDelay(i * 40L).setDuration(280);
        }
        if (casillas % 2 == 1) f.addView(new View(this), new LinearLayout.LayoutParams(0, 1, 1));
    }

    private void elegirNivel(String id) {
        int n0 = 0;
        while (!JUEGOS[n0][0].equals(id)) n0++;
        boolean libre = id.equals("pintar");
        int avance = hechos(id), cuantos = total(id);
        LinearLayout v = pantalla(JUEGOS[n0][2], libre ? "Elige un dibujo"
                : "Completados " + avance + " de " + cuantos + ". Gana un nivel para abrir el siguiente.");
        juego = id;
        num = 0;
        JSONArray dibujos = libre ? dibujos() : null;
        int porFila = libre ? 2 : 5;
        LinearLayout f = null;
        for (int i = 1; i <= cuantos; i++) {
            if ((i - 1) % porFila == 0) {
                f = new LinearLayout(this);
                v.addView(f);
            }
            int k = i;
            boolean abierto = libre || i <= avance + 1;
            String texto = libre ? dibujos.optJSONArray(i - 1).optString(0)
                    : abierto ? String.valueOf(i) : "🔒";
            int fondo = !libre && i <= avance ? VERDE : !libre && i == avance + 1 ? Ui.ORO_OSCURO : Ui.TARJETA;
            TextView t = Ui.boton(this, texto, libre ? 13 : 17, Ui.CREMA, Ui.fondo(this, 14, fondo),
                    abierto ? x -> jugar(id, k) : null);
            LinearLayout.LayoutParams p = Ui.margen(this, 0, -1, 4, 8, 4, 0);
            p.weight = 1;
            t.setMinHeight(dp(56));
            f.addView(t, p);
        }
        for (int i = cuantos % porFila; i != 0 && i < porFila; i++)
            f.addView(new View(this), Ui.margen(this, 0, 1, 4, 0, 4, 0));
        for (int i = 0; i < f.getChildCount(); i++)
            ((LinearLayout.LayoutParams) f.getChildAt(i).getLayoutParams()).weight = 1;
    }

    /** El mismo nivel siempre arma el mismo reto. */
    private void jugar(String id, int k) {
        if (k > total(id)) {
            elegirNivel(id);
            return;
        }
        juego = id;
        num = k;
        azar = new Random(id.hashCode() * 1000L + k);
        switch (id) {
            case "sopa":
                nivel = Math.min(2, (k - 1) / 20);
                sopaDe(Banco.TEMAS[(k - 1) % Banco.TEMAS.length]);
                break;
            case "cruci":
                nivel = Math.min(2, (k - 1) / 20);
                crucigrama();
                break;
            case "honda": accion(new Arcade.Honda(this, k, this::resultadoArcade),
                    "Arrastra la piedra hacia abajo y suelta. Dale a Goliat en la cabeza."); break;
            case "mana": accion(new Arcade.Mana(this, k, this::resultadoArcade),
                    "Mueve la canasta: recoge el maná y esquiva las piedras."); break;
            case "trivia": trivia(1, 0); break;
            case "pintar": pintar(k - 1); break;
            case "ahorcado": ahorcado(); break;
            case "memo": memorama(); break;
            case "orden": ordenar(); break;
            case "verso": completar(); break;
            default: reto(1, 0);
        }
    }

    private void accion(Arcade campo, String ayuda) {
        LinearLayout v = pantalla("Nivel " + num, ayuda);
        int altura = Math.max(dp(380), getResources().getDisplayMetrics().heightPixels - dp(210));
        v.addView(campo, Ui.margen(this, -1, altura, 0, 10, 0, 0));
    }

    private void resultadoArcade(boolean gano) {
        if (gano) felicitar("Superaste el nivel " + num + ".", null);
        else perdiste("Vuelve a intentarlo.");
    }

    private void perdiste(String mensaje) {
        String id = juego;
        int k = num;
        new AlertDialog.Builder(this).setTitle("Casi").setMessage(mensaje).setCancelable(false)
                .setPositiveButton("Reintentar", (d, w) -> jugar(id, k))
                .setNegativeButton("Niveles", (d, w) -> elegirNivel(id)).show();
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

    private void felicitar(String mensaje, Runnable sinUso) {
        String id = juego;
        int k = num;
        if (k > hechos(id)) getSharedPreferences("arca", MODE_PRIVATE).edit().putInt("n_" + id, k).apply();
        FrameLayout raiz = findViewById(android.R.id.content);
        Arcade.Confeti fiesta = new Arcade.Confeti(this);
        raiz.addView(fiesta);
        fiesta.postDelayed(() -> raiz.removeView(fiesta), 2800);
        new AlertDialog.Builder(this).setTitle("✨ ¡Nivel " + k + " superado! ✨").setMessage(mensaje).setCancelable(false)
                .setPositiveButton("Siguiente", (d, w) -> jugar(id, k + 1))
                .setNegativeButton("Niveles", (d, w) -> elegirNivel(id)).show();
    }

    // ---------- Sopa de letras ----------

    private void sopaDe(String[] elegido) {
        tema = elegido;
        n = new int[]{9, 11, 13}[nivel];
        List<String> todas = new ArrayList<>(Arrays.asList(tema).subList(1, tema.length));
        Collections.shuffle(todas, azar);
        pendientes = new ArrayList<>();
        for (String p : todas)
            if (p.length() <= n && pendientes.size() < new int[]{6, 8, 10}[nivel]) pendientes.add(p);
        String[] jugadas = pendientes.toArray(new String[0]);
        letras = Puzzle.sopa(pendientes, n, azar, new int[]{2, 4, 8}[nivel]);
        hechas.clear();
        finF = -1;

        LinearLayout v = pantalla("Sopa · nivel " + num, tema[0] + " · desliza el dedo sobre la palabra");
        Chronometer reloj = new Chronometer(this);
        reloj.setTextColor(Ui.ORO);
        reloj.setTextSize(18);
        reloj.setGravity(Gravity.CENTER);
        reloj.start();
        v.addView(reloj, Ui.margen(this, -1, -2, 0, 8, 0, 0));
        tablero = new Tablero(this, true);
        v.addView(tablero, Ui.margen(this, -1, -2, 0, 8, 0, 12));
        lista = Ui.texto(this, "", 17, Ui.CREMA);
        lista.setGravity(Gravity.CENTER);
        lista.setLineSpacing(0, 1.3f);
        lista.setTag(jugadas);
        v.addView(lista);
        v.addView(boton("Pista", x -> pistaSopa()), Ui.margen(this, -1, -2, 0, 14, 0, 0));
        listar();
    }

    private void listar() {
        String[] jugadas = (String[]) lista.getTag();
        StringBuilder t = new StringBuilder();
        for (String p : jugadas)
            t.append(pendientes.contains(p) ? p : "✓ " + p.toLowerCase()).append("   ");
        lista.setText(t);
    }

    /** Dice dónde empieza una de las palabras que faltan. */
    private void pistaSopa() {
        if (pendientes.isEmpty()) return;
        String p = pendientes.get(azar.nextInt(pendientes.size()));
        int[][] d = {{0, 1}, {1, 0}, {1, 1}, {-1, 1}, {0, -1}, {-1, 0}, {-1, -1}, {1, -1}};
        for (int f = 0; f < n; f++)
            for (int c = 0; c < n; c++)
                for (int[] k : d) {
                    int i = 0;
                    for (; i < p.length(); i++) {
                        int y = f + k[0] * i, x = c + k[1] * i;
                        if (y < 0 || x < 0 || y >= n || x >= n || letras[y][x] != p.charAt(i)) break;
                    }
                    if (i == p.length()) {
                        inicioF = finF = f;
                        inicioC = finC = c;
                        tablero.invalidate();
                        Toast.makeText(this, p + " empieza en la casilla marcada", Toast.LENGTH_SHORT).show();
                        return;
                    }
                }
    }

    /** Celdas entre el inicio y el fin, si forman una línea recta. */
    private List<int[]> trazo() {
        List<int[]> l = new ArrayList<>();
        if (finF < 0) return l;
        int df = finF - inicioF, dc = finC - inicioC;
        if (df != 0 && dc != 0 && Math.abs(df) != Math.abs(dc)) return l;
        int largo = Math.max(Math.abs(df), Math.abs(dc));
        for (int i = 0; i <= largo; i++)
            l.add(new int[]{inicioF + Integer.signum(df) * i, inicioC + Integer.signum(dc) * i});
        return l;
    }

    private void revisarTrazo() {
        StringBuilder a = new StringBuilder();
        for (int[] c : trazo()) a.append(letras[c[0]][c[1]]);
        String p = a.toString(), r = a.reverse().toString();
        String hallada = pendientes.contains(p) ? p : pendientes.contains(r) ? r : null;
        if (hallada != null) {
            hechas.add(new int[]{inicioF, inicioC, finF, finC});
            pendientes.remove(hallada);
            listar();
            if (pendientes.isEmpty()) felicitar("Encontraste todas las palabras de " + tema[0] + ".", null);
        }
        finF = -1;
    }

    // ---------- Crucigrama ----------

    private void crucigrama() {
        n = nivel == 2 ? 13 : 11;
        palabras = Puzzle.crucigrama(Arrays.asList(Banco.CRUCIGRAMA), n, n, new int[]{6, 9, 13}[nivel], azar);
        malas = new boolean[n][n];
        solucion = new char[n][n];
        escrito = new char[n][n];
        correctas = new boolean[n][n];
        for (Puzzle.Palabra p : palabras)
            for (int i = 0; i < p.texto.length(); i++)
                solucion[p.fila + (p.horizontal ? 0 : i)][p.col + (p.horizontal ? i : 0)] = p.texto.charAt(i);

        LinearLayout v = pantalla("Crucigrama · nivel " + num, "Toca una casilla y escribe. Tócala otra vez para cambiar de dirección.");
        progreso = Ui.texto(this, "Palabras: 0 de " + palabras.size(), 14, Ui.ORO);
        progreso.setGravity(Gravity.CENTER);
        v.addView(progreso, Ui.margen(this, -1, -2, 0, 8, 0, 0));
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
        LinearLayout ayudas = new LinearLayout(this);
        LinearLayout.LayoutParams a1 = Ui.margen(this, 0, -2, 0, 14, 5, 0), a2 = Ui.margen(this, 0, -2, 5, 14, 0, 0);
        a1.weight = a2.weight = 1;
        ayudas.addView(boton("Revisar", x -> {
            for (int f = 0; f < n; f++)
                for (int c = 0; c < n; c++) malas[f][c] = escrito[f][c] != 0 && escrito[f][c] != solucion[f][c];
            tablero.invalidate();
        }), a1);
        ayudas.addView(boton("Dame una letra", x -> {
            if (correctas[selF][selC]) return;
            teclear(solucion[selF][selC]);
        }), a2);
        v.addView(ayudas);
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
            malas[selF][selC] = false;
        } else {
            if (!correctas[selF][selC]) escrito[selF][selC] = t;
            malas[selF][selC] = false;
            if (contiene(activa, selF + df, selC + dc)) {
                selF += df;
                selC += dc;
            }
        }
        boolean todo = true;
        int listas = 0;
        for (Puzzle.Palabra p : palabras) {
            boolean bien = true;
            for (int i = 0; i < p.texto.length(); i++)
                bien &= escrito[p.fila + (p.horizontal ? 0 : i)][p.col + (p.horizontal ? i : 0)] == p.texto.charAt(i);
            if (bien)
                for (int i = 0; i < p.texto.length(); i++)
                    correctas[p.fila + (p.horizontal ? 0 : i)][p.col + (p.horizontal ? i : 0)] = true;
            todo &= bien;
            if (bien) listas++;
        }
        progreso.setText("Palabras: " + listas + " de " + palabras.size());
        tablero.invalidate();
        if (todo) felicitar("Completaste el crucigrama.", null);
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
            float t = getWidth() / (float) n;
            List<int[]> marcadas = esSopa ? trazo() : Collections.<int[]>emptyList();
            for (int f = 0; f < n; f++)
                for (int k = 0; k < n; k++) {
                    int color = Ui.TARJETA;
                    char letra;
                    if (esSopa) {
                        letra = letras[f][k];
                        for (int[] m : marcadas) if (m[0] == f && m[1] == k) color = Ui.ORO_OSCURO;
                    } else {
                        if (solucion[f][k] == 0) continue;
                        letra = escrito[f][k];
                        color = 0xFFF5EEDC;
                        if (contiene(activa, f, k)) color = 0xFFF2D488;
                        if (correctas[f][k]) color = 0xFFA8DDB8;
                        if (malas[f][k]) color = 0xFFF2A0A0;
                        if (f == selF && k == selC) color = 0xFFE0A93A;
                    }
                    p.setColor(color);
                    c.drawRoundRect(k * t + 1.5f, f * t + 1.5f, (k + 1) * t - 1.5f, (f + 1) * t - 1.5f,
                            t * 0.18f, t * 0.18f, p);
                    if (letra != 0 && !esSopa) letra(c, letra, f, k, t, Ui.NOCHE);
                }
            if (esSopa) {
                p.setStrokeCap(Paint.Cap.ROUND);              // una franja de color por palabra
                p.setStrokeWidth(t * 0.72f);
                for (int i = 0; i < hechas.size(); i++) {
                    int[] h = hechas.get(i);
                    p.setColor(COLORES[i % COLORES.length]);
                    c.drawLine((h[1] + 0.5f) * t, (h[0] + 0.5f) * t, (h[3] + 0.5f) * t, (h[2] + 0.5f) * t, p);
                }
                for (int f = 0; f < n; f++)
                    for (int k = 0; k < n; k++) letra(c, letras[f][k], f, k, t, Ui.CREMA);
            }
            if (!esSopa) {
                p.setColor(Ui.ROJO_NUMERO);
                p.setTextSize(t * 0.28f);
                p.setTextAlign(Paint.Align.LEFT);
                for (Puzzle.Palabra w : palabras)
                    c.drawText(String.valueOf(w.numero), w.col * t + 4, w.fila * t + t * 0.3f, p);
            }
        }

        private void letra(Canvas c, char letra, int f, int k, float t, int color) {
            p.setColor(color);
            p.setTextSize(t * 0.6f);
            p.setTextAlign(Paint.Align.CENTER);
            c.drawText(String.valueOf(letra), (k + 0.5f) * t, (f + 0.72f) * t, p);
        }

        @Override
        public boolean onTouchEvent(MotionEvent e) {
            float t = getWidth() / (float) n;
            int f = Math.max(0, Math.min(n - 1, (int) (e.getY() / t)));
            int c = Math.max(0, Math.min(n - 1, (int) (e.getX() / t)));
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
        juego = null;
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

    private static final String[][] GRUPOS = {
        {"Gen", "La Ley", "¿Qué promesa de Dios necesitas recordar hoy?"},
        {"Josh", "Libros históricos", "¿En qué decisión de hoy puedes ser fiel?"},
        {"Job", "Poesía y sabiduría", "¿Qué le quieres decir hoy a Dios con tus palabras?"},
        {"Isa", "Profetas", "¿Qué debes cambiar para vivir con más justicia?"},
        {"1Macc", "Macabeos", "¿Qué te da valor cuando todo parece en contra?"},
        {"Matt", "Evangelios", "¿Qué haría Jesús en tu lugar hoy?"},
        {"Acts", "La Iglesia naciente", "¿Con quién puedes compartir tu fe con el ejemplo?"},
        {"Rom", "Cartas de san Pablo", "¿A quién puedes animar o perdonar esta semana?"},
        {"Heb", "Otras cartas", "¿Qué obra buena puedes hacer hoy?"},
        {"Rev", "Apocalipsis", "¿Qué esperanza te sostiene?"},
    };

    private Set<String> leidas() {
        return new HashSet<>(getSharedPreferences("arca", MODE_PRIVATE).getStringSet("leidas", new HashSet<>()));
    }

    private void libros() {
        juego = null;
        Set<String> vistas = leidas();
        LinearLayout v = pantalla("Enseñanzas", "Toca un libro. Llevas " + vistas.size() + " de 73.");
        ProgressBar barra = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        barra.setMax(73);
        barra.setProgress(vistas.size());
        barra.setProgressTintList(ColorStateList.valueOf(Ui.ORO));
        v.addView(barra, Ui.margen(this, -1, -2, 0, 8, 0, 0));
        for (int i = 0; i < biblia.libros.size(); i++) {
            Biblia.Libro l = biblia.libros.get(i);
            int k = i;
            for (String[] g : GRUPOS)
                if (g[0].equals(l.codigo))
                    v.addView(Ui.serif(this, g[1], 20, Ui.ORO), Ui.margen(this, -1, -2, 4, 18, 0, 2));
            TextView t = Ui.boton(this, (vistas.contains(l.codigo) ? "✓  " : "") + l.nombre, 16, Ui.CREMA,
                    Ui.fondo(this, 14, Ui.TARJETA), x -> detalle(k));
            v.addView(t, Ui.margen(this, -1, -2, 0, 6, 0, 0));
        }
    }

    private String versiculo(String referencia) {
        String[] r = referencia.split(" ");
        JSONArray a = biblia.capitulo(r[0], Integer.parseInt(r[1]));
        for (int i = 0; i < a.length(); i++) {
            JSONArray x = a.optJSONArray(i);
            if (x.optInt(0) == Integer.parseInt(r[2])) return x.optString(1);
        }
        return "";
    }

    private void detalle(int i) {
        Biblia.Libro l = biblia.libros.get(i);
        String pregunta = GRUPOS[0][2], clave = Banco.CLAVES[0];
        for (int k = 0, g = 0; k <= i; k++)
            if (g < GRUPOS.length && GRUPOS[g][0].equals(biblia.libros.get(k).codigo)) pregunta = GRUPOS[g++][2];
        for (String c : Banco.CLAVES) if (c.startsWith(l.codigo + " ")) clave = c;
        String[] r = clave.split(" ");
        String texto = versiculo(clave), idea = ensenanzas.optString(l.codigo);

        Set<String> vistas = leidas();
        vistas.add(l.codigo);
        getSharedPreferences("arca", MODE_PRIVATE).edit().putStringSet("leidas", vistas).apply();

        LinearLayout v = pantalla(l.nombre, "Libro " + (i + 1) + " de 73");
        tarjeta(v, "LA ENSEÑANZA", idea);
        if (!texto.isEmpty()) tarjeta(v, "VERSÍCULO · " + l.nombre + " " + r[1] + "," + r[2], "«" + texto + "»");
        tarjeta(v, "PARA PENSAR HOY", pregunta);
        String dicho = l.nombre + ". " + idea + " " + texto + ". " + pregunta;
        v.addView(boton("▶  Escuchar", x -> {
            voz.setSpeechRate(0.95f);
            voz.speak(dicho, TextToSpeech.QUEUE_FLUSH, null, "e");
        }), Ui.margen(this, -1, -2, 0, 16, 0, 0));
        v.addView(boton("Leer el libro", x -> startActivity(new Intent(this, MainActivity.class)
                .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP)
                .putExtra("libro", l.codigo))), Ui.margen(this, -1, -2, 0, 10, 0, 0));
        v.addView(boton("Siguiente libro ›", x -> detalle((i + 1) % biblia.libros.size())),
                Ui.margen(this, -1, -2, 0, 10, 0, 0));
    }

    private void tarjeta(LinearLayout v, String rotulo, String cuerpo) {
        LinearLayout c = Ui.columna(this);
        c.setPadding(dp(18), dp(16), dp(18), dp(16));
        c.setBackground(Ui.fondo(this, 18, Ui.TARJETA));
        TextView t = Ui.texto(this, rotulo, 12, Ui.ORO);
        t.setLetterSpacing(0.15f);
        c.addView(t);
        TextView b = Ui.texto(this, cuerpo, 18, Ui.CREMA);
        b.setTypeface(Typeface.SERIF);
        b.setPadding(0, dp(6), 0, 0);
        c.addView(b);
        v.addView(c, Ui.margen(this, -1, -2, 0, 12, 0, 0));
    }

    // ---------- Pintar ----------

    private JSONArray dibujos() {
        try {
            return new JSONArray(leer("dibujos.json"));
        } catch (JSONException e) {
            throw new IllegalStateException(e);
        }
    }

    private void pintar(int cual) {
        JSONArray dibujo = dibujos().optJSONArray(cual);
        LinearLayout v = pantalla(dibujo.optString(0), "Elige un color y toca una zona del dibujo");
        Pintar hoja = new Pintar(this);
        hoja.dibujar(dibujo.optJSONArray(1));
        v.addView(hoja, Ui.margen(this, -1, -2, 0, 10, 0, 0));

        int[] colores = {0xFFE53935, 0xFFFB8C00, 0xFFFDD835, 0xFF43A047, 0xFF81D4FA, 0xFF1E88E5, 0xFF8E24AA,
                0xFFF48FB1, 0xFF8D6E63, 0xFFD4A52F, 0xFFBDBDBD, 0xFFFFFFFF};
        List<View> muestras = new ArrayList<>();
        LinearLayout fila = null;
        for (int i = 0; i < colores.length; i++) {
            if (i % 6 == 0) {
                fila = new LinearLayout(this);
                fila.setGravity(Gravity.CENTER);
                v.addView(fila, Ui.margen(this, -1, -2, 0, 8, 0, 0));
            }
            int col = colores[i];
            View m = new View(this);
            m.setBackground(Ui.fondo(this, 30, col));
            m.setContentDescription("Color " + (i + 1));
            muestras.add(m);
            m.setOnClickListener(x -> {
                hoja.color = col;
                for (View o : muestras) o.animate().scaleX(o == x ? 1.25f : 1).scaleY(o == x ? 1.25f : 1);
            });
            fila.addView(m, Ui.margen(this, dp(40), dp(40), 6, 0, 6, 0));
        }
        TextView modo = boton("Modo: rellenar", null);
        modo.setOnClickListener(x -> {
            hoja.aMano = !hoja.aMano;
            modo.setText(hoja.aMano ? "Modo: pincel" : "Modo: rellenar");
        });
        v.addView(modo, Ui.margen(this, -1, -2, 0, 14, 0, 0));
        v.addView(boton("Deshacer", x -> hoja.deshacer()), Ui.margen(this, -1, -2, 0, 10, 0, 0));
        v.addView(boton("Guardar en la galería", x -> Toast.makeText(this,
                hoja.guardar() ? "Guardado en Imágenes/ArcaDelPacto" : "No se pudo guardar", Toast.LENGTH_LONG)
                .show()), Ui.margen(this, -1, -2, 0, 10, 0, 0));
    }

    // ---------- Ahorcado ----------

    private void ahorcado() {
        String[] par = Banco.CRUCIGRAMA[num - 1];
        String palabra = Puzzle.limpiar(par[0]);
        Set<Character> usadas = new HashSet<>();
        int[] fallos = {0};
        LinearLayout v = pantalla("Ahorcado · nivel " + num, "Tienes 6 oportunidades");
        Ahorcado figura = new Ahorcado(this);
        v.addView(figura, new LinearLayout.LayoutParams(-1, dp(190)));
        TextView ayuda = Ui.texto(this, "Pista: " + par[1], 16, Ui.CREMA);
        ayuda.setGravity(Gravity.CENTER);
        v.addView(ayuda);
        TextView oculta = Ui.serif(this, "", 30, Ui.ORO);
        oculta.setGravity(Gravity.CENTER);
        oculta.setText(tapada(palabra, usadas));
        v.addView(oculta, Ui.margen(this, -1, -2, 0, 14, 0, 14));
        boolean[] fin = {false};
        for (String teclas : new String[]{"ABCDEFG", "HIJKLMN", "ÑOPQRST", "UVWXYZ"}) {
            LinearLayout f = new LinearLayout(this);
            for (char c : teclas.toCharArray()) {
                TextView t = Ui.boton(this, String.valueOf(c), 18, Ui.CREMA, Ui.fondo(this, 10, Ui.TARJETA), null);
                t.setPadding(0, dp(11), 0, dp(11));
                t.setOnClickListener(x -> {
                    if (fin[0] || !usadas.add(c)) return;
                    boolean esta = palabra.indexOf(c) >= 0;
                    t.setBackground(Ui.fondo(this, 10, esta ? VERDE : ROJO));
                    if (!esta) figura.fallos(++fallos[0]);
                    oculta.setText(tapada(palabra, usadas));
                    boolean gano = oculta.getText().toString().indexOf('_') < 0;
                    if (!gano && fallos[0] < 6) return;
                    fin[0] = true;
                    if (gano) felicitar("La palabra era " + par[0] + ".", null);
                    else perdiste("La palabra era " + par[0] + ".");
                });
                LinearLayout.LayoutParams lp = Ui.margen(this, 0, -2, 3, 3, 3, 3);
                lp.weight = 1;
                f.addView(t, lp);
            }
            v.addView(f);
        }
    }

    private static String tapada(String palabra, Set<Character> usadas) {
        StringBuilder s = new StringBuilder();
        for (char c : palabra.toCharArray()) s.append(usadas.contains(c) ? c : '_').append(' ');
        return s.toString().trim();
    }

    private static final class Ahorcado extends View {
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private int fallos;

        Ahorcado(Context c) {
            super(c);
        }

        void fallos(int n) {
            fallos = n;
            invalidate();
        }

        @Override
        protected void onDraw(Canvas c) {
            float u = getHeight() / 200f;
            c.translate(getWidth() / 2f - 100 * u, 0);
            c.scale(u, u);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeCap(Paint.Cap.ROUND);
            p.setStrokeWidth(7);
            p.setColor(0xFFA8743A);
            c.drawLine(20, 190, 110, 190, p);
            c.drawLine(50, 190, 50, 12, p);
            c.drawLine(50, 12, 135, 12, p);
            c.drawLine(135, 12, 135, 34, p);
            p.setColor(Ui.CREMA);
            p.setStrokeWidth(5);
            if (fallos > 0) c.drawCircle(135, 52, 18, p);
            if (fallos > 1) c.drawLine(135, 70, 135, 125, p);
            if (fallos > 2) c.drawLine(135, 82, 110, 105, p);
            if (fallos > 3) c.drawLine(135, 82, 160, 105, p);
            if (fallos > 4) c.drawLine(135, 125, 115, 165, p);
            if (fallos > 5) c.drawLine(135, 125, 155, 165, p);
        }
    }

    // ---------- Memorama ----------

    private void memorama() {
        List<String[]> todas = new ArrayList<>(Arrays.asList(Banco.PAREJAS));
        Collections.shuffle(todas, azar);
        List<String[]> cartas = new ArrayList<>();               // texto y número de pareja
        int pares = num <= 20 ? 6 : 8;
        for (int i = 0; i < pares; i++) {
            cartas.add(new String[]{todas.get(i)[0], "" + i});
            cartas.add(new String[]{todas.get(i)[1], "" + i});
        }
        Collections.shuffle(cartas, azar);
        LinearLayout v = pantalla("Memorama · nivel " + num, "Une cada personaje con lo que le corresponde");
        TextView cuenta = Ui.texto(this, "Intentos: 0", 16, Ui.ORO);
        cuenta.setGravity(Gravity.CENTER);
        v.addView(cuenta, Ui.margen(this, -1, -2, 0, 8, 0, 4));
        TextView[] abierta = {null};
        int[] datos = {0, 0, 0};                                // intentos, parejas, ocupado
        LinearLayout f = null;
        for (int i = 0; i < cartas.size(); i++) {
            if (i % 4 == 0) {
                f = new LinearLayout(this);
                v.addView(f);
            }
            String[] carta = cartas.get(i);
            TextView t = Ui.boton(this, "✦", 22, Ui.ORO, Ui.fondo(this, 14, 0xFF27506B, Ui.TARJETA), null);
            t.setPadding(dp(3), dp(3), dp(3), dp(3));
            t.setTag(carta[1]);
            t.setOnClickListener(x -> {
                if (datos[2] == 1 || x == abierta[0] || !t.getText().toString().equals("✦")) return;
                voltear(t, carta[0], 0xFFF5EEDC, Ui.NOCHE, 13);
                if (abierta[0] == null) {
                    abierta[0] = t;
                    return;
                }
                TextView otra = abierta[0];
                abierta[0] = null;
                cuenta.setText("Intentos: " + ++datos[0]);
                datos[2] = 1;
                boolean pareja = otra.getTag().equals(t.getTag());
                t.postDelayed(() -> {
                    datos[2] = 0;
                    if (!pareja) {
                        voltear(t, "✦", Ui.TARJETA, Ui.ORO, 22);
                        voltear(otra, "✦", Ui.TARJETA, Ui.ORO, 22);
                        return;
                    }
                    t.setBackground(Ui.fondo(this, 14, 0xFFA8DDB8));
                    otra.setBackground(Ui.fondo(this, 14, 0xFFA8DDB8));
                    if (++datos[1] == pares && t.isAttachedToWindow())
                        felicitar("Lo lograste en " + datos[0] + " intentos.", null);
                }, pareja ? 450 : 1000);
            });
            LinearLayout.LayoutParams lp = Ui.margen(this, 0, dp(92), 3, 3, 3, 3);
            lp.weight = 1;
            f.addView(t, lp);
        }
    }

    private void voltear(TextView t, String texto, int fondo, int color, float tam) {
        t.animate().scaleX(0).setDuration(110).withEndAction(() -> {
            t.setText(texto);
            t.setTextColor(color);
            t.setTextSize(tam);
            t.setBackground(Ui.fondo(this, 14, fondo));
            t.animate().scaleX(1).setDuration(110);
        });
    }

    // ---------- Ordena los libros ----------

    private void ordenar() {
        int largo = 6, desde = num - 1;
        List<Biblia.Libro> orden = biblia.libros.subList(desde, desde + largo);
        List<Biblia.Libro> mezcla = new ArrayList<>(orden);
        Collections.shuffle(mezcla, azar);
        LinearLayout v = pantalla("Ordena · nivel " + num, "Tócalos en el orden en que aparecen en la Biblia");
        int[] sigue = {0, 0};                                   // siguiente, errores
        for (Biblia.Libro l : mezcla) {
            TextView t = Ui.boton(this, l.nombre, 18, Ui.CREMA, Ui.fondo(this, 18, Ui.TARJETA), null);
            t.setOnClickListener(x -> {
                if (sigue[0] >= largo || orden.indexOf(l) < sigue[0]) return;
                if (orden.get(sigue[0]) != l) {
                    sigue[1]++;
                    t.animate().translationX(dp(14)).setDuration(60)
                            .withEndAction(() -> t.animate().translationX(0).setDuration(120));
                    return;
                }
                t.setText(++sigue[0] + ".  " + l.nombre);
                t.setBackground(Ui.fondo(this, 18, VERDE));
                if (sigue[0] == largo) felicitar("Orden completo con " + sigue[1] + " errores.", null);
            });
            v.addView(t, Ui.margen(this, -1, -2, 0, 10, 0, 0));
        }
    }

    // ---------- Completa el versículo ----------

    private static String sola(String palabra) {
        return palabra.replaceAll("^\\P{L}+|\\P{L}+$", "");
    }

    /** Palabras largas y bien escritas del versículo, sin contar la primera. */
    private static List<String> buenas(String texto) {
        List<String> l = new ArrayList<>();
        String[] p = texto.split("\\s+");
        for (int i = 1; i < p.length; i++)
            if (sola(p[i]).length() >= 5 && sola(p[i]).matches("\\p{L}+")) l.add(sola(p[i]));
        return l;
    }

    private void completar() {
        String clave, texto;
        List<String> posibles;
        int donde = num - 1;
        do {                                            // si un versículo no sirve, usa el siguiente
            clave = Banco.CLAVES[donde++ % Banco.CLAVES.length];
            texto = versiculo(clave);
            posibles = buenas(texto);
        } while (posibles.isEmpty());
        String falta = posibles.get(azar.nextInt(posibles.size()));
        List<String> opciones = new ArrayList<>();
        opciones.add(falta);
        for (int i = 0; i < 300 && opciones.size() < 4; i++) {
            List<String> otras = buenas(versiculo(Banco.CLAVES[azar.nextInt(Banco.CLAVES.length)]));
            if (otras.isEmpty()) continue;
            String o = otras.get(azar.nextInt(otras.size()));
            if (!opciones.contains(o)) opciones.add(o);
        }
        Collections.shuffle(opciones, azar);
        String[] r = clave.split(" ");
        LinearLayout v = pantalla("Nivel " + num + " · completa", biblia.libro(r[0]).nombre + " " + r[1] + "," + r[2]);
        TextView q = Ui.serif(this, texto.replaceFirst(java.util.regex.Pattern.quote(falta), "______"), 20, Ui.CREMA);
        q.setGravity(Gravity.CENTER);
        q.setPadding(dp(18), dp(24), dp(18), dp(24));
        q.setBackground(Ui.fondo(this, 20, Ui.TARJETA));
        v.addView(q, Ui.margen(this, -1, -2, 0, 14, 0, 8));
        String completo = texto;
        for (String o : opciones) {
            TextView t = Ui.boton(this, o, 17, Ui.CREMA, Ui.fondo(this, 18, Ui.TARJETA), null);
            t.setOnClickListener(x -> {
                boolean bien = o.equals(falta);
                t.setBackground(Ui.fondo(this, 18, bien ? VERDE : ROJO));
                if (bien) {
                    q.setText(completo);
                    q.postDelayed(() -> {
                        if (q.isAttachedToWindow()) felicitar("Versículo completo.", null);
                    }, 1600);
                }
            });
            v.addView(t, Ui.margen(this, -1, -2, 0, 8, 0, 0));
        }
    }

    private String leer(String nombre) {
        try (InputStream in = getAssets().open(nombre)) {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buffer = new byte[8192];
            int k;
            while ((k = in.read(buffer)) > 0) out.write(buffer, 0, k);
            return new String(out.toByteArray(), "UTF-8");
        } catch (IOException e) {
            throw new IllegalStateException(e);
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

        LinearLayout v = pantalla("¿Qué libro es?", "Nivel " + num + " · pregunta " + numero + " de 5 · aciertos " + puntos);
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
                    if (numero < 5) {
                        reto(numero + 1, total);
                        return;
                    }
                    if (total >= 3) felicitar("Acertaste " + total + " de 5.", null);
                    else perdiste("Acertaste " + total + " de 5. Necesitas 3.");
                }, 1100);
            });
            v.addView(b, Ui.margen(this, -1, -2, 0, 8, 0, 0));
        }
    }

    private void trivia(int numero, int puntos) {
        String pregunta;
        List<String> opciones = new ArrayList<>();
        if (numero <= 3) {
            String[] q = Banco.TRIVIA[((num - 1) * 3 + numero - 1) % Banco.TRIVIA.length];
            pregunta = q[0];
            opciones.addAll(Arrays.asList(q).subList(1, 5));
        } else {                                        // preguntas sobre el orden de los libros
            int i = azar.nextInt(biblia.libros.size() - 1);
            pregunta = "¿Qué libro viene después de " + biblia.libros.get(i).nombre + "?";
            opciones.add(biblia.libros.get(i + 1).nombre);
            while (opciones.size() < 4) {
                int k = azar.nextInt(biblia.libros.size());
                String o = biblia.libros.get(k).nombre;
                if (k != i && !opciones.contains(o)) opciones.add(o);
            }
        }
        String correcta = opciones.get(0);
        Collections.shuffle(opciones, azar);

        LinearLayout v = pantalla("Trivia · nivel " + num, "Pregunta " + numero + " de 5 · aciertos " + puntos);
        TextView q = Ui.serif(this, pregunta, 22, Ui.CREMA);
        q.setGravity(Gravity.CENTER);
        q.setPadding(dp(18), dp(28), dp(18), dp(28));
        q.setBackground(Ui.fondo(this, 20, 0xFF27506B, Ui.TARJETA));
        v.addView(q, Ui.margen(this, -1, -2, 0, 14, 0, 8));
        List<TextView> botones = new ArrayList<>();
        boolean[] listo = {false};
        for (String o : opciones) {
            TextView b = Ui.boton(this, o, 17, Ui.CREMA, Ui.fondo(this, 18, Ui.TARJETA), null);
            botones.add(b);
            b.setOnClickListener(x -> {
                if (listo[0]) return;
                listo[0] = true;
                boolean bien = o.equals(correcta);
                if (!bien) b.setBackground(Ui.fondo(this, 18, ROJO));
                botones.get(opciones.indexOf(correcta)).setBackground(Ui.fondo(this, 18, VERDE));
                int suma = puntos + (bien ? 1 : 0);
                v.postDelayed(() -> {
                    if (!v.isAttachedToWindow()) return;
                    if (numero < 5) trivia(numero + 1, suma);
                    else if (suma >= 3) felicitar("Acertaste " + suma + " de 5.", null);
                    else perdiste("Acertaste " + suma + " de 5. Necesitas 3.");
                }, 1100);
            });
            v.addView(b, Ui.margen(this, -1, -2, 0, 8, 0, 0));
        }
    }

    private int dp(int v) {
        return Ui.dp(this, v);
    }
}
