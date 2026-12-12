package com.krolekgram.logo;

import android.content.Context;
import android.content.res.AssetFileDescriptor;
import android.graphics.Outline;
import android.graphics.SurfaceTexture;
import android.media.MediaPlayer;
import android.view.Surface;
import android.view.TextureView;
import android.view.View;
import android.view.ViewOutlineProvider;

import org.telegram.messenger.AndroidUtilities;

/**
 * Крутящийся 3D-логотип KrolekGram: играет вшитое видео res/raw/krolek_logo.mp4 по кругу, без звука.
 * Видео останавливается и освобождается, когда экран с ним закрывается.
 */
public class LogoVideoView extends TextureView implements TextureView.SurfaceTextureListener {

    private MediaPlayer player;
    private Surface surface;
    private final int cornerDp;

    public LogoVideoView(Context context, int cornerDp) {
        super(context);
        this.cornerDp = cornerDp;
        setSurfaceTextureListener(this);
        setOpaque(true);
        setOutlineProvider(new ViewOutlineProvider() {
            @Override
            public void getOutline(View view, Outline outline) {
                outline.setRoundRect(0, 0, view.getWidth(), view.getHeight(), AndroidUtilities.dp(LogoVideoView.this.cornerDp));
            }
        });
        setClipToOutline(true);
    }

    private void start(SurfaceTexture texture) {
        release();
        try {
            int res = getResources().getIdentifier("krolek_logo", "raw", getContext().getPackageName());
            if (res == 0) {
                return;
            }
            AssetFileDescriptor afd = getResources().openRawResourceFd(res);
            player = new MediaPlayer();
            player.setDataSource(afd.getFileDescriptor(), afd.getStartOffset(), afd.getLength());
            afd.close();
            surface = new Surface(texture);
            player.setSurface(surface);
            player.setLooping(true);
            player.setVolume(0f, 0f);
            player.setOnPreparedListener(new MediaPlayer.OnPreparedListener() {
                @Override
                public void onPrepared(MediaPlayer mp) {
                    try {
                        mp.start();
                    } catch (Throwable ignored) {
                    }
                }
            });
            player.prepareAsync();
        } catch (Throwable t) {
            release();
        }
    }

    private void release() {
        try {
            if (player != null) {
                player.release();
            }
        } catch (Throwable ignored) {
        }
        player = null;
        try {
            if (surface != null) {
                surface.release();
            }
        } catch (Throwable ignored) {
        }
        surface = null;
    }

    public void pauseLogo() {
        try {
            if (player != null && player.isPlaying()) {
                player.pause();
            }
        } catch (Throwable ignored) {
        }
    }

    public void resumeLogo() {
        try {
            if (player != null && !player.isPlaying()) {
                player.start();
            }
        } catch (Throwable ignored) {
        }
    }

    @Override
    public void onSurfaceTextureAvailable(SurfaceTexture texture, int width, int height) {
        start(texture);
    }

    @Override
    public void onSurfaceTextureSizeChanged(SurfaceTexture texture, int width, int height) {
    }

    @Override
    public boolean onSurfaceTextureDestroyed(SurfaceTexture texture) {
        release();
        return true;
    }

    @Override
    public void onSurfaceTextureUpdated(SurfaceTexture texture) {
    }
}
