package com.tiiezhu.gamebooster;

import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.service.quicksettings.Tile;
import android.service.quicksettings.TileService;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Quick Settings Tile LingXuan (No. 7): satu ketuk menjalankan Boost cepat (BOOST + Game Mode + overlay
 * untuk game terakhir dimainkan, atau BOOST + Game Mode saja bila belum ada game terakhir),
 * atau Stop Booster bila sudah aktif.
 */
public class BoostTileService extends TileService {

    public static final class Spec {
        public static final String CARD_TITLE = "Tile Panel Cepat (Quick Settings)";
        public static final String TILE_LABEL = "LingXuan Boost";
        public static final String BTN_ADD_TILE = "Tambah Tile ke Panel Cepat";
        public static final String HONEST_NOTE =
            "Tile harus ditambahkan manual oleh user ke panel cepat Android. "
            + "Satu ketuk menjalankan Boost cepat untuk game terakhir (atau BOOST + Game Mode saja bila belum ada game terakhir), "
            + "atau Stop Booster bila sudah aktif.";
        public static final String MANUAL_GUIDE =
            "Tarik panel notifikasi dua kali, ketuk ikon Edit (pensil), lalu seret tile 'LingXuan Boost' ke panel cepat.";

        public static boolean isBoosterActive(boolean gmActive, boolean hudRunning, boolean assistantRunning) {
            return gmActive || hudRunning || assistantRunning;
        }

        public static String formatSubtitle(boolean active, String activeGame, String lastGame) {
            if (active) {
                if (activeGame != null && !activeGame.trim().isEmpty()) {
                    return "Aktif · " + activeGame.trim();
                }
                return "Aktif";
            }
            if (lastGame != null && !lastGame.trim().isEmpty()) {
                return "Siap · " + lastGame.trim();
            }
            return "Ketuk untuk Boost";
        }
    }

    private final AtomicBoolean busy = new AtomicBoolean(false);
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    @Override
    public void onStartListening() {
        super.onStartListening();
        refreshTileState();
    }

    @Override
    public void onTileAdded() {
        super.onTileAdded();
        refreshTileState();
    }

    @Override
    public void onClick() {
        super.onClick();
        if (!busy.compareAndSet(false, true)) return;
        final Context appCtx = getApplicationContext();
        final SharedPreferences prefs = appCtx.getSharedPreferences("gamebooster", Context.MODE_PRIVATE);
        final boolean currentlyActive = Spec.isBoosterActive(
            prefs.getBoolean("gm_active", false),
            OverlayService.hudRunning,
            OverlayService.assistantRunning);

        new Thread(new Runnable() {
            @Override public void run() {
                try {
                    if (currentlyActive) {
                        runTileStopSync(appCtx);
                    } else {
                        runTileBoostSync(appCtx);
                    }
                } finally {
                    busy.set(false);
                    mainHandler.post(new Runnable() {
                        @Override public void run() { refreshTileState(); }
                    });
                }
            }
        }).start();
    }

