package com.krolekgram.shop;

import android.media.AudioFormat;
import android.media.AudioManager;
import android.media.AudioTrack;

/** Короткие звуки магазина. Генерируются кодом, без файлов. */
public class ShopSounds {

    public static final int TAP = 0;
    public static final int BUY = 1;
    public static final int EQUIP = 2;
    public static final int ERROR = 3;

    private static final int RATE = 22050;

    public static void play(final int kind) {
        new Thread(new Runnable() {
            @Override
            public void run() {
                AudioTrack track = null;
                try {
                    short[] data = generate(kind);
                    track = new AudioTrack(AudioManager.STREAM_MUSIC, RATE, AudioFormat.CHANNEL_OUT_MONO,
                            AudioFormat.ENCODING_PCM_16BIT, data.length * 2, AudioTrack.MODE_STATIC);
                    track.write(data, 0, data.length);
                    track.play();
                    Thread.sleep(data.length * 1000L / RATE + 150);
                } catch (Throwable ignored) {
                } finally {
                    try {
                        if (track != null) {
                            track.release();
                        }
                    } catch (Throwable ignored) {
                    }
                }
            }
        }).start();
    }

    private static short[] generate(int kind) {
        switch (kind) {
            case BUY:
                return sequence(new double[][]{{988, 0.06, 18}, {1319, 0.32, 8}});
            case EQUIP:
                return sequence(new double[][]{{660, 0.05, 25}, {880, 0.10, 18}});
            case ERROR:
                return sequence(new double[][]{{196, 0.14, 12}, {147, 0.22, 9}});
            default:
                return sequence(new double[][]{{520, 0.04, 40}});
        }
    }

    // каждая нота: {частота Гц, длительность с, скорость затухания}
    private static short[] sequence(double[][] notes) {
        int total = 0;
        for (double[] n : notes) {
            total += (int) (n[1] * RATE);
        }
        short[] out = new short[total];
        int offset = 0;
        for (double[] n : notes) {
            int len = (int) (n[1] * RATE);
            for (int i = 0; i < len; i++) {
                double t = i / (double) RATE;
                double env = Math.exp(-n[2] * t);
                double attack = Math.min(1.0, i / (RATE * 0.004));
                double v = Math.sin(2 * Math.PI * n[0] * t) * 0.6
                        + Math.sin(4 * Math.PI * n[0] * t) * 0.2
                        + Math.sin(6 * Math.PI * n[0] * t) * 0.08;
                out[offset + i] = (short) (v * env * attack * 0.55 * 32767);
            }
            offset += len;
        }
        return out;
    }
}
