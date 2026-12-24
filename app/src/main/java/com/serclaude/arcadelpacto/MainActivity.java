package com.serclaude.arcadelpacto;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.app.TimePickerDialog;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.graphics.Typeface;
import android.os.Build;
import android.os.Bundle;
import android.speech.tts.TextToSpeech;
import android.speech.tts.UtteranceProgressListener;
import android.text.Layout;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.style.AlignmentSpan;
import android.text.style.BackgroundColorSpan;
import android.text.style.ForegroundColorSpan;
import android.text.style.RelativeSizeSpan;
import android.text.style.SuperscriptSpan;
import android.view.ActionMode;
import android.view.Gravity;
import android.view.Menu;
import android.view.MotionEvent;
import android.view.MenuItem;
import android.view.View;
import android.view.WindowManager;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONException;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;

public class MainActivity extends Activity {
    private static final int VOZ = 0x66E8C468;
    private static final String[] NOMBRES_COLOR = {"Amarillo", "Verde", "Azul", "Rosa"};
    private static final int[] COLORES = {0xAAFFE066, 0xAAB7E4A8, 0xAAAED3F5, 0xAAF6B8CF};
    private static final int QUITAR = 100, DESDE_AQUI = 101;

    private static final String FALTA = "[Versículo no disponible en esta copia digital]";

    private Biblia biblia;
    private SharedPreferences prefs;
    private int pantalla;             // 0 inicio, 1 capítulos, 2 lector
    private String testamento = "AT";
    private String codigo;
    private int capitulo;

    private TextView texto;
    private ScrollView scroll;
    private TextView botonVoz;
    private float tocaX, tocaY;
    private final List<Integer> inicios = new ArrayList<>();   // dónde empieza el texto de cada versículo
    private final List<String> versos = new ArrayList<>();
    private final List<Integer> numeros = new ArrayList<>();

    private TextToSpeech voz;
    private boolean vozLista, sonando;
    private int tanda;                 // descarta avisos de una lectura anterior
    private BackgroundColorSpan marcaVoz;

    @Override
    protected void onCreate(Bundle estado) {
        super.onCreate(estado);
        biblia = new Biblia(this);
        prefs = getSharedPreferences("arca", MODE_PRIVATE);
        voz = new TextToSpeech(this, r -> {
            if (r != TextToSpeech.SUCCESS) return;
            int idioma = voz.setLanguage(new Locale("es", "US"));
            vozLista = idioma != TextToSpeech.LANG_MISSING_DATA && idioma != TextToSpeech.LANG_NOT_SUPPORTED;
        });
        voz.setOnUtteranceProgressListener(new UtteranceProgressListener() {
            @Override public void onStart(String id) { runOnUiThread(() -> alEmpezar(id)); }
            @Override public void onDone(String id) { runOnUiThread(() -> alTerminar(id)); }
            @Override public void onError(String id) { runOnUiThread(() -> detenerVoz()); }
        });
        Recordatorio.programar(this);
        if (estado != null && estado.getInt("pantalla") == 2) abrir(estado.getString("codigo"), estado.getInt("cap"));
        else if (estado != null && estado.getInt("pantalla") == 1) elegirCapitulo(biblia.libro(estado.getString("codigo")));
        else if (getIntent().getBooleanExtra("hoy", false)) abrirHoy();
        else inicio();
        if (estado == null) presentar();
    }

    @Override
    protected void onSaveInstanceState(Bundle s) {
        super.onSaveInstanceState(s);
        s.putInt("pantalla", pantalla);
        s.putString("codigo", codigo);
        s.putInt("cap", capitulo);
    }

    @Override
    protected void onNewIntent(Intent i) {
        super.onNewIntent(i);
        if (i.getBooleanExtra("hoy", false)) abrirHoy();
        if (i.hasExtra("libro")) elegirCapitulo(biblia.libro(i.getStringExtra("libro")));
    }

    @Override
    protected void onDestroy() {
        voz.shutdown();
        super.onDestroy();
    }

    @Override
    public void onBackPressed() {
        if (pantalla == 2) elegirCapitulo(biblia.libro(codigo));
        else if (pantalla == 1) inicio();
        else super.onBackPressed();
    }

