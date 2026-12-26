package com.serclaude.arcadelpacto;

import android.content.Context;
import android.content.res.AssetManager;
import android.media.AudioAttributes;
import android.media.AudioFormat;
import android.media.AudioTrack;
import android.os.Handler;
import android.os.Looper;

import com.k2fsa.sherpa.onnx.GeneratedAudio;
import com.k2fsa.sherpa.onnx.OfflineTts;
import com.k2fsa.sherpa.onnx.OfflineTtsConfig;
import com.k2fsa.sherpa.onnx.OfflineTtsModelConfig;
import com.k2fsa.sherpa.onnx.OfflineTtsVitsModelConfig;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

/** Voz propia de la app (modelo Piper es_MX con sherpa-onnx). No usa la voz del celular. */
final class Voz {
    interface Oyente {
        default void empieza(int i) { }

        default void termina() { }

        default void falla() { }
    }

    private static final class Trozo {
        final int indice;
        final float[] muestras;
        final int frecuencia;

        Trozo(int indice, float[] muestras, int frecuencia) {
            this.indice = indice;
            this.muestras = muestras;
            this.frecuencia = frecuencia;
        }
    }

    private static final AtomicInteger TURNO = new AtomicInteger();
    private static final ExecutorService GENERADOR = Executors.newSingleThreadExecutor();
    private static final Handler PRINCIPAL = new Handler(Looper.getMainLooper());
    private static OfflineTts motor;

    static boolean lista() {
        return motor != null;
    }

    static void detener() {
        TURNO.incrementAndGet();
    }

    static void decir(Context c, String texto, float velocidad) {
        List<String> uno = new ArrayList<>();
        uno.add(texto);
        hablar(c, uno, velocidad, new Oyente() { });
    }

    /** Lee los textos en orden, preparando cada frase mientras suena la anterior. */
    static void hablar(Context contexto, List<String> textos, float velocidad, Oyente o) {
        Context c = contexto.getApplicationContext();
        int turno = TURNO.incrementAndGet();
        List<String> copia = new ArrayList<>(textos);
        BlockingQueue<Trozo> cola = new ArrayBlockingQueue<>(2);
        new Thread(() -> sonar(cola, turno, o)).start();
        GENERADOR.execute(() -> {
            try {
                if (turno != TURNO.get()) return;
                cargar(c);
                for (int i = 0; i < copia.size(); i++) {
                    // frases cortas para que empiece a sonar pronto
                    for (String frase : copia.get(i).split("(?<=[.;:?!])\\s+")) {
                        if (turno != TURNO.get()) return;
                        if (!frase.matches(".*\\p{L}.*")) continue;
                        GeneratedAudio a = motor.generate(frase, 0, velocidad);
                        if (!poner(cola, new Trozo(i, a.getSamples(), a.getSampleRate()), turno)) return;
                    }
                }
                poner(cola, new Trozo(-1, null, 0), turno);
            } catch (Throwable e) {
                if (turno == TURNO.get()) {
                    TURNO.incrementAndGet();
                    PRINCIPAL.post(o::falla);
                }
            }
        });
    }

    private static boolean poner(BlockingQueue<Trozo> cola, Trozo t, int turno) throws InterruptedException {
        while (turno == TURNO.get()) if (cola.offer(t, 100, TimeUnit.MILLISECONDS)) return true;
        return false;
    }

    private static void sonar(BlockingQueue<Trozo> cola, int turno, Oyente o) {
        AudioTrack pista = null;
        int escritas = 0, actual = -1;
        try {
            while (turno == TURNO.get()) {
                Trozo t = cola.poll(100, TimeUnit.MILLISECONDS);
                if (t == null) continue;
                if (t.indice < 0) {                              // terminó: esperar a que suene todo
                    if (pista != null) {
                        pista.stop();
                        int antes = -1;
                        while (turno == TURNO.get()) {
                            int van = pista.getPlaybackHeadPosition();
                            if (van >= escritas || van == antes) break;
                            antes = van;
                            Thread.sleep(150);
                        }
                    }
                    if (turno == TURNO.get()) PRINCIPAL.post(() -> {
                        if (turno == TURNO.get()) o.termina();
                    });
                    break;
                }
                if (pista == null) {
                    pista = new AudioTrack.Builder()
                            .setAudioAttributes(new AudioAttributes.Builder()
                                    .setUsage(AudioAttributes.USAGE_MEDIA)
                                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build())
                            .setAudioFormat(new AudioFormat.Builder()
                                    .setEncoding(AudioFormat.ENCODING_PCM_FLOAT)
                                    .setSampleRate(t.frecuencia)
                                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build())
                            .setBufferSizeInBytes(AudioTrack.getMinBufferSize(t.frecuencia,
                                    AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_FLOAT) * 2)
                            .build();
                    pista.play();
                }
                if (t.indice != actual) {
                    actual = t.indice;
                    int i = actual;
                    PRINCIPAL.post(() -> {
                        if (turno == TURNO.get()) o.empieza(i);
                    });
                }
                for (int p = 0; p < t.muestras.length && turno == TURNO.get(); p += 2048) {
                    int n = pista.write(t.muestras, p, Math.min(2048, t.muestras.length - p),
                            AudioTrack.WRITE_BLOCKING);
                    if (n > 0) escritas += n;
                }
            }
        } catch (InterruptedException ignorada) {
            Thread.currentThread().interrupt();
        } finally {
            if (pista != null) pista.release();
        }
    }

    private static void cargar(Context c) throws IOException {
        if (motor != null) return;
        File datos = new File(c.getFilesDir(), "espeak-ng-data");
        copiar(c.getAssets(), "voz/espeak-ng-data", datos);
        OfflineTtsVitsModelConfig vits = new OfflineTtsVitsModelConfig();
        vits.setModel("voz/es_MX-claude-high.onnx");
        vits.setTokens("voz/tokens.txt");
        vits.setDataDir(datos.getAbsolutePath());
        vits.setNoiseScale(0.8f);                                // un poco más expresiva
        vits.setNoiseScaleW(0.9f);
        OfflineTtsModelConfig modelo = new OfflineTtsModelConfig();
        modelo.setVits(vits);
        modelo.setNumThreads(4);
        OfflineTtsConfig config = new OfflineTtsConfig();
        config.setModel(modelo);
        motor = new OfflineTts(c.getAssets(), config);
    }

    private static void copiar(AssetManager a, String origen, File destino) throws IOException {
        String[] hijos = a.list(origen);
        if (hijos != null && hijos.length > 0) {
            if (!destino.isDirectory() && !destino.mkdirs()) throw new IOException("No se pudo crear " + destino);
            for (String h : hijos) copiar(a, origen + "/" + h, new File(destino, h));
            return;
        }
        try (InputStream in = a.open(origen); OutputStream out = new FileOutputStream(destino)) {
            byte[] b = new byte[65536];
            int n;
            while ((n = in.read(b)) > 0) out.write(b, 0, n);
        }
    }
}
