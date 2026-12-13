package com.tiiezhu.gamebooster;

import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Context;
import android.hardware.display.DisplayManager;
import android.hardware.display.VirtualDisplay;
import android.media.MediaRecorder;
import android.media.projection.MediaProjection;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.os.ParcelFileDescriptor;
import android.provider.MediaStore;
import java.io.File;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * Rekam layar gameplay ke MP4 (Download/GameBooster/Recordings/) via MediaProjection + MediaRecorder (No. 28).
 * Menangani fallback MediaStore Downloads (Android 10+) dan menolak dengan pesan jujur bila OEM memblokir VirtualDisplay kedua.
 */
public final class GameplayRecorder {

    public static final class Spec {
        public static final String BTN_START = "Rekam Layar";
        public static final String BTN_STOP = "Berhenti Rekam";
        public static final String RECORDING_SUBDIR = "GameBooster/Recordings";
        public static final int MAX_LONG_SIDE_PX = 1280;
        public static final int VIDEO_FPS = 30;
        public static final int VIDEO_BITRATE = 6_000_000;
        public static final String HONEST_NOTE =
            "Rekaman berisi video layar MP4 (tanpa mic agar voice chat game tidak terganggu). "
            + "Audio game internal hanya tersedia bila sistem dan game mengizinkan AudioPlaybackCapture, "
            + "dan mode MediaRecorder ini merekam video layar saja.";
        public static final String SECOND_VD_HINT =
            "Perangkat atau ROM menolak VirtualDisplay kedua (hentikan tangkapan layar lain dulu lalu coba lagi)";

        public static String buildFileName(long epochMs) {
            String ts = new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(new Date(epochMs));
            return "lingxuan_rec_" + ts + ".mp4";
        }

        // Skala sisi terpanjang <= 1280px dan bulatkan kelipatan 16 agar kompatibel dengan hardware H.264 encoder.
        public static int[] computeVideoSize(int screenW, int screenH) {
            int sw = Math.max(16, screenW);
            int sh = Math.max(16, screenH);
            int maxSide = Math.max(sw, sh);
            double scale = maxSide > MAX_LONG_SIDE_PX ? ((double) MAX_LONG_SIDE_PX / (double) maxSide) : 1.0;
            int vw = roundDown16((int) Math.round(sw * scale));
            int vh = roundDown16((int) Math.round(sh * scale));
            return new int[] { vw, vh };
        }

        private static int roundDown16(int v) {
            int r = (v / 16) * 16;
            return Math.max(64, r);
        }

        public static String formatDurationMmSs(long elapsedMs) {
            long totalSec = Math.max(0L, elapsedMs / 1000L);
            long mins = totalSec / 60L;
            long secs = totalSec % 60L;
            return String.format(Locale.US, "%02d:%02d", mins, secs);
        }

        public static String formatRecordingIndicator(long elapsedMs) {
            return "Merekam " + formatDurationMmSs(elapsedMs);
        }
    }

    public static final class StopResult {
        public final boolean ok;
        public final String savedPath;
        public final long durationMs;
        public final String error;

        public StopResult(boolean ok, String savedPath, long durationMs, String error) {
            this.ok = ok;
            this.savedPath = savedPath;
            this.durationMs = durationMs;
            this.error = error;
        }
    }

    private final Object lock = new Object();
    private MediaRecorder recorder;
    private VirtualDisplay virtualDisplay;
    private ParcelFileDescriptor mediaStorePfd;
    private Uri mediaStoreUri;
    private File directFile;
    private String outputDisplayPath;
    private Context appCtx;
    private long startMs = 0L;
    private volatile boolean recording = false;

    public boolean isRecording() {
        return recording;
    }

    public long getElapsedMs() {
        long s = startMs;
        if (!recording || s <= 0L) return 0L;
        return Math.max(0L, System.currentTimeMillis() - s);
    }