    private void presentar() {
        android.widget.FrameLayout raiz = findViewById(android.R.id.content);
        final Intro[] intro = new Intro[1];
        intro[0] = new Intro(this, () -> {
            raiz.removeView(intro[0]);
            if (pantalla == 0) inicio();       // para que el título anime ya a la vista
        });
        raiz.addView(intro[0]);
    }

    // ---------- Inicio ----------

    private void inicio() {
        detenerVoz();
        pantalla = 0;
        LinearLayout v = Ui.columna(this);
        v.setPadding(dp(16), dp(24), dp(16), dp(32));

        TextView adorno = Ui.texto(this, "✦  SANTA BIBLIA  ✦", 12, Ui.ORO);
        adorno.setGravity(Gravity.CENTER);
        adorno.setLetterSpacing(0.3f);
        v.addView(adorno);
        TextView titulo = Ui.serif(this, "Arca del Pacto", 34, Ui.CREMA);
        titulo.setGravity(Gravity.CENTER);
        Efectos.brillo(titulo);
        v.addView(titulo);
        TextView sub = Ui.texto(this, biblia.importada() ? "Biblia católica · archivo importado"
                : "Biblia católica · Torres Amat", 13, Ui.GRIS);
        sub.setGravity(Gravity.CENTER);
        v.addView(sub);

        // tarjeta grande: lectura de hoy
        String[] hoy = Biblia.lecturaDelDia().split(" ");
        int capHoy = Integer.parseInt(hoy[1]);
        LinearLayout heroe = Ui.columna(this);
        heroe.setPadding(dp(22), dp(20), dp(22), dp(20));
        heroe.setBackground(Ui.pulsable(Ui.fondo(this, 24, 0xFFF2D488, 0xFFC9962F, 0xFF7A4E12)));
        TextView rotulo = Ui.texto(this, "LECTURA DE HOY", 12, Ui.NOCHE);
        rotulo.setLetterSpacing(0.2f);
        heroe.addView(rotulo);
        heroe.addView(Ui.serif(this, biblia.libro(hoy[0]).nombre + " " + capHoy, 28, Ui.NOCHE));
        heroe.addView(Ui.texto(this, biblia.titulo(hoy[0], capHoy), 16, Ui.NOCHE));
        TextView leer = Ui.texto(this, "Leer ahora  ›", 14, Ui.NOCHE);
        leer.setTypeface(Typeface.DEFAULT_BOLD);
        leer.setPadding(0, dp(14), 0, 0);
        heroe.addView(leer);
        heroe.setOnClickListener(x -> abrirHoy());
        heroe.setElevation(dp(8));
        v.addView(heroe, Ui.margen(this, -1, -2, 0, 20, 0, 6));

        TextView juegos = Ui.boton(this, "✦  Juegos bíblicos  ✦", 17, Ui.CREMA,
                Ui.fondo(this, 20, 0xFF7A3FA0, 0xFF27506B), x -> startActivity(new Intent(this, Juegos.class)));
        juegos.setTypeface(Typeface.SERIF, Typeface.BOLD);
        juegos.setMinHeight(dp(64));
        v.addView(juegos, Ui.margen(this, -1, -2, 4, 8, 4, 4));

        String ultimo = prefs.getString("ultimo", null);
        String[] u = ultimo == null ? new String[]{"Gen", "1"} : ultimo.split(" ");
        boolean aviso = prefs.getBoolean("aviso", false);
        v.addView(filaDe(
                accion(ultimo == null ? "Empezar" : "Continuar", biblia.libro(u[0]).nombre + " " + u[1],
                        x -> abrir(u[0], Integer.parseInt(u[1]))),
                accion("Mis subrayados", "Tus versículos", x -> misSubrayados())));
        v.addView(filaDe(
                accion("Aviso diario", aviso ? String.format(Locale.ROOT, "%02d:%02d",
                        prefs.getInt("hora", 7), prefs.getInt("minuto", 0)) : "Desactivado", x -> configurarAviso()),
                accion("Otra Biblia", biblia.importada() ? "Volver a Torres Amat" : "Cargar archivo",
                        x -> cambiarBiblia())));

        LinearLayout pestanas = new LinearLayout(this);
        pestanas.setBackground(Ui.fondo(this, 30, Ui.TARJETA));
        pestanas.setPadding(dp(4), dp(4), dp(4), dp(4));
        for (String t : new String[]{"AT", "NT"}) {
            boolean activa = t.equals(testamento);
            TextView p = Ui.boton(this, t.equals("AT") ? "Antiguo Testamento" : "Nuevo Testamento", 14,
                    activa ? Ui.NOCHE : Ui.GRIS, Ui.fondo(this, 26, activa ? Ui.ORO : Ui.TARJETA), x -> {
                        testamento = t;
                        int y = ((ScrollView) v.getParent()).getScrollY();
                        inicio();
                        View raiz = ((android.view.ViewGroup) findViewById(android.R.id.content)).getChildAt(0);
                        raiz.post(() -> raiz.scrollTo(0, y));
                    });
            pestanas.addView(p, peso());
        }
        v.addView(pestanas, Ui.margen(this, -1, -2, 0, 22, 0, 4));
        v.addView(new Portada(this, testamento.equals("AT") ? "Antiguo" : "Nuevo"),
                new LinearLayout.LayoutParams(-1, dp(150)));

        LinearLayout fila = null;
        int enFila = 0, color = 0;
        for (Biblia.Libro l : biblia.libros) {
            String seccion = seccion(l.codigo);
            if (seccion != null) color = colorDe(l.codigo);
            if (!l.testamento.equals(testamento)) continue;
            if (seccion != null) {
                completar(fila, enFila);
                fila = null;
                TextView t = Ui.serif(this, seccion, 18, Ui.ORO);
                t.setPadding(dp(4), dp(18), 0, dp(4));
                v.addView(t);
            }
            if (fila == null || enFila == 3) {
                fila = new LinearLayout(this);
                v.addView(fila);
                enFila = 0;
            }
            Libro libro = new Libro(this, l.nombre, color);
            int tono = color;
            libro.setOnClickListener(x -> Efectos.abrirLibro(this, libro, l.nombre, tono, () -> elegirCapitulo(l)));
            LinearLayout.LayoutParams lp = Ui.margen(this, 0, dp(148), 6, 10, 6, 0);
            lp.weight = 1;
            fila.addView(libro, lp);
            if (enFila == 0) {                                   // repisa de madera bajo la fila
                View repisa = new View(this);
                repisa.setBackground(Ui.fondo(this, 3, 0xFFA8743A, 0xFF4A2C12));
                repisa.setElevation(dp(4));
                v.addView(repisa, Ui.margen(this, -1, dp(10), 0, 0, 0, 4));
            }
            enFila++;
        }
        completar(fila, enFila);
        mostrar(v);
    }

