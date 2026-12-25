package com.tiiezhu.gamebooster;

import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.ServiceConnection;
import android.content.pm.PackageManager;
import android.os.IBinder;
import android.os.Parcel;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.lang.reflect.Method;
import java.util.concurrent.TimeUnit;
import rikka.shizuku.Shizuku;
import rikka.shizuku.ShizukuRemoteProcess;

/**
 * Integrasi nyata Shizuku API 13.1.5:
 * - checkSelfPermission / requestPermission / pingBinder
 * - Shizuku.newProcess untuk eksekusi shell sebagai uid 2000 (shell)
 * - Shizuku.bindUserService untuk verifikasi binding UserService
 */
public final class ShizukuHelper {

    public static final String MANAGER_PKG = "moe.shizuku.privileged.api";
    public static final int REQ_PERM = 2001;

    public enum State {
        NOT_INSTALLED,
        INSTALLED_NOT_RUNNING,
        RUNNING_NO_PERMISSION,
        GRANTED
    }

    public static final class Result {
        public final boolean ok;
        public final int code;
        public final String out;
        public final String err;

        Result(boolean ok, int code, String out, String err) {
            this.ok = ok; this.code = code; this.out = out; this.err = err;
        }

        public String summary() {
            StringBuilder sb = new StringBuilder();
            if (out != null && !out.trim().isEmpty()) sb.append(out.trim());
            if (err != null && !err.trim().isEmpty()) {
                if (sb.length() > 0) sb.append(" | err: ");
                sb.append(err.trim());
            }
            if (sb.length() == 0) sb.append(ok ? "OK (exit 0)" : ("exit " + code));
            return sb.toString();
        }
    }

    private static volatile Method newProcessMethod;
    private static volatile IBinder userServiceBinder;
    private static Shizuku.UserServiceArgs userServiceArgs;
    private static ServiceConnection userServiceConn;

    public static boolean isManagerInstalled(Context ctx) {
        try {
            ctx.getPackageManager().getPackageInfo(MANAGER_PKG, 0);
            return true;
        } catch (PackageManager.NameNotFoundException e) {
            return false;
        }
    }

    public static State getState(Context ctx) {
        boolean binderAlive = false;
        try { binderAlive = Shizuku.pingBinder(); } catch (Throwable ignored) {}
        if (!binderAlive) {
            return isManagerInstalled(ctx) ? State.INSTALLED_NOT_RUNNING : State.NOT_INSTALLED;
        }
        try {
            if (Shizuku.isPreV11()) return State.RUNNING_NO_PERMISSION;
            if (Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED) {
                return State.GRANTED;
            }
            return State.RUNNING_NO_PERMISSION;
        } catch (Throwable t) {
            return State.INSTALLED_NOT_RUNNING;
        }
    }

    public static boolean isGranted() {
        try {
            return Shizuku.pingBinder()
                && !Shizuku.isPreV11()
                && Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED;
        } catch (Throwable t) {
            return false;
        }
    }

    public static String statusText(Context ctx) {
        State st = getState(ctx);
        switch (st) {
            case NOT_INSTALLED:
                return "BELUM TERPASANG (install Shizuku dari Play Store)";
            case INSTALLED_NOT_RUNNING:
                return "TERPASANG, BELUM JALAN (buka Shizuku > Start via Wireless Debugging)";
            case RUNNING_NO_PERMISSION:
                return "JALAN, BELUM IZIN (ketuk 'Minta Izin Shizuku')";
            case GRANTED:
                int uid = -1, ver = -1;
                try { uid = Shizuku.getUid(); ver = Shizuku.getVersion(); } catch (Throwable ignored) {}
                return "IZIN DIBERIKAN (uid=" + uid + ", Shizuku API v" + ver + ")";
            default:
                return "Tidak diketahui";
        }
    }

    public static boolean openManager(Context ctx) {
        Intent i = ctx.getPackageManager().getLaunchIntentForPackage(MANAGER_PKG);
        if (i == null) return false;
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        ctx.startActivity(i);
        return true;
    }

    public static String requestPermission() {
        try {
            if (!Shizuku.pingBinder()) return "Shizuku belum jalan (binder tidak aktif).";
            if (Shizuku.isPreV11()) return "Versi Shizuku terlalu lama (< v11). Update Shizuku.";
            if (Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED) {
                return "Izin Shizuku sudah diberikan.";
            }
            Shizuku.requestPermission(REQ_PERM);
            return "Dialog izin Shizuku ditampilkan — pilih 'Izinkan selalu'.";
        } catch (Throwable t) {
            return "Gagal minta izin Shizuku: " + t.getMessage();
        }
    }

