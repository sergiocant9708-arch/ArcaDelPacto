package com.serclaude.arcadelpacto;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.app.TimePickerDialog;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Build;
import android.os.Bundle;
import android.speech.tts.TextToSpeech;
import android.speech.tts.UtteranceProgressListener;
import android.text.Layout;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.style.BackgroundColorSpan;
import android.text.style.ForegroundColorSpan;
import android.text.style.RelativeSizeSpan;
import android.text.style.SuperscriptSpan;
import android.view.ActionMode;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.view.WindowManager;
import android.widget.Button;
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
    private static final int CAFE = 0xFF3B2A14, ORO = 0xFF8A6A1F, VOZ = 0x55D9B44A;
    private static final String[] NOMBRES_COLOR = {"Amarillo", "Verde", "Azul", "Rosa"};
    private static final int[] COLORES = {0xAAFFE066, 0xAAB7E4A8, 0xAAAED3F5, 0xAAF6B8CF};
    private static final int QUITAR = 100, DESDE_AQUI = 101;

    private static final String FALTA = "[Versículo no disponible en esta copia digital]";

    private Biblia biblia;
    private SharedPreferences prefs;
    private boolean leyendo;          // pantalla del lector abierta
    private String codigo;
    private int capitulo;

    private TextView texto;
    private ScrollView scroll;
    private Button botonVoz;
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
        if (estado != null && estado.getBoolean("leyendo")) abrir(estado.getString("codigo"), estado.getInt("cap"));
        else if (getIntent().getBooleanExtra("hoy", false)) abrirHoy();
        else inicio();
    }

    @Override
    protected void onSaveInstanceState(Bundle s) {
        super.onSaveInstanceState(s);
        s.putBoolean("leyendo", leyendo);
        s.putString("codigo", codigo);
        s.putInt("cap", capitulo);
    }

    @Override
    protected void onNewIntent(Intent i) {
        super.onNewIntent(i);
        if (i.getBooleanExtra("hoy", false)) abrirHoy();
    }

    @Override
    protected void onDestroy() {
        voz.shutdown();
        super.onDestroy();
    }

    @Override
    public void onBackPressed() {
        if (leyendo) inicio();
        else super.onBackPressed();
    }

    // ---------- Inicio ----------

    private void inicio() {
        detenerVoz();
        leyendo = false;
        LinearLayout v = columna();
        v.setPadding(dp(16), dp(16), dp(16), dp(32));
        TextView titulo = etiqueta("Arca del Pacto", 28);
        titulo.setTypeface(Typeface.SERIF, Typeface.BOLD);
        v.addView(titulo);
        v.addView(etiqueta(biblia.importada() ? "Biblia católica · archivo importado" : "Biblia católica · Torres Amat", 14));

        String[] hoy = Biblia.lecturaDelDia().split(" ");
        v.addView(boton("Lectura de hoy: " + biblia.libro(hoy[0]).nombre + " " + hoy[1], x -> abrirHoy()));
        String ultimo = prefs.getString("ultimo", null);
        if (ultimo != null) {
            String[] u = ultimo.split(" ");
            v.addView(boton("Continuar: " + biblia.libro(u[0]).nombre + " " + u[1],
                    x -> abrir(u[0], Integer.parseInt(u[1]))));
        }
        v.addView(boton("Mis subrayados", x -> misSubrayados()));
        boolean aviso = prefs.getBoolean("aviso", false);
        v.addView(boton(aviso ? String.format(Locale.ROOT, "Aviso diario: %02d:%02d",
                prefs.getInt("hora", 7), prefs.getInt("minuto", 0)) : "Activar aviso diario", x -> configurarAviso()));

        v.addView(boton("Cargar otra Biblia desde un archivo", x -> startActivityForResult(
                new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("*/*"), 2)));
        if (biblia.importada()) {
            v.addView(boton("Volver a Torres Amat", x -> {
                Biblia.archivoPropio(this).delete();
                inicio();
            }));
        }

        String testamento = "";
        for (Biblia.Libro l : biblia.libros) {
            if (!l.testamento.equals(testamento)) {
                testamento = l.testamento;
                TextView t = etiqueta(testamento.equals("AT") ? "Antiguo Testamento" : "Nuevo Testamento", 20);
                t.setPadding(0, dp(20), 0, dp(8));
                v.addView(t);
            }
            v.addView(boton(l.nombre, x -> elegirCapitulo(l)));
        }
        ScrollView s = new ScrollView(this);
        s.addView(v);
        setContentView(s);
    }

    private void elegirCapitulo(Biblia.Libro l) {
        String[] caps = new String[l.capitulos];
        for (int i = 0; i < caps.length; i++) caps[i] = (i + 1) + ". " + biblia.titulo(l.codigo, i + 1);
        new AlertDialog.Builder(this).setTitle(l.nombre)
                .setItems(caps, (d, i) -> abrir(l.codigo, i + 1)).show();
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

    private void abrir(String cod, int cap) {
        detenerVoz();
        leyendo = true;
        codigo = cod;
        capitulo = cap;
        prefs.edit().putString("ultimo", cod + " " + cap).apply();

        LinearLayout raiz = columna();
        LinearLayout arriba = fila();
        arriba.addView(boton("Libros", x -> inicio()), peso());
        arriba.addView(boton("A-", x -> tamano(-2)), peso());
        arriba.addView(boton("A+", x -> tamano(2)), peso());
        raiz.addView(arriba);

        texto = new TextView(this);
        texto.setTextColor(0xFF231A0C);
        texto.setTypeface(Typeface.SERIF);
        texto.setTextSize(prefs.getInt("letra", 19));
        texto.setLineSpacing(0, 1.25f);
        texto.setPadding(dp(20), dp(12), dp(20), dp(24));
        texto.setTextIsSelectable(true);
        texto.setCustomSelectionActionModeCallback(menuSeleccion());
        pintar();

        scroll = new ScrollView(this);
        scroll.addView(texto);
        raiz.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));

        LinearLayout abajo = fila();
        abajo.addView(boton("Anterior", x -> mover(-1)), peso());
        botonVoz = boton("Escuchar", x -> {
            if (sonando) detenerVoz();
            else escuchar(0);
        });
        abajo.addView(botonVoz, peso());
        abajo.addView(boton("Siguiente", x -> mover(1)), peso());
        raiz.addView(abajo);
        setContentView(raiz);
    }

    private void tamano(int cambio) {
        int t = Math.max(14, Math.min(34, prefs.getInt("letra", 19) + cambio));
        prefs.edit().putInt("letra", t).apply();
        texto.setTextSize(t);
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

    private void pintar() {
        SpannableStringBuilder s = new SpannableStringBuilder();
        s.append(biblia.libro(codigo).nombre + " " + capitulo + "\n" + biblia.titulo(codigo, capitulo) + "\n\n");
        s.setSpan(new RelativeSizeSpan(1.3f), 0, s.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        s.setSpan(new ForegroundColorSpan(ORO), 0, s.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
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
                s.setSpan(new ForegroundColorSpan(ORO), a, s.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                s.append(' ');
                numeros.add(n);
                inicios.add(s.length());
                versos.add(t);
                s.append(t).append("\n");
            }
            JSONArray marcas = marcas(clave());
            for (int i = 0; i < marcas.length(); i++) {
                JSONArray m = marcas.getJSONArray(i);       // [versículo, desde, hasta, color]
                int v = numeros.indexOf(m.getInt(0));
                if (v < 0) continue;
                s.setSpan(new BackgroundColorSpan(COLORES[m.getInt(3)]),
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
        botonVoz.setText("Detener");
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
        if (sonando && botonVoz != null) botonVoz.setText("Escuchar");
        sonando = false;
        if (texto != null && marcaVoz != null && texto.getText() instanceof android.text.Spannable) {
            ((android.text.Spannable) texto.getText()).removeSpan(marcaVoz);
        }
        marcaVoz = null;
        getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
    }

    // ---------- Vistas ----------

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }

    private LinearLayout columna() {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        return l;
    }

    private LinearLayout fila() {
        return new LinearLayout(this);
    }

    private LinearLayout.LayoutParams peso() {
        return new LinearLayout.LayoutParams(0, -2, 1);
    }

    private TextView etiqueta(String t, int sp) {
        TextView v = new TextView(this);
        v.setText(t);
        v.setTextSize(sp);
        v.setTextColor(CAFE);
        return v;
    }

    private Button boton(String t, View.OnClickListener accion) {
        Button b = new Button(this);
        b.setText(t);
        b.setAllCaps(false);
        b.setTextColor(Color.WHITE);
        b.setBackgroundTintList(android.content.res.ColorStateList.valueOf(CAFE));
        b.setOnClickListener(accion);
        return b;
    }
}