    /** Mulai rekam layar memakai MediaProjection yang sudah ada. Mengembalikan null bila sukses, atau pesan error jujur. */
    @SuppressWarnings("deprecation")
    public String start(Context ctx, MediaProjection mp, int screenW, int screenH, int densityDpi, boolean hasOtherVirtualDisplay) {
        synchronized (lock) {
            if (recording) return "Rekaman layar sudah berjalan";
            if (ctx == null || mp == null) return "Sesi MediaProjection tidak tersedia";

            this.appCtx = ctx.getApplicationContext();
            int[] dim = Spec.computeVideoSize(screenW, screenH);
            int videoW = dim[0];
            int videoH = dim[1];
            int safeDpi = Math.max(1, densityDpi);
            String fileName = Spec.buildFileName(System.currentTimeMillis());

            MediaRecorder mr = null;
            try {
                mr = Build.VERSION.SDK_INT >= 31 ? new MediaRecorder(appCtx) : new MediaRecorder();
                mr.setVideoSource(MediaRecorder.VideoSource.SURFACE);
                mr.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4);
                mr.setVideoEncoder(MediaRecorder.VideoEncoder.H264);
                mr.setVideoEncodingBitRate(Spec.VIDEO_BITRATE);
                mr.setVideoFrameRate(Spec.VIDEO_FPS);
                mr.setVideoSize(videoW, videoH);

                String targetErr = configureOutputTarget(appCtx, mr, fileName);
                if (targetErr != null) {
                    safeReleaseRecorder(mr);
                    cleanupTarget(true);
                    return targetErr;
                }

                mr.prepare();

                VirtualDisplay vd;
                try {
                    vd = mp.createVirtualDisplay(
                        "LingXuanRecorder",
                        videoW, videoH, safeDpi,
                        DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,
                        mr.getSurface(), null, null);
                } catch (Throwable vdErr) {
                    safeReleaseRecorder(mr);
                    cleanupTarget(true);
                    String detail = vdErr.getMessage() != null ? vdErr.getMessage() : vdErr.getClass().getSimpleName();
                    if (hasOtherVirtualDisplay) {
                        return Spec.SECOND_VD_HINT + " (" + detail + ")";
                    }
                    return "Gagal membuat VirtualDisplay rekaman: " + detail;
                }
                if (vd == null) {
                    safeReleaseRecorder(mr);
                    cleanupTarget(true);
                    return hasOtherVirtualDisplay
                        ? Spec.SECOND_VD_HINT
                        : "VirtualDisplay rekaman ditolak oleh sistem";
                }

                try {
                    mr.start();
                } catch (Throwable startErr) {
                    try { vd.release(); } catch (Throwable ignored) {}
                    safeReleaseRecorder(mr);
                    cleanupTarget(true);
                    String detail = startErr.getMessage() != null ? startErr.getMessage() : startErr.getClass().getSimpleName();
                    return "Gagal memulai MediaRecorder: " + detail;
                }

                this.recorder = mr;
                this.virtualDisplay = vd;
                this.startMs = System.currentTimeMillis();
                this.recording = true;
                return null;
            } catch (Throwable t) {
                safeReleaseRecorder(mr);
                cleanupTarget(true);
                String detail = t.getMessage() != null ? t.getMessage() : t.getClass().getSimpleName();
                return "Gagal menyiapkan perekam layar: " + detail;
            }
        }
    }

    /** Hentikan rekaman, tutup VirtualDisplay + MediaRecorder + FD, dan kembalikan lokasi simpan. */
    public StopResult stop() {
        synchronized (lock) {
            if (!recording && recorder == null && virtualDisplay == null) {
                return new StopResult(false, null, 0L, "Tidak ada rekaman aktif");
            }
            long dur = startMs > 0L ? Math.max(0L, System.currentTimeMillis() - startMs) : 0L;
            recording = false;
            startMs = 0L;

            VirtualDisplay vd = virtualDisplay;
            virtualDisplay = null;
            if (vd != null) {
                try { vd.release(); } catch (Throwable ignored) {}
            }

            MediaRecorder mr = recorder;
            recorder = null;
            String stopErr = null;
            if (mr != null) {
                try {
                    mr.stop();
                } catch (Throwable t) {
                    stopErr = t.getMessage() != null ? t.getMessage() : "rekaman terlalu singkat";
                }
                safeReleaseRecorder(mr);
            }

            String saved = outputDisplayPath;
            boolean failed = (stopErr != null);
            if (!failed && directFile != null && directFile.length() <= 0L) {
                failed = true;
                stopErr = "file rekaman kosong";
            }

            cleanupTarget(failed);
            if (failed) {
                return new StopResult(false, null, dur, stopErr != null ? stopErr : "gagal menyimpan rekaman");
            }
            return new StopResult(true, saved, dur, null);
        }
    }

    private String configureOutputTarget(Context ctx, MediaRecorder mr, String fileName) {
        directFile = null;
        mediaStoreUri = null;
        mediaStorePfd = null;
        outputDisplayPath = null;

        try {
            File dir = new File(Environment.getExternalStoragePublicDirectory(
                Environment.DIRECTORY_DOWNLOADS), Spec.RECORDING_SUBDIR);
            if (!dir.exists()) dir.mkdirs();
            if (dir.isDirectory() && dir.canWrite()) {
                File out = new File(dir, fileName);
                mr.setOutputFile(out.getAbsolutePath());
                directFile = out;
                outputDisplayPath = "Download/" + Spec.RECORDING_SUBDIR + "/" + fileName;
                return null;
            }
        } catch (Throwable ignored) {}

        if (Build.VERSION.SDK_INT >= 29) {
            try {
                ContentResolver cr = ctx.getContentResolver();
                ContentValues cv = new ContentValues();
                cv.put(MediaStore.MediaColumns.DISPLAY_NAME, fileName);
                cv.put(MediaStore.MediaColumns.MIME_TYPE, "video/mp4");
                cv.put(MediaStore.MediaColumns.RELATIVE_PATH,
                    Environment.DIRECTORY_DOWNLOADS + "/" + Spec.RECORDING_SUBDIR);
                cv.put(MediaStore.MediaColumns.IS_PENDING, 1);
                Uri uri = cr.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, cv);
                if (uri == null) {
                    return "Gagal membuat entri MediaStore Downloads untuk rekaman MP4";
                }
                mediaStoreUri = uri;
                ParcelFileDescriptor pfd = cr.openFileDescriptor(uri, "w");
                if (pfd == null) {
                    return "Gagal membuka file rekaman di MediaStore Downloads";
                }
                mediaStorePfd = pfd;
                mr.setOutputFile(pfd.getFileDescriptor());
                outputDisplayPath = "Download/" + Spec.RECORDING_SUBDIR + "/" + fileName;
                return null;
            } catch (Throwable t) {
                String msg = t.getMessage() != null ? t.getMessage() : t.getClass().getSimpleName();
                return "Gagal menyimpan ke MediaStore Downloads: " + msg;
            }
        }
        return "Folder Download/GameBooster/Recordings tidak dapat ditulis (periksa izin penyimpanan)";
    }

    private void cleanupTarget(boolean deleteOnFailure) {
        if (mediaStorePfd != null) {
            try { mediaStorePfd.close(); } catch (Throwable ignored) {}
            mediaStorePfd = null;
        }
        if (mediaStoreUri != null && appCtx != null) {
            ContentResolver cr = appCtx.getContentResolver();
            if (deleteOnFailure) {
                try { cr.delete(mediaStoreUri, null, null); } catch (Throwable ignored) {}
            } else if (Build.VERSION.SDK_INT >= 29) {
                try {
                    ContentValues cv = new ContentValues();
                    cv.put(MediaStore.MediaColumns.IS_PENDING, 0);
                    cr.update(mediaStoreUri, cv, null, null);
                } catch (Throwable ignored) {}
            }
            mediaStoreUri = null;
        }
        if (deleteOnFailure && directFile != null) {
            try { if (directFile.exists()) directFile.delete(); } catch (Throwable ignored) {}
        }
        directFile = null;
        outputDisplayPath = null;
    }

    private static void safeReleaseRecorder(MediaRecorder mr) {
        if (mr == null) return;
        try { mr.reset(); } catch (Throwable ignored) {}
        try { mr.release(); } catch (Throwable ignored) {}
    }
}