    private void completar(LinearLayout fila, int enFila) {
        if (fila == null) return;
        for (int i = enFila; i < 3; i++) fila.addView(new View(this), Ui.margen(this, 0, 1, 4, 4, 4, 4));
        for (int i = enFila; i < 3; i++) ((LinearLayout.LayoutParams) fila.getChildAt(i).getLayoutParams()).weight = 1;
    }

    private static String seccion(String codigo) {
        switch (codigo) {
            case "Gen": return "La Ley";
            case "Josh": return "Libros históricos";
            case "Job": return "Poesía y sabiduría";
            case "Isa": return "Profetas";
            case "1Macc": return "Macabeos";
            case "Matt": return "Evangelios";
            case "Acts": return "La Iglesia naciente";
            case "Rom": return "Cartas de san Pablo";
            case "Heb": return "Otras cartas";
            case "Rev": return "Apocalipsis";
            default: return null;
        }
    }

    private static int colorDe(String codigo) {
        switch (codigo) {
            case "Gen": case "Acts": return 0xFF6B4A1E;
            case "Josh": case "Rom": return 0xFF27506B;
            case "Job": case "Heb": return 0xFF5B2F6E;
            case "Isa": case "Rev": return 0xFF7A2E35;
            case "Matt": return 0xFF8A6A1F;
            default: return 0xFF2F5E47;
        }
    }

    private LinearLayout filaDe(View a, View b) {
        LinearLayout f = new LinearLayout(this);
        for (View x : new View[]{a, b}) {
            LinearLayout.LayoutParams p = Ui.margen(this, 0, -1, 4, 4, 4, 4);
            p.weight = 1;
            f.addView(x, p);
        }
        return f;
    }

