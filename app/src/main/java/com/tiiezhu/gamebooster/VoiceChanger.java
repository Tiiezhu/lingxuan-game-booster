package com.tiiezhu.gamebooster;

import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Context;
import android.media.AudioAttributes;
import android.media.AudioFormat;
import android.media.AudioRecord;
import android.media.AudioTrack;
import android.media.MediaRecorder;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.provider.MediaStore;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStream;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * Voice Changer offline murni Java (AudioRecord + resampling PCM + AudioTrack + WAV).
 * Catatan jujur: Android non-root tidak mengizinkan app menyadap mic real-time di dalam game.
 */
public final class VoiceChanger {

    public static final int EFFECT_CHIPMUNK = 0;
    public static final int EFFECT_DEEP = 1;
    public static final int EFFECT_ROBOT = 2;
    public static final int EFFECT_FAST = 3;
    public static final int EFFECT_SLOW = 4;

    private static final int MAX_RECORD_SEC = 60;

    /** Pure-Java DSP & WAV encoder agar bisa diverifikasi lewat SelfCheck tanpa runtime Android. */
    public static final class Dsp {
        public static final String[] EFFECT_IDS = { "chipmunk", "dalam", "robot", "cepat", "lambat" };
        public static final String[] EFFECT_LABELS = { "Chipmunk", "Suara Dalam", "Robot", "Cepat", "Lambat" };

        public static short[] resample(short[] src, double rate) {
            if (src == null || src.length == 0 || rate <= 0.05) return new short[0];
            int outLen = Math.max(1, (int) Math.floor(src.length / rate));
            short[] out = new short[outLen];
            int maxIdx = src.length - 1;
            for (int i = 0; i < outLen; i++) {
                double pos = i * rate;
                int idx = (int) pos;
                if (idx >= maxIdx) {
                    out[i] = src[maxIdx];
                } else {
                    double frac = pos - idx;
                    double v = src[idx] * (1.0 - frac) + src[idx + 1] * frac;
                    out[i] = clamp16(v);
                }
            }
            return out;
        }

        public static short[] applyEffect(short[] src, int sampleRate, int effectIdx) {
            if (src == null || src.length == 0) return new short[0];
            switch (effectIdx) {
                case EFFECT_CHIPMUNK:
                    return resample(src, 1.65);
                case EFFECT_DEEP:
                    return resample(src, 0.72);
                case EFFECT_ROBOT: {
                    short[] pitched = resample(src, 0.85);
                    int delay = Math.max(1, (sampleRate * 18) / 1000); // ~18ms echo logam
                    double[] tmp = new double[pitched.length];
                    short[] out = new short[pitched.length];
                    double twoPiF = 2.0 * Math.PI * 55.0 / Math.max(8000, sampleRate);
                    for (int i = 0; i < pitched.length; i++) {
                        double trem = 0.55 + 0.45 * Math.sin(twoPiF * i);
                        double s = pitched[i] * trem;
                        if (i >= delay) s += 0.45 * tmp[i - delay];
                        tmp[i] = s;
                        out[i] = clamp16(s);
                    }
                    return out;
                }
                case EFFECT_FAST:
                    return resample(src, 1.35);
                case EFFECT_SLOW:
                    return resample(src, 0.80);
                default:
                    return src.clone();
            }
        }

        public static byte[] encodeWav(short[] pcm, int sampleRate) {
            int dataBytes = (pcm == null ? 0 : pcm.length) * 2;
            int totalLen = 44 + dataBytes;
            byte[] wav = new byte[totalLen];
            int byteRate = sampleRate * 2; // mono, 16-bit
            writeAscii(wav, 0, "RIFF");
            writeLe32(wav, 4, 36 + dataBytes);
            writeAscii(wav, 8, "WAVE");
            writeAscii(wav, 12, "fmt ");
            writeLe32(wav, 16, 16);        // PCM chunk size
            writeLe16(wav, 20, 1);         // PCM format
            writeLe16(wav, 22, 1);         // mono
            writeLe32(wav, 24, sampleRate);
            writeLe32(wav, 28, byteRate);
            writeLe16(wav, 32, 2);         // block align
            writeLe16(wav, 34, 16);        // bits per sample
            writeAscii(wav, 36, "data");
            writeLe32(wav, 40, dataBytes);
            if (pcm != null) {
                int off = 44;
                for (int i = 0; i < pcm.length; i++) {
                    short s = pcm[i];
                    wav[off++] = (byte) (s & 0xFF);
                    wav[off++] = (byte) ((s >>> 8) & 0xFF);
                }
            }
            return wav;
        }

        public static double durationSec(int sampleCount, int sampleRate) {
            if (sampleCount <= 0 || sampleRate <= 0) return 0.0;
            return (double) sampleCount / (double) sampleRate;
        }

