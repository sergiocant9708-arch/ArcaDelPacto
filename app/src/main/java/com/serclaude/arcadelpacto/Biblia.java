package com.serclaude.arcadelpacto;

import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.net.Uri;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** Acceso al texto (Torres Amat) guardado en assets. */
final class Biblia {
    static final class Libro {
        final String codigo, nombre, testamento;
        final int capitulos;
        Libro(String codigo, String nombre, int capitulos, String testamento) {
            this.codigo = codigo;
            this.nombre = nombre;
            this.capitulos = capitulos;
            this.testamento = testamento;
        }
    }

    /** Capítulos conocidos que rotan como lectura del día. */
    private static final String[] LECTURAS = {
        "Ps 22", "John 3", "Prov 3", "Matt 5", "Rom 8", "Isa 40", "Ps 90", "1Cor 13", "Phil 4", "Gen 1",
        "Matt 6", "Ps 1", "John 14", "Heb 11", "Isa 53", "Ps 120", "Luke 15", "Rom 12", "Josh 1", "Ps 50",
        "Eph 6", "John 15", "Jas 1", "Ps 26", "Matt 7", "Eccl 3", "Gal 5", "John 1", "Ps 102", "1Pet 5",
        "Exod 20", "Ps 138", "Col 3", "Luke 2", "Sir 2", "Tob 4", "Wis 7", "Ps 33", "1John 4", "Rev 21"
    };

    private final Context context;
    final List<Libro> libros = new ArrayList<>();
    private String cacheCodigo;
    private JSONArray cache;

    private JSONObject titulos;

    /** Título corto del capítulo (propio de la app, no es parte del texto bíblico). */
    String titulo(String codigo, int cap) {
        try {
            if (titulos == null) titulos = new JSONObject(leer("titulos.json"));
            return titulos.getJSONArray(codigo).getString(cap - 1);
        } catch (JSONException e) {
            return "";
        }
    }

    Biblia(Context context) {
        this.context = context.getApplicationContext();
        try {
            JSONArray a = new JSONArray(leer("indice.json"));
            for (int i = 0; i < a.length(); i++) {
                JSONArray b = a.getJSONArray(i);
                libros.add(new Libro(b.getString(0), b.getString(1), b.getInt(2), b.getString(3)));
            }
        } catch (JSONException e) {
            throw new IllegalStateException(e);
        }
    }

    Libro libro(String codigo) {
        for (Libro l : libros) if (l.codigo.equals(codigo)) return l;
        return libros.get(0);
    }

    static File archivoPropio(Context c) {
        return new File(c.getFilesDir(), "biblia.sqlite");
    }

    boolean importada() {
        return archivoPropio(context).exists();
    }

    /** Copia al teléfono el archivo elegido, solo si tiene los 73 libros en el formato esperado. */
    static boolean importar(Context c, Uri origen) {
        File temporal = new File(c.getFilesDir(), "importando.sqlite");
        try (InputStream in = c.getContentResolver().openInputStream(origen);
             FileOutputStream out = new FileOutputStream(temporal)) {
            byte[] buffer = new byte[65536];
            int n;
            while ((n = in.read(buffer)) > 0) out.write(buffer, 0, n);
        } catch (IOException | RuntimeException e) {
            temporal.delete();
            return false;
        }
        try (SQLiteDatabase db = SQLiteDatabase.openDatabase(temporal.getPath(), null, SQLiteDatabase.OPEN_READONLY);
             Cursor q = db.rawQuery("select count(distinct b.osis) from books b join verses v using(book_id)", null)) {
            if (!q.moveToFirst() || q.getInt(0) < 73) {
                temporal.delete();
                return false;
            }
        } catch (RuntimeException e) {
            temporal.delete();
            return false;
        }
        return temporal.renameTo(archivoPropio(c));
    }

    private JSONArray deArchivo(String codigo, int cap) throws JSONException {
        JSONArray lista = new JSONArray();
        try (SQLiteDatabase db = SQLiteDatabase.openDatabase(archivoPropio(context).getPath(), null,
                     SQLiteDatabase.OPEN_READONLY);
             Cursor q = db.rawQuery("select v.verse, v.text from verses v join books b using(book_id)"
                     + " where b.osis = ? and v.chapter = " + cap + " order by v.verse", new String[]{codigo})) {
            int esperado = 1;
            while (q.moveToNext()) {
                // los saltos de numeración quedan marcados como faltantes
                for (; esperado < q.getInt(0); esperado++) lista.put(new JSONArray().put(esperado).put(""));
                lista.put(new JSONArray().put(q.getInt(0)).put(q.getString(1).trim()));
                esperado = q.getInt(0) + 1;
            }
        }
        return lista;
    }

    /** Versículos de un capítulo: cada uno es [número, texto]. */
    JSONArray capitulo(String codigo, int cap) {
        try {
            if (importada()) return deArchivo(codigo, cap);
            if (!codigo.equals(cacheCodigo)) {
                cache = new JSONArray(leer(codigo + ".json"));
                cacheCodigo = codigo;
            }
            return cache.getJSONArray(cap - 1);
        } catch (JSONException e) {
            throw new IllegalStateException(e);
        }
    }

    static String lecturaDelDia() {
        return LECTURAS[(int) (LocalDate.now().toEpochDay() % LECTURAS.length)];
    }

    private String leer(String nombre) {
        try (InputStream in = context.getAssets().open(nombre)) {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buffer = new byte[8192];
            int n;
            while ((n = in.read(buffer)) > 0) out.write(buffer, 0, n);
            return new String(out.toByteArray(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }
}