    private View accion(String titulo, String detalle, View.OnClickListener al) {
        LinearLayout c = Ui.columna(this);
        c.setPadding(dp(16), dp(14), dp(16), dp(14));
        c.setBackground(Ui.pulsable(Ui.fondo(this, 18, Ui.TARJETA)));
        c.addView(Ui.serif(this, titulo, 15, Ui.ORO));
        c.addView(Ui.texto(this, detalle, 12, Ui.GRIS));
        c.setOnClickListener(al);
        return c;
    }

    private void cambiarBiblia() {
        if (biblia.importada()) {
            Biblia.archivoPropio(this).delete();
            inicio();
        } else {
            startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT)
                    .addCategory(Intent.CATEGORY_OPENABLE).setType("*/*"), 2);
        }
    }

    /** Pone una pantalla desplazable sobre el fondo de noche, con aparición suave. */
    private void mostrar(View contenido) {
        ScrollView s = new ScrollView(this);
        s.setBackground(Ui.fondo(this, 0, Ui.NOCHE2, Ui.NOCHE, Ui.NOCHE));
        s.setFillViewport(true);
        s.addView(contenido);
        s.setAlpha(0);
        s.animate().alpha(1).setDuration(220);
        setContentView(s);
    }

    // ---------- Capítulos ----------

    private void elegirCapitulo(Biblia.Libro l) {
        detenerVoz();
        pantalla = 1;
        codigo = l.codigo;
        LinearLayout v = Ui.columna(this);
        v.setPadding(dp(16), dp(16), dp(16), dp(32));
        v.addView(Ui.boton(this, "‹  Libros", 14, Ui.ORO, Ui.fondo(this, 20, Ui.TARJETA), x -> inicio()),
                Ui.margen(this, dp(110), -2, 0, 0, 0, 8));
        v.addView(Ui.serif(this, l.nombre, 32, Ui.CREMA));
        v.addView(Ui.texto(this, l.capitulos + (l.capitulos == 1 ? " capítulo" : " capítulos"), 13, Ui.GRIS));
        for (int i = 1; i <= l.capitulos; i++) {
            int cap = i;
            LinearLayout f = new LinearLayout(this);
            f.setGravity(Gravity.CENTER_VERTICAL);
            f.setPadding(dp(12), dp(10), dp(12), dp(10));
            f.setBackground(Ui.pulsable(Ui.fondo(this, 16, Ui.TARJETA)));
            TextView n = Ui.serif(this, String.valueOf(cap), 16, Ui.NOCHE);
            n.setGravity(Gravity.CENTER);
            n.setBackground(Ui.fondo(this, 22, 0xFFF2D488, 0xFFC9962F));
            f.addView(n, new LinearLayout.LayoutParams(dp(44), dp(44)));
            TextView t = Ui.texto(this, biblia.titulo(l.codigo, cap), 15, Ui.CREMA);
            t.setPadding(dp(14), 0, 0, 0);
            f.addView(t, peso());
            f.setOnClickListener(x -> abrir(l.codigo, cap));
            if (i <= 12) {                                    // entran en cascada
                f.setAlpha(0);
                f.setTranslationX(dp(60));
                f.animate().alpha(1).translationX(0).setStartDelay(i * 55L).setDuration(300);
            }
            v.addView(f, Ui.margen(this, -1, -2, 0, 8, 0, 0));
        }
        mostrar(v);
    }

    private void configurarAviso() {
        AlertDialog.Builder d = new AlertDialog.Builder(this).setTitle("Aviso diario")
                .setMessage("Recibe cada día la lectura sugerida. Android puede retrasarlo unos minutos para ahorrar batería.")
                .setPositiveButton("Elegir hora", (a, b) -> new TimePickerDialog(this, (p, h, m) -> {
                    prefs.edit().putBoolean("aviso", true).putInt("hora", h).putInt("minuto", m).apply();
                    Recordatorio.programar(this);
                    if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)
                            != PackageManager.PERMISSION_GRANTED) {
                        requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 1);
                    }
                    inicio();
                }, prefs.getInt("hora", 7), prefs.getInt("minuto", 0), false).show());
        if (prefs.getBoolean("aviso", false)) {
            d.setNegativeButton("Desactivar", (a, b) -> {
                prefs.edit().putBoolean("aviso", false).apply();
                Recordatorio.programar(this);
                inicio();
            });
        }
        d.show();
    }

    @Override
    protected void onActivityResult(int pedido, int resultado, Intent datos) {
        super.onActivityResult(pedido, resultado, datos);
        if (pedido != 2 || resultado != RESULT_OK || datos == null) return;
        boolean bien = Biblia.importar(this, datos.getData());
        Toast.makeText(this, bien ? "Biblia cargada" : "Ese archivo no sirve: debe ser un .sqlite con los 73 libros",
                Toast.LENGTH_LONG).show();
        inicio();
    }

    // ---------- Lector ----------

    private void abrirHoy() {
        String[] hoy = Biblia.lecturaDelDia().split(" ");
        abrir(hoy[0], Integer.parseInt(hoy[1]));
    }

    private boolean noche() {
        return prefs.getBoolean("noche", false);
    }

    private void abrir(String cod, int cap) {
        detenerVoz();
        pantalla = 2;
        codigo = cod;
        capitulo = cap;
        prefs.edit().putString("ultimo", cod + " " + cap).apply();
        Biblia.Libro libro = biblia.libro(cod);

        LinearLayout raiz = Ui.columna(this);
        raiz.setBackgroundColor(noche() ? Ui.NOCHE : 0xFFF7EFD9);

        LinearLayout arriba = new LinearLayout(this);
        arriba.setGravity(Gravity.CENTER_VERTICAL);
        arriba.setPadding(dp(10), dp(8), dp(10), dp(8));
        arriba.setBackgroundColor(Ui.NOCHE);
        arriba.addView(chico("‹", 22, x -> elegirCapitulo(libro)));
        TextView t = Ui.serif(this, libro.nombre + " " + cap, 17, Ui.CREMA);
        t.setGravity(Gravity.CENTER);
        arriba.addView(t, peso());
        arriba.addView(chico("A−", 14, x -> tamano(-2)));
        arriba.addView(chico("A+", 16, x -> tamano(2)));
        arriba.addView(chico(noche() ? "☀\uFE0E" : "☾\uFE0E", 17, x -> {
            prefs.edit().putBoolean("noche", !noche()).apply();
            abrir(codigo, capitulo);
        }));
        raiz.addView(arriba);

        texto = new TextView(this);
        texto.setTextColor(noche() ? 0xFFE9E2CE : 0xFF2A1E0E);
        texto.setTypeface(Typeface.SERIF);
        texto.setTextSize(prefs.getInt("letra", 19));
        texto.setLineSpacing(0, 1.35f);
        texto.setPadding(dp(22), dp(20), dp(22), dp(32));
        texto.setTextIsSelectable(true);
        texto.setCustomSelectionActionModeCallback(menuSeleccion());
        pintar();

        texto.setTranslationY(dp(18));
        texto.setAlpha(0);
        texto.animate().translationY(0).alpha(1).setStartDelay(Efectos.ocupado ? 0 : 80).setDuration(500);

        scroll = new ScrollView(this);
        scroll.addView(texto);
        scroll.setAlpha(0);
        scroll.animate().alpha(1).setDuration(260);
        raiz.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));

        LinearLayout abajo = new LinearLayout(this);
        abajo.setGravity(Gravity.CENTER_VERTICAL);
        abajo.setPadding(dp(16), dp(10), dp(16), dp(10));
        abajo.setBackgroundColor(Ui.NOCHE);
        abajo.addView(Ui.boton(this, "‹ Anterior", 14, Ui.CREMA, Ui.fondo(this, 24, Ui.TARJETA),
                x -> hojear(-1)), peso());
        botonVoz = Ui.boton(this, "▶\uFE0E", 22, Ui.NOCHE, Ui.fondo(this, 32, 0xFFF2D488, 0xFFC9962F), x -> {
            if (sonando) detenerVoz();
            else escuchar(0);
        });
        botonVoz.setContentDescription("Escuchar el capítulo");
        abajo.addView(botonVoz, Ui.margen(this, dp(64), dp(64), 14, 0, 14, 0));
        abajo.addView(Ui.boton(this, "Siguiente ›", 14, Ui.CREMA, Ui.fondo(this, 24, Ui.TARJETA),
                x -> hojear(1)), peso());
        raiz.addView(abajo);
        setContentView(raiz);
    }

    private TextView chico(String t, float sp, View.OnClickListener al) {
        TextView b = Ui.boton(this, t, sp, Ui.ORO, Ui.fondo(this, 20, Ui.TARJETA), al);
        b.setPadding(0, 0, 0, 0);
        b.setLayoutParams(Ui.margen(this, dp(40), dp(40), 3, 0, 3, 0));
        return b;
    }

    private void tamano(int cambio) {
        int t = Math.max(14, Math.min(34, prefs.getInt("letra", 19) + cambio));
        prefs.edit().putInt("letra", t).apply();
        texto.setTextSize(t);
    }

    private void hojear(int paso) {
        int i = biblia.libros.indexOf(biblia.libro(codigo)), cap = capitulo + paso;
        if ((cap < 1 && i == 0) || (cap > biblia.libros.get(i).capitulos && i == biblia.libros.size() - 1)) return;
        Efectos.pasarHoja(this, scroll, texto, noche() ? Ui.NOCHE : 0xFFF7EFD9, paso, () -> {
            mover(paso);
            texto.animate().cancel();
            texto.setAlpha(1);
            texto.setTranslationY(0);
            scroll.animate().cancel();
            scroll.setAlpha(1);
        });
    }

    /** Deslizar el dedo de lado también pasa la hoja. */
    @Override
    public boolean dispatchTouchEvent(MotionEvent e) {
        if (e.getAction() == MotionEvent.ACTION_DOWN) {
            tocaX = e.getX();
            tocaY = e.getY();
        } else if (e.getAction() == MotionEvent.ACTION_UP && pantalla == 2 && !texto.hasSelection()
                && e.getEventTime() - e.getDownTime() < 450) {
            float dx = e.getX() - tocaX, dy = e.getY() - tocaY;
            if (Math.abs(dx) > dp(90) && Math.abs(dx) > Math.abs(dy) * 2) {
                hojear(dx < 0 ? 1 : -1);
                e.setAction(MotionEvent.ACTION_CANCEL);
            }
        }
        return super.dispatchTouchEvent(e);
    }

    private void mover(int paso) {
        int i = biblia.libros.indexOf(biblia.libro(codigo));
        int cap = capitulo + paso;
        if (cap < 1) {
            if (i == 0) return;
            Biblia.Libro l = biblia.libros.get(i - 1);
            abrir(l.codigo, l.capitulos);
        } else if (cap > biblia.libros.get(i).capitulos) {
            if (i == biblia.libros.size() - 1) return;
            abrir(biblia.libros.get(i + 1).codigo, 1);
        } else {
            abrir(codigo, cap);
        }
    }

    private void parte(SpannableStringBuilder s, String t, float escala, int color) {
        int a = s.length();
        s.append(t);
        s.setSpan(new RelativeSizeSpan(escala), a, s.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        s.setSpan(new ForegroundColorSpan(color), a, s.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
    }

    private void pintar() {
        SpannableStringBuilder s = new SpannableStringBuilder();
        int oro = noche() ? Ui.ORO : Ui.ORO_OSCURO;
        parte(s, biblia.libro(codigo).nombre.toUpperCase(new Locale("es")) + "\n", 0.75f, oro);
        parte(s, capitulo + "\n", 3f, oro);
        parte(s, biblia.titulo(codigo, capitulo) + "\n", 1.15f, noche() ? Ui.CREMA : 0xFF4A3617);
        parte(s, "✦\n\n", 0.9f, oro);
        s.setSpan(new AlignmentSpan.Standard(Layout.Alignment.ALIGN_CENTER), 0, s.length(),
                Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        inicios.clear();
        versos.clear();
        numeros.clear();
        try {
            JSONArray c = biblia.capitulo(codigo, capitulo);
            for (int i = 0; i < c.length(); i++) {
                int n = c.getJSONArray(i).getInt(0);
                String t = c.getJSONArray(i).getString(1);
                if (t.isEmpty()) t = FALTA;
                int a = s.length();
                s.append(String.valueOf(n));
                s.setSpan(new SuperscriptSpan(), a, s.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                s.setSpan(new RelativeSizeSpan(0.65f), a, s.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                s.setSpan(new ForegroundColorSpan(oro), a, s.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                s.append(' ');
                numeros.add(n);
                inicios.add(s.length());
                versos.add(t);
                int ini = s.length();
                s.append(t);
                if (t.equals(FALTA)) s.setSpan(new ForegroundColorSpan(0xFF8E8799), ini, s.length(),
                        Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                s.append("\n\n");
            }
            JSONArray marcas = marcas(clave());
            for (int i = 0; i < marcas.length(); i++) {
                JSONArray m = marcas.getJSONArray(i);       // [versículo, desde, hasta, color]
                int v = numeros.indexOf(m.getInt(0));
                if (v < 0) continue;
                s.setSpan(new BackgroundColorSpan(noche() ? (COLORES[m.getInt(3)] & 0x00FFFFFF) | 0x55000000 : COLORES[m.getInt(3)]),
                        inicios.get(v) + m.getInt(1), inicios.get(v) + m.getInt(2),
                        Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            }
        } catch (JSONException e) {
            throw new IllegalStateException(e);
        }
        texto.setText(s, TextView.BufferType.SPANNABLE);
    }

    // ---------- Subrayados ----------

    private String clave() {
        return prefijo() + codigo + " " + capitulo;
    }

    private String prefijo() {
        return biblia.importada() ? "s2 " : "s ";
    }

    private JSONArray marcas(String clave) {
        try {
            return new JSONArray(prefs.getString(clave, "[]"));
        } catch (JSONException e) {
            return new JSONArray();
        }
    }

    private ActionMode.Callback menuSeleccion() {
        return new ActionMode.Callback() {
            @Override public boolean onCreateActionMode(ActionMode modo, Menu menu) {
                for (int i = 0; i < NOMBRES_COLOR.length; i++) menu.add(0, i, i, "Subrayar " + NOMBRES_COLOR[i]);
                menu.add(0, QUITAR, 10, "Quitar subrayado");
                menu.add(0, DESDE_AQUI, 11, "Escuchar desde aquí");
                return true;
            }
            @Override public boolean onPrepareActionMode(ActionMode modo, Menu menu) { return false; }
            @Override public boolean onActionItemClicked(ActionMode modo, MenuItem item) {
                int id = item.getItemId();
                if (id >= COLORES.length && id != QUITAR && id != DESDE_AQUI) return false; // copiar, etc.
                int a = Math.min(texto.getSelectionStart(), texto.getSelectionEnd());
                int b = Math.max(texto.getSelectionStart(), texto.getSelectionEnd());
                modo.finish();
                if (id == DESDE_AQUI) {
                    int desde = 0;
                    for (int i = 0; i < inicios.size(); i++) if (inicios.get(i) <= a) desde = i;
                    escuchar(desde);
                } else {
                    subrayar(a, b, id == QUITAR ? -1 : id);
                }
                return true;
            }
            @Override public void onDestroyActionMode(ActionMode modo) { }
        };
    }

    /** Guarda (o quita, con color -1) lo seleccionado, versículo por versículo. */
    private void subrayar(int a, int b, int color) {
        try {
            JSONArray nuevas = marcas(clave());
            for (int v = 0; v < versos.size(); v++) {
                int desde = Math.max(a - inicios.get(v), 0);
                int hasta = Math.min(b - inicios.get(v), versos.get(v).length());
                if (desde >= hasta) continue;
                JSONArray resto = new JSONArray();
                for (int i = 0; i < nuevas.length(); i++) {
                    JSONArray m = nuevas.getJSONArray(i);
                    boolean cruza = m.getInt(0) == numeros.get(v) && m.getInt(1) < hasta && m.getInt(2) > desde;
                    if (!cruza) resto.put(m);
                }
                if (color >= 0) resto.put(new JSONArray().put(numeros.get(v)).put(desde).put(hasta).put(color));
                nuevas = resto;
            }
            if (nuevas.length() == 0) prefs.edit().remove(clave()).apply();
            else prefs.edit().putString(clave(), nuevas.toString()).apply();
        } catch (JSONException e) {
            throw new IllegalStateException(e);
        }
        int y = scroll.getScrollY();
        detenerVoz();
        pintar();
        scroll.post(() -> scroll.scrollTo(0, y));
    }

    private void misSubrayados() {
        List<String> titulos = new ArrayList<>();
        List<String[]> destinos = new ArrayList<>();
        Map<String, ?> todo = new TreeMap<>(prefs.getAll());
        for (Biblia.Libro l : biblia.libros) {
            for (int cap = 1; cap <= l.capitulos; cap++) {
                String k = prefijo() + l.codigo + " " + cap;
                if (!todo.containsKey(k)) continue;
                JSONArray m = marcas(k);
                try {
                    JSONArray c = biblia.capitulo(l.codigo, cap);
                    for (int i = 0; i < m.length(); i++) {
                        JSONArray x = m.getJSONArray(i);
                        for (int j = 0; j < c.length(); j++) {
                            if (c.getJSONArray(j).getInt(0) != x.getInt(0)) continue;
                            titulos.add(l.nombre + " " + cap + ":" + x.getInt(0) + "\n«"
                                    + c.getJSONArray(j).getString(1).substring(x.getInt(1), x.getInt(2)) + "»");
                            destinos.add(new String[]{l.codigo, String.valueOf(cap)});
                        }
                    }
                } catch (JSONException e) {
                    throw new IllegalStateException(e);
                }
            }
        }
        if (titulos.isEmpty()) {
            Toast.makeText(this, "Aún no tienes subrayados. Mantén pulsada una palabra.", Toast.LENGTH_LONG).show();
            return;
        }
        new AlertDialog.Builder(this).setTitle("Mis subrayados")
                .setItems(titulos.toArray(new String[0]),
                        (d, i) -> abrir(destinos.get(i)[0], Integer.parseInt(destinos.get(i)[1])))
                .show();
    }

    // ---------- Voz ----------

    private void escuchar(int desde) {
        if (!vozLista) {
            Toast.makeText(this, "Instala una voz en español en Ajustes > Salida de texto a voz.",
                    Toast.LENGTH_LONG).show();
            return;
        }
        detenerVoz();
        sonando = true;
        botonVoz.setText("■");
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        for (int i = desde; i < versos.size(); i++) {
            voz.speak(versos.get(i), TextToSpeech.QUEUE_ADD, null, tanda + ":" + i);
        }
    }

    private void alEmpezar(String id) {
        String[] p = id.split(":");
        if (!sonando || Integer.parseInt(p[0]) != tanda) return;
        int i = Integer.parseInt(p[1]);
        CharSequence cs = texto.getText();
        if (!(cs instanceof android.text.Spannable)) return;
        android.text.Spannable s = (android.text.Spannable) cs;
        if (marcaVoz != null) s.removeSpan(marcaVoz);
        marcaVoz = new BackgroundColorSpan(VOZ);
        s.setSpan(marcaVoz, inicios.get(i), inicios.get(i) + versos.get(i).length(),
                Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        Layout l = texto.getLayout();
        if (l != null) scroll.smoothScrollTo(0, Math.max(0, l.getLineTop(l.getLineForOffset(inicios.get(i))) - dp(60)));
    }

    private void alTerminar(String id) {
        String[] p = id.split(":");
        if (Integer.parseInt(p[0]) == tanda && Integer.parseInt(p[1]) == versos.size() - 1) detenerVoz();
    }

    private void detenerVoz() {
        tanda++;
        if (voz != null) voz.stop();
        if (sonando && botonVoz != null) botonVoz.setText("▶\uFE0E");
        sonando = false;
        if (texto != null && marcaVoz != null && texto.getText() instanceof android.text.Spannable) {
            ((android.text.Spannable) texto.getText()).removeSpan(marcaVoz);
        }
        marcaVoz = null;
        getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
    }

    // ---------- Vistas ----------

    private int dp(int v) {
        return Ui.dp(this, v);
    }

    private LinearLayout.LayoutParams peso() {
        return new LinearLayout.LayoutParams(0, -2, 1);
    }
}