        private static short clamp16(double v) {
            if (v > 32767.0) return 32767;
            if (v < -32768.0) return -32768;
            return (short) Math.round(v);
        }

        private static void writeAscii(byte[] b, int off, String s) {
            for (int i = 0; i < s.length(); i++) b[off + i] = (byte) s.charAt(i);
        }

        private static void writeLe16(byte[] b, int off, int v) {
            b[off] = (byte) (v & 0xFF);
            b[off + 1] = (byte) ((v >>> 8) & 0xFF);
        }

        private static void writeLe32(byte[] b, int off, int v) {
            b[off] = (byte) (v & 0xFF);
            b[off + 1] = (byte) ((v >>> 8) & 0xFF);
            b[off + 2] = (byte) ((v >>> 16) & 0xFF);
            b[off + 3] = (byte) ((v >>> 24) & 0xFF);
        }
    }

    /** Pure-Java constants & label matcher untuk shortcut XArena (Magic Voice Changer). */
    public static final class XArena {
        public static final String SECTION_TITLE = "7b. Voice Changer Live (via XArena)";
        public static final String HONEST_NOTE =
            "Info jujur: Suara live di game hanya lewat Magic Voice Changer di XArena (bawaan Infinix). App ini hanya membuka XArena.";
        public static final String BTN_OPEN_XARENA = "Buka XArena (Magic Voice Changer)";
        public static final String BTN_OPEN_GAME_VIA_XARENA = "Buka Game lewat XArena";
        public static final String[] CANDIDATE_PKGS = {
            "com.transsion.xarena",
            "com.infinix.xarena",
            "com.transsion.gamecenter",
            "com.infinix.gamecenter"
        };
        public static final String GUIDE_TEXT =
            "Cara pakai:\n" +
            "1. Buka game lewat XArena.\n" +
            "2. Geser panel samping saat main.\n" +
            "3. Nyalakan Magic Voice Changer.\n" +
            "4. Pilih suara yang diinginkan.\n" +
            "5. Baru nyalakan mic di game.";
        public static final String NOT_FOUND_MANUAL =
            "XArena tidak ditemukan di HP ini. Buka XArena manual, jalankan game, lalu cari Magic Voice Changer di Gameplay Add-ons.";

        public static boolean isXArenaLabel(String label) {
            return label != null && label.toLowerCase(Locale.US).contains("xarena");
        }
    }

    public interface RecordListener {
        void onProgress(double seconds);
        void onStopped(short[] pcm, int sampleRate, String err);
    }

    public interface PlayListener {
        void onDone(String err);
    }

    private volatile boolean recording = false;
    private volatile boolean playing = false;
    private volatile AudioTrack activeTrack;
    private int currentSampleRate = 44100;

    public boolean isRecording() { return recording; }
    public boolean isPlaying() { return playing; }

    public void startRecording(final RecordListener listener) {
        if (recording) return;
        stopPlayback();
        recording = true;
        new Thread(new Runnable() {
            @Override public void run() {
                AudioRecord rec = null;
                try {
                    int rate = 44100;
                    int minBuf = AudioRecord.getMinBufferSize(
                        rate, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT);
                    if (minBuf <= 0) {
                        rate = 16000;
                        minBuf = AudioRecord.getMinBufferSize(
                            rate, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT);
                    }
                    if (minBuf <= 0) {
                        recording = false;
                        if (listener != null) listener.onStopped(null, rate, "AudioRecord tidak didukung di perangkat ini.");
                        return;
                    }
                    currentSampleRate = rate;
                    int bufBytes = Math.max(minBuf * 2, 4096);
                    rec = new AudioRecord(
                        MediaRecorder.AudioSource.MIC,
                        rate,
                        AudioFormat.CHANNEL_IN_MONO,
                        AudioFormat.ENCODING_PCM_16BIT,
                        bufBytes);
                    if (rec.getState() != AudioRecord.STATE_INITIALIZED) {
                        recording = false;
                        if (listener != null) listener.onStopped(null, rate, "AudioRecord gagal inisialisasi (mic sedang dipakai app lain?).");
                        return;
                    }

                    ByteArrayOutputStream raw = new ByteArrayOutputStream();
                    byte[] chunk = new byte[2048];
                    int maxBytes = rate * 2 * MAX_RECORD_SEC;
                    long lastTick = 0;

                    rec.startRecording();
                    while (recording && raw.size() < maxBytes) {
                        int n = rec.read(chunk, 0, chunk.length);
                        if (n > 0) {
                            raw.write(chunk, 0, n);
                            long now = System.currentTimeMillis();
                            if (now - lastTick >= 200) {
                                lastTick = now;
                                if (listener != null) listener.onProgress(Dsp.durationSec(raw.size() / 2, rate));
                            }
                        } else if (n < 0) {
                            break;
                        }
                    }
                    try { rec.stop(); } catch (Exception ignored) {}

                    byte[] bytes = raw.toByteArray();
                    int samples = bytes.length / 2;
                    short[] pcm = new short[samples];
                    for (int i = 0; i < samples; i++) {
                        int lo = bytes[i * 2] & 0xFF;
                        int hi = bytes[i * 2 + 1];
                        pcm[i] = (short) ((hi << 8) | lo);
                    }
                    recording = false;
                    if (listener != null) listener.onStopped(pcm, rate, samples == 0 ? "Rekaman kosong (0 sampel)." : null);
                } catch (Throwable t) {
                    recording = false;
                    if (listener != null) listener.onStopped(null, currentSampleRate, t.getClass().getSimpleName() + ": " + t.getMessage());
                } finally {
                    try { if (rec != null) rec.release(); } catch (Exception ignored) {}
                }
            }
        }).start();
    }