    private static void runTileBoostSync(Context ctx) {
        SharedPreferences prefs = ctx.getSharedPreferences("gamebooster", Context.MODE_PRIVATE);
        String lastGame = prefs.getString(OverlayService.PanelSpec.PREF_LAST_GAME, "");
        String lastPkg = prefs.getString(OverlayService.PanelSpec.PREF_LAST_PKG, "");
        boolean hasLastGame = lastPkg != null && !lastPkg.trim().isEmpty();

        String profId = hasLastGame
            ? prefs.getString("game_prof_" + lastPkg, prefs.getString("active_profile", "seimbang"))
            : prefs.getString("active_profile", "seimbang");
        Games.Profile prof = CustomProfiles.profileById(prefs, profId);

        String boostRes = OverlayService.runQuickBoostSync(ctx, hasLastGame ? lastPkg : "");
        OverlayService.recordLog("[TILE] " + boostRes);

        if (hasLastGame) {
            OverlayService.setBrightFullLock(ctx, true);
        }
        List<String> profLines = OverlayService.applyProfileSync(ctx, prof, hasLastGame ? lastPkg : "");
        for (String l : profLines) OverlayService.recordLog(l);

        List<String> gmLines = OverlayService.enableGameModeAutoSync(ctx);
        for (String l : gmLines) OverlayService.recordLog(l);

        long nowMs = System.currentTimeMillis();
        if (hasLastGame) {
            String displayName = (lastGame != null && !lastGame.trim().isEmpty()) ? lastGame.trim() : lastPkg;
            String volMsg = OverlayService.applyMediaVolumeForGameSync(ctx, lastPkg, displayName);
            if (volMsg != null && !volMsg.isEmpty()) OverlayService.recordLog(volMsg);
            prefs.edit()
                .putString(OverlayService.PanelSpec.PREF_ACTIVE_GAME, displayName)
                .putLong(GameStats.PREF_SESSION_START_MS, nowMs)
                .putString(GameStats.PREF_SESSION_PKG, lastPkg)
                .putString(GameStats.PREF_SESSION_PROFILE, prof.label)
                .apply();
            if (Build.VERSION.SDK_INT < 23 || Settings.canDrawOverlays(ctx)) {
                startOverlayAction(ctx, OverlayService.ACTION_HUD_ASSISTANT_ON);
                OverlayService.recordLog("[TILE] Boost cepat + Game Mode + overlay aktif untuk " + displayName + ".");
            } else {
                OverlayService.recordLog("[TILE] Boost cepat + Game Mode aktif untuk " + displayName
                    + " (overlay dilewati: izin SYSTEM_ALERT_WINDOW belum diberikan).");
            }
        } else {
            prefs.edit().putString(OverlayService.PanelSpec.PREF_ACTIVE_GAME, "").apply();
            OverlayService.recordLog("[TILE] Belum ada game terakhir: menjalankan BOOST + Game Mode saja.");
        }
    }

    private static void runTileStopSync(Context ctx) {
        List<String> lines = OverlayService.restoreGameModeSync(ctx);
        for (String l : lines) OverlayService.recordLog(l);
        if (OverlayService.hudRunning || OverlayService.assistantRunning
                || OverlayService.crosshairRunning || OverlayService.screenRecordingRunning
                || OverlayService.viewModeRunning || OverlayService.soundRadarRunning
                || OverlayService.ipadWatchRunning) {
            try {
                Intent stop = new Intent(ctx, OverlayService.class);
                stop.setAction(OverlayService.ACTION_STOP_ALL);
                ctx.startService(stop);
            } catch (Exception ignored) {}
        }
        OverlayService.recordLog("[TILE] Stop Booster selesai dan pengaturan dikembalikan.");
    }

    private static void startOverlayAction(Context ctx, String action) {
        try {
            Intent i = new Intent(ctx, OverlayService.class);
            i.setAction(action);
            if (Build.VERSION.SDK_INT >= 26) ctx.startForegroundService(i);
            else ctx.startService(i);
        } catch (Exception e) {
            OverlayService.recordLog("[TILE] Gagal mulai overlay (" + action + "): " + e.getMessage());
        }
    }

    private void refreshTileState() {
        Tile tile = getQsTile();
        if (tile == null) return;
        SharedPreferences prefs = getSharedPreferences("gamebooster", MODE_PRIVATE);
        boolean active = Spec.isBoosterActive(
            prefs.getBoolean("gm_active", false),
            OverlayService.hudRunning,
            OverlayService.assistantRunning);
        String activeGame = prefs.getString(OverlayService.PanelSpec.PREF_ACTIVE_GAME, "");
        String lastGame = prefs.getString(OverlayService.PanelSpec.PREF_LAST_GAME, "");
        tile.setState(active ? Tile.STATE_ACTIVE : Tile.STATE_INACTIVE);
        tile.setLabel(Spec.TILE_LABEL);
        if (Build.VERSION.SDK_INT >= 29) {
            tile.setSubtitle(Spec.formatSubtitle(active, activeGame, lastGame));
        }
        try {
            tile.updateTile();
        } catch (Throwable ignored) {}
    }

    public static void requestListeningState(Context ctx) {
        if (ctx == null) return;
        try {
            TileService.requestListeningState(ctx, new ComponentName(ctx, BoostTileService.class));
        } catch (Throwable ignored) {}
    }
}