    /** Bind UserService (ShellUserService) via Shizuku.bindUserService. */
    public static void bindUserService(Context ctx, final Runnable onStatusChange) {
        if (!isGranted()) return;
        if (userServiceBinder != null && userServiceBinder.pingBinder()) return;
        try {
            userServiceArgs = new Shizuku.UserServiceArgs(
                new ComponentName(ctx.getPackageName(), ShellUserService.class.getName()))
                .daemon(false)
                .processNameSuffix("shell")
                .debuggable(false)
                .version(1);
            userServiceConn = new ServiceConnection() {
                @Override public void onServiceConnected(ComponentName name, IBinder service) {
                    userServiceBinder = service;
                    if (onStatusChange != null) onStatusChange.run();
                }
                @Override public void onServiceDisconnected(ComponentName name) {
                    userServiceBinder = null;
                    if (onStatusChange != null) onStatusChange.run();
                }
            };
            Shizuku.bindUserService(userServiceArgs, userServiceConn);
        } catch (Throwable ignored) {}
    }

    public static void unbindUserService() {
        try {
            if (userServiceArgs != null && userServiceConn != null && Shizuku.pingBinder()) {
                Shizuku.unbindUserService(userServiceArgs, userServiceConn, true);
            }
        } catch (Throwable ignored) {}
        userServiceBinder = null;
    }

    public static String pingUserServiceInfo() {
        IBinder b = userServiceBinder;
        if (b == null || !b.pingBinder()) return null;
        Parcel data = Parcel.obtain();
        Parcel reply = Parcel.obtain();
        try {
            b.transact(ShellUserService.TX_PING_UID, data, reply, 0);
            reply.readException();
            int uid = reply.readInt();
            int pid = reply.readInt();
            return "UserService aktif (uid=" + uid + ", pid=" + pid + ")";
        } catch (Throwable t) {
            return null;
        } finally {
            data.recycle();
            reply.recycle();
        }
    }

    /**
     * Jalankan perintah shell via Shizuku.newProcess sebagai uid 2000 (shell).
     * shortcut: Shizuku 13.1.5 menandai Shizuku.newProcess private (deprecated menuju UserService);
     * tetap dipakai via refleksi karena stabil untuk shell singkat, upgrade ke UserService penuh jika dihapus di v14+.
     */
    public static Result exec(String cmd, long timeoutMs) {
        if (cmd == null || cmd.trim().isEmpty()) {
            return new Result(false, -1, "", "Perintah kosong");
        }
        if (!isGranted()) {
            return new Result(false, -1, "", "Shizuku tidak aktif / belum diizinkan");
        }
        ShizukuRemoteProcess proc = null;
        try {
            if (newProcessMethod == null) {
                Method m = Shizuku.class.getDeclaredMethod(
                    "newProcess", String[].class, String[].class, String.class);
                m.setAccessible(true);
                newProcessMethod = m;
            }
            proc = (ShizukuRemoteProcess) newProcessMethod.invoke(
                null, new String[] { "sh", "-c", cmd }, null, null);
            String out = readAll(proc.getInputStream());
            String err = readAll(proc.getErrorStream());
            boolean done = proc.waitForTimeout(timeoutMs, TimeUnit.MILLISECONDS);
            if (!done) {
                proc.destroy();
                return new Result(false, -2, out, "Timeout (" + timeoutMs + "ms)");
            }
            int code = proc.exitValue();
            return new Result(code == 0, code, out, err);
        } catch (Throwable t) {
            Throwable cause = t.getCause() != null ? t.getCause() : t;
            return new Result(false, -1, "", cause.getClass().getSimpleName() + ": " + cause.getMessage());
        } finally {
            try { if (proc != null) proc.destroy(); } catch (Throwable ignored) {}
        }
    }

    private static String readAll(InputStream is) {
        if (is == null) return "";
        try {
            ByteArrayOutputStream bos = new ByteArrayOutputStream();
            byte[] buf = new byte[2048];
            int n;
            while ((n = is.read(buf)) > 0) bos.write(buf, 0, n);
            return bos.toString("UTF-8");
        } catch (Exception e) {
            return "";
        } finally {
            try { is.close(); } catch (Exception ignored) {}
        }
    }

    public static String pairingGuide() {
        return "=== PANDUAN PAIRING SHIZUKU (TANPA PC, WIRELESS DEBUGGING) ===\n" +
            "1. Install Shizuku dari Play Store (paket: moe.shizuku.privileged.api).\n" +
            "2. Buka Pengaturan HP > Tentang Ponsel > ketuk Nomor Bentukan 7x (aktifkan Opsi Pengembang).\n" +
            "3. Buka Opsi Pengembang > aktifkan 'Debugging Nirkabel' (Wireless Debugging) — butuh tersambung Wi-Fi.\n" +
            "4. Buka Shizuku > ketuk 'Pairing' > 'Opsi Pengembang' > masuk ke 'Debugging Nirkabel' > 'Pasangkan perangkat dengan kode pemasangan'.\n" +
            "5. Tarik panel notifikasi, masukkan kode 6 digit di notifikasi Shizuku.\n" +
            "6. Kembali ke Shizuku > ketuk 'Start' sampai status 'Shizuku sedang berjalan'.\n" +
            "7. Kembali ke LingXuan > ketuk 'Minta Izin Shizuku' > pilih 'Izinkan selalu' > ketuk 'Tes Shell (id)'.\n" +
            "Catatan jujur: Shizuku berhenti tiap HP direstart. Setelah restart, cukup buka Shizuku > Start lagi (tanpa pairing ulang jika Wi-Fi aktif).";
    }
}