    public void stopRecording() {
        recording = false;
    }

    public void play(final short[] pcm, final int sampleRate, final PlayListener listener) {
        stopPlayback();
        if (pcm == null || pcm.length == 0) {
            if (listener != null) listener.onDone("Belum ada rekaman suara.");
            return;
        }
        playing = true;
        new Thread(new Runnable() {
            @Override public void run() {
                AudioTrack track = null;
                try {
                    int minBuf = AudioTrack.getMinBufferSize(
                        sampleRate, AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_16BIT);
                    int bufBytes = Math.max(minBuf * 2, 4096);
                    track = new AudioTrack.Builder()
                        .setAudioAttributes(new AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                            .build())
                        .setAudioFormat(new AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build())
                        .setBufferSizeInBytes(bufBytes)
                        .setTransferMode(AudioTrack.MODE_STREAM)
                        .build();
                    activeTrack = track;
                    track.play();

                    int offset = 0;
                    int step = 2048;
                    while (playing && offset < pcm.length) {
                        int count = Math.min(step, pcm.length - offset);
                        int written = track.write(pcm, offset, count);
                        if (written <= 0) break;
                        offset += written;
                    }
                    try { track.stop(); } catch (Exception ignored) {}
                    playing = false;
                    if (listener != null) listener.onDone(null);
                } catch (Throwable t) {
                    playing = false;
                    if (listener != null) listener.onDone(t.getClass().getSimpleName() + ": " + t.getMessage());
                } finally {
                    if (activeTrack == track) activeTrack = null;
                    try { if (track != null) track.release(); } catch (Exception ignored) {}
                }
            }
        }).start();
    }

    public void stopPlayback() {
        playing = false;
        AudioTrack t = activeTrack;
        if (t != null) {
            try { t.pause(); t.flush(); t.stop(); } catch (Exception ignored) {}
        }
    }

    public void release() {
        stopRecording();
        stopPlayback();
    }

    /** Simpan hasil WAV ke Download/GameBooster/Voice/ (fallback MediaStore Downloads di Android 10+). */
    public static String saveWav(Context ctx, short[] pcm, int sampleRate, int effectIdx) throws Exception {
        String effId = (effectIdx >= 0 && effectIdx < Dsp.EFFECT_IDS.length)
            ? Dsp.EFFECT_IDS[effectIdx] : "normal";
        String ts = new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(new Date());
        String fileName = "voice_" + effId + "_" + ts + ".wav";
        byte[] wavBytes = Dsp.encodeWav(pcm, sampleRate);

        try {
            File dir = new File(Environment.getExternalStoragePublicDirectory(
                Environment.DIRECTORY_DOWNLOADS), "GameBooster/Voice");
            if (!dir.exists()) dir.mkdirs();
            File out = new File(dir, fileName);
            FileOutputStream fos = new FileOutputStream(out);
            try { fos.write(wavBytes); } finally { fos.close(); }
            return out.getAbsolutePath();
        } catch (Exception directErr) {
            if (Build.VERSION.SDK_INT >= 29) {
                ContentResolver cr = ctx.getContentResolver();
                ContentValues cv = new ContentValues();
                cv.put(MediaStore.MediaColumns.DISPLAY_NAME, fileName);
                cv.put(MediaStore.MediaColumns.MIME_TYPE, "audio/wav");
                cv.put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/GameBooster/Voice");
                Uri uri = cr.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, cv);
                if (uri == null) throw directErr;
                OutputStream os = null;
                try {
                    os = cr.openOutputStream(uri);
                    if (os == null) throw directErr;
                    os.write(wavBytes);
                } catch (Exception writeErr) {
                    try { cr.delete(uri, null, null); } catch (Exception ignored) {}
                    throw writeErr;
                } finally {
                    if (os != null) try { os.close(); } catch (Exception ignored) {}
                }
                return "Download/GameBooster/Voice/" + fileName;
            }
            throw directErr;
        }
    }
}
