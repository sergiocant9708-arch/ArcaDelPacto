package com.serclaude.arcadelpacto;

import android.content.Context;
import android.content.res.AssetFileDescriptor;
import android.graphics.SurfaceTexture;
import android.media.MediaPlayer;
import android.view.Gravity;
import android.view.Surface;
import android.view.TextureView;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.TextView;

/** Video de presentación al abrir la app. Un toque lo salta. */
final class Intro extends FrameLayout implements TextureView.SurfaceTextureListener {
    private static final float PROPORCION = 720f / 1280f;
    private final Runnable alTerminar;
    private final TextureView pantalla;
    private MediaPlayer video;
    private boolean cerrando;

    Intro(Context c, Runnable alTerminar) {
        super(c);
        this.alTerminar = alTerminar;
        setBackgroundColor(0xFF0B0A17);
        setClickable(true);
        setOnClickListener(v -> cerrar());
        setContentDescription("Arca del Pacto. Toca para entrar");

        pantalla = new TextureView(c);
        pantalla.setSurfaceTextureListener(this);
        addView(pantalla, new LayoutParams(-1, -1, Gravity.CENTER));

        TextView saltar = Ui.texto(c, "Toca para entrar", 13, 0xCCF5EEDC);
        LayoutParams p = new LayoutParams(-2, -2, Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
        p.bottomMargin = Ui.dp(c, 24);
        addView(saltar, p);
    }

    /** El video se ve completo, sin recortar el texto de los lados. */
    @Override
    protected void onMeasure(int ancho, int alto) {
        int w = MeasureSpec.getSize(ancho), h = MeasureSpec.getSize(alto);
        LayoutParams p = (LayoutParams) pantalla.getLayoutParams();
        p.width = Math.min(w, Math.round(h * PROPORCION));
        p.height = Math.min(h, Math.round(w / PROPORCION));
        super.onMeasure(ancho, alto);
    }

    @Override
    public void onSurfaceTextureAvailable(SurfaceTexture s, int w, int h) {
        try (AssetFileDescriptor f = getResources().openRawResourceFd(R.raw.intro)) {
            video = new MediaPlayer();
            video.setDataSource(f.getFileDescriptor(), f.getStartOffset(), f.getLength());
            video.setSurface(new Surface(s));
            video.setOnPreparedListener(MediaPlayer::start);
            video.setOnCompletionListener(m -> cerrar());
            video.setOnErrorListener((m, a, b) -> {
                cerrar();
                return true;
            });
            video.prepareAsync();
        } catch (Exception e) {
            post(this::cerrar);
        }
    }

    private void cerrar() {
        if (cerrando) return;
        cerrando = true;
        soltar();
        animate().alpha(0).setDuration(500).withEndAction(alTerminar);
    }

    private void soltar() {
        if (video == null) return;
        video.release();
        video = null;
    }

    /** Si se sale de la app, no sigue sonando. */
    @Override
    protected void onWindowVisibilityChanged(int visibilidad) {
        super.onWindowVisibilityChanged(visibilidad);
        if (visibilidad != View.VISIBLE && video != null) post(this::cerrar);
    }

    @Override
    public void onSurfaceTextureSizeChanged(SurfaceTexture s, int w, int h) {
    }

    @Override
    public boolean onSurfaceTextureDestroyed(SurfaceTexture s) {
        soltar();
        return true;
    }

    @Override
    public void onSurfaceTextureUpdated(SurfaceTexture s) {
    }
}
