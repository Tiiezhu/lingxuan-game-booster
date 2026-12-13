package com.tiiezhu.gamebooster;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.content.pm.Signature;
import android.content.pm.SigningInfo;
import android.os.Build;
import android.os.Debug;
import android.widget.Toast;
import java.io.BufferedReader;
import java.io.FileReader;
import java.security.MessageDigest;
import java.util.Locale;

// Pemeriksaan integritas tanda tangan APK dan deteksi debugger client-side untuk Sound Radar.
public final class AppGuard {

    private AppGuard() {}

    private static volatile boolean tampered = false;
    private static volatile boolean debuggerAttached = false;

    // Spesifikasi dan fungsi murni agar bisa diuji SelfCheck tanpa runtime Android.
    public static final class Spec {
        public static final String PINNED_CERT_SHA256 =
            "5b3dc23bb883c2356d3679c9fbac6a74a1cfddc30386a3a39524c9f1543e3245";
        public static final String DIALOG_TAMPERED_TITLE = "APK ini bukan build resmi LingXuan";
        public static final String DIALOG_TAMPERED_BODY =
            "Tanda tangan APK tidak cocok dengan build resmi LingXuan. "
            + "Aplikasi tetap bisa dipakai, tetapi Sound Radar dinonaktifkan selama sesi ini.";
        public static final String MSG_DEBUGGER =
            "Debugger terdeteksi, Sound Radar dinonaktifkan sementara";
        public static final String MSG_BLOCKED =
            "Sound Radar dinonaktifkan: build tidak terverifikasi atau debugger aktif";

        public static String sha256Hex(byte[] data) {
            if (data == null || data.length == 0) return "";
            try {
                MessageDigest md = MessageDigest.getInstance("SHA-256");
                byte[] digest = md.digest(data);
                char[] hex = "0123456789abcdef".toCharArray();
                char[] out = new char[digest.length * 2];
                for (int i = 0; i < digest.length; i++) {
                    int v = digest[i] & 0xFF;
                    out[i * 2] = hex[v >>> 4];
                    out[i * 2 + 1] = hex[v & 0x0F];
                }
                return new String(out);
            } catch (Exception e) {
                return "";
            }
        }

        // Parse nilai TracerPid dari isi /proc/self/status; baris hilang atau rusak -> 0.
        public static int parseTracerPid(String procSelfStatusContent) {
            if (procSelfStatusContent == null || procSelfStatusContent.isEmpty()) return 0;
            String[] lines = procSelfStatusContent.split("\n");
            for (String line : lines) {
                if (line == null) continue;
                String trimmed = line.trim();
                if (trimmed.startsWith("TracerPid:")) {
                    String val = trimmed.substring("TracerPid:".length()).trim();
                    try {
                        int pid = Integer.parseInt(val);
                        return pid > 0 ? pid : 0;
                    } catch (NumberFormatException e) {
                        return 0;
                    }
                }
            }
            return 0;
        }

        public static boolean isDebuggerAttached(boolean isDebuggerConnected, int tracerPid) {
            return isDebuggerConnected || tracerPid > 0;
        }

        // Perbandingan waktu-konstan untuk memeriksa sertifikat penandatangan.
        public static boolean constantTimeEquals(String a, String b) {
            if (a == null || b == null || a.length() != b.length()) return false;
            int diff = 0;
            for (int i = 0; i < a.length(); i++) {
                diff |= (a.charAt(i) ^ b.charAt(i));
            }
            return diff == 0;
        }

        public static boolean isExpectedCert(String actualSha256Hex) {
            if (actualSha256Hex == null || actualSha256Hex.length() != PINNED_CERT_SHA256.length()) {
                return false;
            }
            return constantTimeEquals(
                actualSha256Hex.toLowerCase(Locale.US), PINNED_CERT_SHA256);
        }
    }

    @SuppressWarnings("deprecation")
    public static String getSigningCertSha256Hex(Context ctx) {
        if (ctx == null) return "";
        try {
            PackageManager pm = ctx.getPackageManager();
            if (pm == null) return "";
            String pkg = ctx.getPackageName();
            if (Build.VERSION.SDK_INT >= 28) {
                PackageInfo pi = pm.getPackageInfo(pkg, PackageManager.GET_SIGNING_CERTIFICATES);
                SigningInfo si = pi != null ? pi.signingInfo : null;
                Signature[] sigs = si != null ? si.getApkContentsSigners() : null;
                if (sigs != null && sigs.length > 0 && sigs[0] != null) {
                    return Spec.sha256Hex(sigs[0].toByteArray());
                }
                return "";
            } else {
                PackageInfo pi = pm.getPackageInfo(pkg, PackageManager.GET_SIGNATURES);
                Signature[] sigs = pi != null ? pi.signatures : null;
                if (sigs != null && sigs.length > 0 && sigs[0] != null) {
                    return Spec.sha256Hex(sigs[0].toByteArray());
                }
                return "";
            }
        } catch (Throwable t) {
            return "";
        }
    }

    private static int readTracerPidLive() {
        BufferedReader br = null;
        try {
            br = new BufferedReader(new FileReader("/proc/self/status"));
            String line;
            while ((line = br.readLine()) != null) {
                if (line.startsWith("TracerPid:")) {
                    return Spec.parseTracerPid(line);
                }
            }
        } catch (Throwable ignored) {
        } finally {
            if (br != null) {
                try { br.close(); } catch (Exception ignored) {}
            }
        }
        return 0;
    }

    private static boolean checkDebuggerLive() {
        boolean connected = false;
        try {
            connected = Debug.isDebuggerConnected();
        } catch (Throwable ignored) {}
        int tracerPid = readTracerPidLive();
        boolean attached = Spec.isDebuggerAttached(connected, tracerPid);
        debuggerAttached = attached;
        return attached;
    }

    // Dipanggil sekali di awal MainActivity.onCreate sebelum UI dibangun.
    public static void checkOnLaunch(Activity activity) {
        if (activity == null) return;
        String certHex = getSigningCertSha256Hex(activity);
        if (!Spec.isExpectedCert(certHex)) {
            tampered = true;
            OverlayService.recordLog("[PERINGATAN] AppGuard: " + Spec.DIALOG_TAMPERED_TITLE + ".");
            if (!activity.isFinishing()) {
                try {
                    new AlertDialog.Builder(activity)
                        .setTitle(Spec.DIALOG_TAMPERED_TITLE)
                        .setMessage(Spec.DIALOG_TAMPERED_BODY)
                        .setPositiveButton("Mengerti", null)
                        .show();
                } catch (Throwable ignored) {}
            }
        }
        if (checkDebuggerLive()) {
            OverlayService.recordLog("[PERINGATAN] AppGuard: " + Spec.MSG_DEBUGGER + ".");
            try {
                Toast.makeText(activity, Spec.MSG_DEBUGGER, Toast.LENGTH_LONG).show();
            } catch (Throwable ignored) {}
        }
    }

    // Tampered bersifat sticky selama proses hidup; status debugger dicek ulang tiap panggilan.
    public static boolean isLockedFeatureBlocked() {
        boolean dbg = checkDebuggerLive();
        return tampered || dbg;
    }

    public static boolean isTampered() {
        return tampered;
    }

    public static boolean isDebuggerDetected() {
        return debuggerAttached;
    }
}
