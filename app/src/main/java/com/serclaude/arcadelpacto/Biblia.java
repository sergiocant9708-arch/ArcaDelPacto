package com.serclaude.arcadelpacto;

import android.content.Context;

import org.json.JSONArray;
import org.json.JSONException;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** Acceso al texto (Reina-Valera 1909) guardado en assets. */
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
        "PSA 23", "JHN 3", "PRO 3", "MAT 5", "ROM 8", "ISA 40", "PSA 91", "1CO 13", "PHP 4", "GEN 1",
        "MAT 6", "PSA 1", "JHN 14", "HEB 11", "ISA 53", "PSA 121", "LUK 15", "ROM 12", "JOS 1", "PSA 51",
        "EPH 6", "JHN 15", "JAS 1", "PSA 27", "MAT 7", "ECC 3", "GAL 5", "JHN 1", "PSA 103", "1PE 5",
        "EXO 20", "PSA 139", "COL 3", "LUK 2", "DAN 3", "PRO 4", "ACT 2", "PSA 34", "1JN 4", "REV 21"
    };

    private final Context context;
    final List<Libro> libros = new ArrayList<>();
    private String cacheCodigo;
    private JSONArray cache;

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

    /** Versículos de un capítulo: cada uno es [número, texto]. */
    JSONArray capitulo(String codigo, int cap) {
        try {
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
