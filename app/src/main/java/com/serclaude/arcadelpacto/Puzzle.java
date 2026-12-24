package com.serclaude.arcadelpacto;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/** Generadores de sopa de letras y crucigrama (sin dependencias de Android). */
final class Puzzle {
    /** Quita tildes y espacios; conserva la Ñ. */
    static String limpiar(String s) {
        String t = s.toUpperCase(java.util.Locale.ROOT);
        String con = "ÁÉÍÓÚÜ", sin = "AEIOUU";
        for (int i = 0; i < con.length(); i++) t = t.replace(con.charAt(i), sin.charAt(i));
        return t.replaceAll("[^A-ZÑ]", "");
    }

    /** Sopa de letras de n x n con las palabras en horizontal, vertical o diagonal. */
    static char[][] sopa(List<String> palabras, int n, Random r) {
        return sopa(palabras, n, r, 4);
    }

    /** cuantasDirs: 2 derecha y abajo, 4 con diagonales, 8 también al revés. */
    static char[][] sopa(List<String> palabras, int n, Random r, int cuantasDirs) {
        int[][] dirs = {{0, 1}, {1, 0}, {1, 1}, {-1, 1}, {0, -1}, {-1, 0}, {-1, -1}, {1, -1}};
        List<String> orden = new ArrayList<>(palabras);
        Collections.sort(orden, (a, b) -> b.length() - a.length());
        for (int intento = 0; intento < 200; intento++) {
            char[][] g = new char[n][n];
            boolean bien = true;
            for (String p : orden) {
                boolean puesta = false;
                for (int k = 0; k < 400 && !puesta; k++) {
                    int[] d = dirs[r.nextInt(cuantasDirs)];
                    int f = r.nextInt(n), c = r.nextInt(n);
                    int ff = f + d[0] * (p.length() - 1), cf = c + d[1] * (p.length() - 1);
                    if (ff < 0 || ff >= n || cf < 0 || cf >= n) continue;
                    boolean cabe = true;
                    for (int i = 0; i < p.length() && cabe; i++) {
                        char x = g[f + d[0] * i][c + d[1] * i];
                        cabe = x == 0 || x == p.charAt(i);
                    }
                    if (!cabe) continue;
                    for (int i = 0; i < p.length(); i++) g[f + d[0] * i][c + d[1] * i] = p.charAt(i);
                    puesta = true;
                }
                bien &= puesta;
            }
            if (!bien) continue;
            String abc = "ABCDEFGHIJLMNOPRSTUVZ";
            for (char[] fila : g)
                for (int c = 0; c < n; c++) if (fila[c] == 0) fila[c] = abc.charAt(r.nextInt(abc.length()));
            return g;
        }
        throw new IllegalStateException("No caben las palabras");
    }

    static final class Palabra {
        final String texto, pista;
        int fila, col, numero;
        boolean horizontal;

        Palabra(String texto, String pista) {
            this.texto = texto;
            this.pista = pista;
        }
    }

    /** Coloca palabras cruzadas dentro de un tablero de ancho x alto. */
    static List<Palabra> crucigrama(List<String[]> banco, int ancho, int alto, int cuantas, Random r) {
        List<Palabra> mejor = new ArrayList<>();
        for (int intento = 0; intento < 150; intento++) {
            List<String[]> b = new ArrayList<>(banco);
            Collections.shuffle(b, r);
            char[][] g = new char[alto][ancho];
            List<Palabra> puestas = new ArrayList<>();
            for (int vuelta = 0; vuelta < 2; vuelta++) {
                for (String[] par : b) {
                    if (puestas.size() >= cuantas) break;
                    Palabra p = new Palabra(limpiar(par[0]), par[1]);
                    if (yaEsta(puestas, p.texto)) continue;
                    if (puestas.isEmpty()) {
                        if (p.texto.length() > ancho) continue;
                        p.horizontal = true;
                        p.fila = alto / 2;
                        p.col = (ancho - p.texto.length()) / 2;
                    } else if (!cruzar(g, puestas, p, r)) continue;
                    for (int i = 0; i < p.texto.length(); i++)
                        g[p.fila + (p.horizontal ? 0 : i)][p.col + (p.horizontal ? i : 0)] = p.texto.charAt(i);
                    puestas.add(p);
                }
            }
            if (puestas.size() > mejor.size()) mejor = puestas;
            if (mejor.size() >= cuantas) break;
        }
        Collections.sort(mejor, (a, b) -> a.fila != b.fila ? a.fila - b.fila : a.col - b.col);
        int n = 0, ultima = -1;
        for (Palabra p : mejor) {
            int celda = p.fila * ancho + p.col;
            if (celda != ultima) n++;
            p.numero = n;
            ultima = celda;
        }
        return mejor;
    }

    private static boolean yaEsta(List<Palabra> l, String t) {
        for (Palabra p : l) if (p.texto.equals(t)) return true;
        return false;
    }

    private static boolean cruzar(char[][] g, List<Palabra> puestas, Palabra p, Random r) {
        List<int[]> sitios = new ArrayList<>();
        for (Palabra q : puestas)
            for (int i = 0; i < q.texto.length(); i++)
                for (int j = 0; j < p.texto.length(); j++) {
                    if (q.texto.charAt(i) != p.texto.charAt(j)) continue;
                    boolean h = !q.horizontal;
                    int f = q.fila + (q.horizontal ? 0 : i) - (h ? 0 : j);
                    int c = q.col + (q.horizontal ? i : 0) - (h ? j : 0);
                    if (cabe(g, p.texto, f, c, h)) sitios.add(new int[]{f, c, h ? 1 : 0});
                }
        if (sitios.isEmpty()) return false;
        int[] s = sitios.get(r.nextInt(sitios.size()));
        p.fila = s[0];
        p.col = s[1];
        p.horizontal = s[2] == 1;
        return true;
    }

    private static boolean cabe(char[][] g, String t, int f, int c, boolean h) {
        int df = h ? 0 : 1, dc = h ? 1 : 0;
        if (hay(g, f - df, c - dc) || hay(g, f + df * t.length(), c + dc * t.length())) return false;
        for (int i = 0; i < t.length(); i++) {
            int y = f + df * i, x = c + dc * i;
            if (y < 0 || x < 0 || y >= g.length || x >= g[0].length) return false;
            if (g[y][x] == t.charAt(i)) {
                // no encimarse con una palabra en la misma dirección
                if (hay(g, y - df, x - dc) || hay(g, y + df, x + dc)) return false;
            } else if (g[y][x] != 0 || hay(g, y + dc, x + df) || hay(g, y - dc, x - df)) {
                return false;
            }
        }
        return true;
    }

    private static boolean hay(char[][] g, int f, int c) {
        return f >= 0 && c >= 0 && f < g.length && c < g[0].length && g[f][c] != 0;
    }
}
