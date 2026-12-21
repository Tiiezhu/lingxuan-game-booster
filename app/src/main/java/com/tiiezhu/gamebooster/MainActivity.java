package com.tiiezhu.gamebooster;

import android.Manifest;
import android.animation.ObjectAnimator;
import android.animation.PropertyValuesHolder;
import android.animation.TimeInterpolator;
import android.animation.ValueAnimator;
import android.app.Activity;
import android.app.ActivityManager;
import android.app.AlertDialog;
import android.app.StatusBarManager;
import android.app.TimePickerDialog;
import android.content.BroadcastReceiver;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.ComponentName;
import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.content.pm.ActivityInfo;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.content.res.ColorStateList;
import android.database.Cursor;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.Icon;
import android.graphics.drawable.LayerDrawable;
import android.graphics.drawable.RippleDrawable;
import android.media.projection.MediaProjectionManager;
import android.net.ConnectivityManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.os.Handler;
import android.os.Looper;
import android.os.PowerManager;
import android.provider.DocumentsContract;
import android.provider.MediaStore;
import android.provider.Settings;
import android.text.Editable;
import android.text.InputFilter;
import android.text.InputType;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.util.DisplayMetrics;
import android.view.Display;
import android.view.DisplayCutout;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowInsets;
import android.view.WindowManager;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.PathInterpolator;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.CompoundButton;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.Spinner;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.TimePicker;
import android.widget.Toast;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;
import rikka.shizuku.Shizuku;

/**
 * LingXuan (凌玄) - Game Booster Android universal untuk semua smartphone, non-root + Shizuku 13.1.5 - Tiiezhu
 * Landscape + AI Unslop + Pusat Keamanan + Bypass Charging jujur.
 * UI programmatic tunggal tanpa XML: sidebar kiri 240dp terkelompok + 5 panel konten.
 */
public class MainActivity extends Activity {

    private static final int REQ_TREE = 1001;
    private static final int REQ_NOTIF = 1002;
    private static final int REQ_AUDIO = 1003;
    private static final int REQ_MEDIA_PROJECTION = 1004;
    private static final int REQ_AUDIO_RADAR = 1005;
    private static final int REQ_AUDIO_CALIB = 1006;
    private static final int REQ_AUDIO_LIVE_TEST = 1007;
    private static final int REQ_IMPORT_PROFILE = 1008;
    private static final int PROJ_TARGET_NONE = 0;
    private static final int PROJ_TARGET_RADAR = 2;
    private static final int PROJ_TARGET_RECORD = 3;
    private static final int PROJ_TARGET_CALIBRATE = 4;
    private static final String PLAY_STORE_PKG = "com.android.vending";
    private static final int MIN_BRIGHT = 10;
    private static final int MAX_BRIGHT = 255;

    private static final int PANEL_HOME = 0;
    private static final int PANEL_BOOST = 1;
    private static final int PANEL_TOOLS = 2;
    private static final int PANEL_SETTINGS = 3;
    private static final int PANEL_ABOUT = 4;
    private static final int PANEL_GUIDE = 5;
    private static final int SIDEBAR_PANEL_COUNT = 5;
    private static final int PANEL_COUNT = 6;
    private static final String[] MENU_LABELS = new String[] {
        "Home", "Boost", "Tools", "Settings", "About"
    };

    private static final int C_BG = ThemeSpec.BG;
    private static final int C_SHADOW = ThemeSpec.BG_DEEP;
    private static final int C_CARD = ThemeSpec.CARD;
    private static final int C_CHARCOAL = ThemeSpec.CHARCOAL;
    private static final int C_GOLD = ThemeSpec.ACCENT;
    private static final int C_GOLD_GLOW = ThemeSpec.ACCENT_GLOW;
    private static final int C_TEXT = ThemeSpec.TEXT;
    private static final int C_SECONDARY = ThemeSpec.TEXT_SECONDARY;
    private static final int C_MUTED = ThemeSpec.TEXT_MUTED;
    private static final int C_GREEN = ThemeSpec.STATUS_OK;
    private static final int C_RED = ThemeSpec.STATUS_DANGER;
    private static final int C_BORDER = ThemeSpec.HAIRLINE;
    private static final int C_BORDER_STRONG = ThemeSpec.BORDER_STRONG;
    private static final int C_DANGER_BG = ThemeSpec.DANGER_BG;

    private static final int BTN_GOLD = 0;
    private static final int BTN_CHARCOAL = 1;
    private static final int BTN_GOLD_OUTLINE = 2;
    private static final int BTN_DANGER = 3;
    private static final int BTN_DISABLED = 4;

    private SharedPreferences prefs;
    private LingXuanBackgroundView bgView;
    private LingXuanRingView ringView;
    private LingXuanSplashView splashView;
    private SparklineView sparklineView;
    private final ScrollView[] panelScrolls = new ScrollView[PANEL_COUNT];
    private final LinearLayout[] panelRoots = new LinearLayout[PANEL_COUNT];
    private final boolean[] panelStaggered = new boolean[PANEL_COUNT];
    private final LinearLayout[] navRows = new LinearLayout[SIDEBAR_PANEL_COUNT];
    private final View[] navBars = new View[SIDEBAR_PANEL_COUNT];
    private final NavIconDrawable[] navIcons = new NavIconDrawable[SIDEBAR_PANEL_COUNT];
    private final TextView[] navTexts = new TextView[SIDEBAR_PANEL_COUNT];
    private ObjectAnimator boostBtnPulseAnim;
    private int activePanel = PANEL_HOME;
    private int guideReturnPanel = PANEL_HOME;
    private EditText guideSearchInput;
    private Button guideClearSearchBtn;
    private TextView guideCountView;
    private LinearLayout guidePermCard;
    private LinearLayout guideListHost;
    private final Set<String> expandedGuideKeys = new HashSet<String>();

    private TextView optimizedPill, ringBasisView;
    private TextView homeFpsLabel, homeFpsVal, homePingVal, homeCpuVal, homeRamVal, homeRamDetail;
    private TextView homeFeatureNote, homeTurboSub, homeRamSub, homeNetSub, homeFpsSub;
    private TextView homeCardGmState, homeCardJunkState, homeCardTempVal, homeCardTempStatus, homeCardBatSaverState;
    private TextView dashLastPlayed, dashBoosterStatus;
    private TextView permStatusView, reducedMotionView;
    private Switch swBypassCharging;
    private final Button[] bypassLimitBtns = new Button[BypassCharging.Spec.LIMIT_OPTIONS.length];
    private TextView bypassLiveStatus, bypassAlertBanner, bypassSysfsView;
    private Switch swBypassAuto;
    private TextView bypassSupportView, bypassStateView;
    private Button bypassTestBtn;
    private volatile boolean bypassBusy = false;
    private Switch swAutoBatSaver;
    private TextView autoBatLiveStatus, autoBatBanner;
    private boolean updatingAutoBatUi = false;
    private volatile boolean autoBatBusy = false;
    private Switch swGmSchedule;
    private Button schedStartBtn, schedEndBtn;
    private final Button[] schedDayBtns = new Button[7];
    private TextView schedStatusView;
    private boolean updatingSchedUi = false;
    private volatile boolean schedBusy = false;
    private Switch swGmDataSaver;
    private TextView gmDataSaverStatus;
    private boolean updatingDataSaverUi = false;
    private Switch swFpsDropAlert;
    private final Button[] fpsDropThrBtns = new Button[Automation.FpsDropMonitor.THRESHOLD_OPTIONS.length];
    private TextView fpsDropStatusView;
    private boolean updatingFpsDropUi = false;
    private TextView boostAppPolicySummary, appPolicySummaryView, appPolicyConflictBanner;
    private EditText appPolicyFilterInput;
    private Button appPolicyLoadBtn;
    private LinearLayout appPolicyListBox;
    private final List<AppPolicyEntry> installedAppEntries = new ArrayList<AppPolicyEntry>();
    private boolean appPolicyLoaded = false;
    private boolean appPolicyLoading = false;
    // v2.5.0 — Statistik & lanjutan (No. 17, 26, 27, 30, 21, 40)
    private SparklineView pingSparkline;
    private TextView pingStatusView;
    private final GameStats.PingHistory pingHistory = new GameStats.PingHistory();
    private int lastPushedPing = -1;
    private TextView statsStatusView;
    private Switch swJunkClean;
    private boolean updatingJunkCleanUi = false;
    private TextView tournamentStatusView, tournamentCountdownView;
    private Button tournamentBtn;
    private final Button[] tournamentDurBtns = new Button[GameStats.Tournament.DURATION_OPTIONS_MIN.length];
    private int selectedTournamentDurMin = GameStats.Tournament.DEFAULT_DURATION_MIN;
    private boolean updatingTournamentUi = false;
    private volatile boolean tournamentBusy = false;
    private Spinner dpiGameSpinner;
    private final Button[] dpiOptionBtns = new Button[GameStats.DpiPerGame.DPI_OPTIONS.length];
    private TextView dpiStatusView;
    private int selectedDpiGameIdx = 1;
    // v2.7.0 — Profil kustom, Pulihkan Semua, Pengingat isi daya, Volume media per game
    private LinearLayout customProfilesBox;
    private TextView boostBatteryNoteView;
    private Button restoreAllBtn;
    private volatile boolean restoreAllBusy = false;
    private Spinner mediaVolGameSpinner;
    private SeekBar mediaVolSeek;
    private TextView mediaVolStatusView;
    private int selectedMediaVolGameIdx = 1;
    private boolean updatingMediaVolUi = false;
    // v2.8.0 — Otomatisasi & Launcher (No. 43, 49, 50, 88, 82, 85, 87)
    private Switch swAutoBoostExt, swChargingPerf, swSysPowerSave;
    private TextView autoBoostStatusView, chargingPerfStatusView, sysPowerSaveStatusView;
    private Button autoBoostPermBtn;
    private boolean updatingAutoBoostUi = false;
    private boolean updatingChargingPerfUi = false;
    private boolean updatingSysPowerSaveUi = false;
    // v2.9.0: Jaringan & Alat (No. 56, 63, 64, 67, 68, 78, 89)
    private volatile boolean activityDestroyed = false;
    private Button gamePingBtn;
    private TextView gamePingResultView;
    private volatile boolean gamePingBusy = false;
    private Button speedTestBtn;
    private TextView speedTestResultView;
    private volatile boolean speedTestBusy = false;
    private Switch swAutoJunkSched;
    private Button autoJunkTimeBtn;
    private final Button[] autoJunkDayBtns = new Button[7];
    private TextView autoJunkStatusView;
    private boolean updatingAutoJunkUi = false;
    private volatile boolean autoJunkEvalBusy = false;
    private Button langIdBtn, langEnBtn;
    private TextView langStatusView;
    private TextView aboutUpdateStatusVal;
    private Button aboutUpdateCheckBtn;
    private volatile boolean updateCheckBusy = false;
    private TextView heavyUsageStatusView;
    private Button heavyUsagePermBtn, heavyUsageRefreshBtn;
    private LinearLayout heavyUsageListBox;
    private volatile boolean heavyUsageBusy = false;
    private boolean heavyUsageLoaded = false;
    // v2.10.0: Rekam layar panel (28), Quick Settings Tile (7), Kalibrasi Sound Radar (10), Riwayat Notifikasi (37)
    private TextView qsTileStatusView;
    private Button qsTileAddBtn;
    private TextView radarCalibStatusView;
    private Button radarCalibStartBtn, radarCalibApplyBtn;
    private TextView notifHistStatusView;
    private Button notifHistPermBtn, notifHistClearBtn;
    private LinearLayout notifHistListBox;
    private int launcherBuildGen = 0;
    private volatile boolean gameDetectScanBusy = false;
    private boolean gameDetectDialogShowing = false;
    private final Set<String> sessionSkippedDetectedPkgs = new HashSet<String>();
    private boolean powerSaveReceiverRegistered = false;
    private final BroadcastReceiver powerSaveReceiver = new BroadcastReceiver() {
        @Override public void onReceive(Context context, Intent intent) {
            refreshSystemPowerSaveUi();
            updateAutoBatterySaverLive(SysStats.readBattery(MainActivity.this));
        }
    };
    // v2.15.0 (No. 106): perubahan Penghemat Data sistem Android.
    private boolean restrictReceiverRegistered = false;
    private final BroadcastReceiver restrictReceiver = new BroadcastReceiver() {
        @Override public void onReceive(Context context, Intent intent) {
            evaluateSystemDataSaverLive();
            refreshSysDataSaverUi();
        }
    };
    private TextView securityPermListView, securityCheckResultView;
    private Button securityCheckBtn;
    private boolean updatingBypassUi = false;
    private boolean chargeAlertSentInCycle = false;
    private boolean sysfsProbed = false;
    private String cachedSysfsPath = null;
    private boolean batteryReceiverRegistered = false;
    private final BroadcastReceiver batteryReceiver = new BroadcastReceiver() {
        @Override public void onReceive(Context context, Intent intent) {
            if (intent == null) return;
            String act = intent.getAction();
            if (Intent.ACTION_POWER_DISCONNECTED.equals(act)) {
                chargeAlertSentInCycle = false;
                log("[INFO] Charger dicabut");
            } else if (Intent.ACTION_POWER_CONNECTED.equals(act)) {
                log("[INFO] Charger tersambung");
            }
            SysStats.BatteryInfo b = Intent.ACTION_BATTERY_CHANGED.equals(act)
                ? SysStats.parseBatteryIntent(intent)
                : SysStats.readBattery(MainActivity.this);
            updateBypassChargingLive(b);
            updateAutoBatterySaverLive(b);
        }
    };

    private static final class AppPolicyEntry {
        final String pkg;
        final String label;
        final Drawable icon;
        AppPolicyEntry(String pkg, String label, Drawable icon) {
            this.pkg = pkg;
            this.label = label;
            this.icon = icon;
        }
    }
    private Switch swTurbo, swRamCleaner, swNetOpt, swFpsBoost;
    private boolean updatingHomeToggles = false;
    private boolean ramCleanerActive = false;
    private boolean netOptActive = false;
    private boolean fpsBoostActive = false;
    private boolean fpsHudRequested = false;
    private Runnable fpsHudCheckTask = null;
    private boolean boostDoneOnce = false;
    private String lastJunkStatus = "";
    private String lastRamCleanerSummary = "";

    private TextView boostStatus, ramOptStatus, profileStatus, gameModeStatus, gmBrightLabel, overlayStatus, crosshairStatus, voiceStatus, shizukuStatus, launcherStatus;
    private TextView ipadViewStatus, ipadModeNote;
    private Button ipadApplyBtn, ipadRestoreBtn, ipadShizukuBtn;
    private final Button[] ipadModeBtns = new Button[IpadView.Spec.MODES.length];
    private String selectedIpadModeId = IpadView.Spec.MODE_4_3;
    private int selectedIpadGameIdx = 0;
    private boolean ipadBusy = false;
    // v2.16.0: Mode View (filter visual, tanpa PIN), Thermal Override (Shizuku), Bekukan Bloatware (Shizuku), Pendingin Otomatis
    private TextView viewModeStatus, viewModeIntensityLabel;
    private Button viewModeToggleBtn;
    private final Button[] viewModePresetBtns = new Button[ViewModeOverlayView.Spec.PRESET_IDS.length];
    private SeekBar viewModeIntensitySeek;
    private Switch swThermalOverride, swAutoCooler;
    private TextView thermalOverrideStatusView, autoCoolerStatusView, bloatFreezeStatusView;
    private final Button[] autoCoolerThrBtns = new Button[Automation.AutoCooler.THRESHOLD_OPTIONS.length];
    private LinearLayout bloatFreezeListBox;
    private Button bloatUnfreezeAllBtn;
    private boolean updatingThermalOverrideUi = false;
    private boolean updatingAutoCoolerUi = false;
    private volatile boolean bloatFreezeBusy = false;
    private volatile boolean mainThermalSafetyBusy = false;
    private SoundRadarView toolsRadarView;
    private TextView soundRadarStatus, soundRadarSensLabel, soundRadarCalibRecView, soundRadarMeterLabel, soundRadarStepLogView;
    private ProgressBar soundRadarMeterBar;
    private Button soundRadarBtn;
    private SeekBar soundRadarSensSeek;
    private Switch swSystemBoost;
    private TextView systemBoostStatusView;
    private boolean updatingSystemBoostUi = false;
    // v2.13.0: Tes Live Terpadu (No. 91), Pengingat Cabut Charger 100% (No. 99),
    // Hapus Cache Internal Mingguan (No. 137), Suhu beku saat Game Mode nonaktif (No. 128)
    private Switch swFullChargeRemind, swWeeklyCacheClean;
    private TextView fullChargeStatusView, weeklyCacheStatusView;
    private boolean updatingFullChargeUi = false;
    private boolean updatingWeeklyCacheUi = false;
    // v2.14.0: Launcher, Profil & Statistik (No. 105, 107, 108, 111, 115, 118, 124)
    private Switch swStatsPrune;
    private TextView statsPruneStatusView;
    private boolean updatingStatsPruneUi = false;
    // v2.15.0: Panel & Otomatisasi (No. 101, 106, 114, 120, 125)
    private Switch swSysDataSaver, swAutoUpdateCheck, swNotifPrune, swNotifFilter;
    private TextView sysDataSaverStatusView, autoUpdateCheckStatusView, notifPruneStatusView;
    private boolean updatingSysDataSaverUi = false;
    private boolean updatingAutoUpdateCheckUi = false;
    private boolean updatingNotifPruneUi = false;
    private boolean updatingNotifFilterUi = false;
    private TextView notifFilterStatusView;
    private LinearLayout notifFilterListBox;
    private EditText notifFilterInput;
    private Button notifFilterLoadBtn;
    private TextView aboutUpdateBannerView;
    private TextView milestonesStatusView;
    private LinearLayout staleGamesBox;
    private Spinner launcherSortSpinner;
    private int launcherSortMode = 0; // 0 = Nama (A-Z), 1 = Ukuran (terbesar dulu)
    private final Map<String, Long> launcherSizeBytesByPkg = new HashMap<String, Long>();
    private final Map<String, Boolean> launcherSizeTotalByPkg = new HashMap<String, Boolean>();
    private final Map<String, Long> launcherDataBytesByPkg = new HashMap<String, Long>();
    private int launcherSizeCacheVersion = 0;
    private int launcherBuiltWithSizeVersion = -1;
    private TextView liveTestStatusView;
    private Button liveTestRunBtn;
    private LinearLayout liveTestListBox;
    private boolean liveTestRunning = false;
    private float frozenTempC = -1f;
    private int pendingProjectionTarget = PROJ_TARGET_NONE;
    private TextView chSizeLabel, chThickLabel, chAlphaLabel;
    private TextView fpsGameInfo, logView;
    private TextView aboutRamVal, aboutDisplayVal, aboutBatteryVal, aboutStorageVal;
    private TextView aboutApkSizeVal, aboutSelfRamVal, aboutAppVerVal;
    private LinearLayout ramAppsBox, fpsActionBox, launcherBox;
    private Button homeBoostBtn, homeAssistantBtn, boostBtn, overlayBtn, assistantBtn, crosshairBtn, crosshairEditBtn, shizukuPermBtn, shizukuTestBtn, cacheBtn, ramTrimBtn;
    private Button voiceRecBtn, voicePlayBtn;
    private SeekBar gmBrightSeek, chSizeSeek, chThickSeek, chAlphaSeek;
    private final Button[] chShapeBtns = new Button[CrosshairView.SHAPE_LABELS.length];
    private final Button[] chColorBtns = new Button[CrosshairView.COLOR_LABELS.length];
    private final Button[] profileBtns = new Button[Games.PROFILES.length];
    private final Button[] voiceEffectBtns = new Button[VoiceChanger.Dsp.EFFECT_LABELS.length];
    private boolean reducedMotion = false;
    private boolean boostBusy = false;

    private final List<SysStats.RamApp> scannedRamApps = new ArrayList<SysStats.RamApp>();
    private final Set<String> selectedRamPkgs = new HashSet<String>();
    private final VoiceChanger voiceChanger = new VoiceChanger();
    private short[] recordedPcm = null;
    private int recordedSampleRate = 44100;
    private int selectedVoiceEffect = VoiceChanger.EFFECT_CHIPMUNK;
    private String lastSavedVoiceInfo = "";

    private final Handler uiHandler = new Handler(Looper.getMainLooper());
    private final SysStats.CpuSampler cpuSampler = new SysStats.CpuSampler();
    private volatile int cachedCpu = -2;
    private volatile int cachedPing = -1;
    private volatile boolean bgSampleBusy = false;
    private int dashTick = 0;

    private int selectedFpsGameIdx = 1; // Default: PUBG Mobile Flash
    private int pendingSafGameIdx = -1;
    private int lastChosenFps = 60;

    private final Shizuku.OnBinderReceivedListener binderReceivedListener = new Shizuku.OnBinderReceivedListener() {
        @Override public void onBinderReceived() {
            uiHandler.post(new Runnable() {
                @Override public void run() {
                    if (ShizukuHelper.isGranted()) {
                        ShizukuHelper.bindUserService(MainActivity.this, new Runnable() {
                            @Override public void run() { uiHandler.post(new Runnable() {
                                @Override public void run() { refreshShizukuUi(); }
                            }); }
                        });
                    }
                    refreshShizukuUi();
                    log("Shizuku binder terhubung.");
                }
            });
        }
    };

    private final Shizuku.OnBinderDeadListener binderDeadListener = new Shizuku.OnBinderDeadListener() {
        @Override public void onBinderDead() {
            uiHandler.post(new Runnable() {
                @Override public void run() {
                    refreshShizukuUi();
                    log("Shizuku binder terputus (layanan Shizuku berhenti).");
                }
            });
        }
    };

    private final Shizuku.OnRequestPermissionResultListener permResultListener =
        new Shizuku.OnRequestPermissionResultListener() {
            @Override public void onRequestPermissionResult(int requestCode, int grantResult) {
                final boolean granted = (grantResult == PackageManager.PERMISSION_GRANTED);
                uiHandler.post(new Runnable() {
                    @Override public void run() {
                        if (granted) {
                            ShizukuHelper.bindUserService(MainActivity.this, new Runnable() {
                                @Override public void run() { uiHandler.post(new Runnable() {
                                    @Override public void run() { refreshShizukuUi(); }
                                }); }
                            });
                            log("[OK] Izin Shizuku DIBERIKAN.");
                        } else {
                            log("[GAGAL] Izin Shizuku DITOLAK oleh user.");
                        }
                        refreshShizukuUi();
                    }
                });
            }
        };

    private final Runnable dashboardTick = new Runnable() {
        @Override public void run() {
            dashTick++;
            SysStats.RamInfo ram = SysStats.readRam(MainActivity.this);
            SysStats.BatteryInfo bat = SysStats.readBattery(MainActivity.this);
            float hz = SysStats.readRefreshRate(MainActivity.this);

            int score = SysStats.computePerformanceScore(ram.availMb, ram.totalMb, cachedCpu, bat.tempC);
            if (ringView != null) ringView.setScore(score);
            if (sparklineView != null && score >= 0) sparklineView.addSample(score);

            if (ringBasisView != null) {
                if (score < 0) {
                    ringBasisView.setText("Data belum tersedia (-)");
                } else {
                    ringBasisView.setText(cachedCpu == -1
                        ? "Skor dari RAM & suhu (CPU: -)"
                        : "Skor dari RAM, CPU & suhu");
                }
            }

            if (homeFpsLabel != null && homeFpsVal != null) {
                if (OverlayService.hudRunning && OverlayService.lastMeasuredFps > 0) {
                    homeFpsLabel.setText("FPS (Overlay)");
                    setTickerText(homeFpsVal, OverlayService.lastMeasuredFps + " FPS");
                } else if (hz > 0f) {
                    homeFpsLabel.setText("Refresh Rate");
                    setTickerText(homeFpsVal, String.format(Locale.US, "%.0f Hz", hz));
                } else {
                    homeFpsLabel.setText("FPS");
                    setTickerText(homeFpsVal, "-");
                }
            }
            if (homePingVal != null) {
                setTickerText(homePingVal, cachedPing >= 0 ? (cachedPing + " ms") : "-");
            }
            if (cachedPing >= 0 && cachedPing != lastPushedPing) {
                lastPushedPing = cachedPing;
                pingHistory.push(cachedPing);
                if (pingSparkline != null) pingSparkline.addSample(cachedPing);
                refreshPingUi();
            }
            if (homeCpuVal != null) {
                homeCpuVal.setText(cachedCpu >= 0 ? (cachedCpu + "%")
                    : (cachedCpu == -2 ? "..." : "-"));
            }
            if (homeRamVal != null && homeRamDetail != null) {
                if (ram.totalMb > 0) {
                    int usedPct = (int) Math.round(ram.usedMb * 100.0 / ram.totalMb);
                    homeRamVal.setText(usedPct + "%");
                    homeRamDetail.setText(ram.usedMb + "/" + ram.totalMb + " MB • bebas " + ram.availMb + " MB");
                } else {
                    homeRamVal.setText("-");
                    homeRamDetail.setText("RAM: -");
                }
            }
            // v2.13.0 (No. 128): suhu baterai hanya dibaca segar saat Game Mode aktif;
            // di luar Game Mode tampilkan nilai terakhir yang dibekukan dengan label jujur.
            boolean gmActiveForTemp = prefs.getBoolean("gm_active", false);
            if (gmActiveForTemp && bat.tempC >= 0f) frozenTempC = bat.tempC;
            if (homeCardTempVal != null && homeCardTempStatus != null) {
                String tempDisp = SysStats.TempGate.formatDisplayTemp(gmActiveForTemp, bat.tempC, frozenTempC);
                setTickerText(homeCardTempVal, tempDisp);
                if (!"-".equals(tempDisp)) {
                    float effTemp = gmActiveForTemp ? bat.tempC : frozenTempC;
                    boolean hot = effTemp >= 41.0f;
                    String batPart = bat.levelPct >= 0 ? (" | Bat " + bat.levelPct + "%") : "";
                    String frozenNote = gmActiveForTemp ? "" : (" · " + SysStats.TempGate.SUBLABEL_FROZEN);
                    homeCardTempStatus.setText((hot ? "Panas" : "Normal") + batPart + frozenNote);
                    homeCardTempStatus.setTextColor(hot ? C_RED : C_GREEN);
                } else {
                    homeCardTempStatus.setText(bat.levelPct >= 0 ? ("Bat " + bat.levelPct + "%") : "-");
                    homeCardTempStatus.setTextColor(C_MUTED);
                }
            }
            // Keamanan wajib Bagian D: bila override thermal aktif dan suhu >= 45°C, otomatis reset
            if (gmActiveForTemp && bat.tempC >= 0f && !mainThermalSafetyBusy
                    && Automation.ThermalOverride.shouldSafetyReset(
                        Automation.ThermalOverride.isActive(MainActivity.this), bat.tempC)) {
                mainThermalSafetyBusy = true;
                final float hotTemp = bat.tempC;
                new Thread(new Runnable() {
                    @Override public void run() {
                        try {
                            final List<String> tLogs = new ArrayList<String>();
                            final boolean didReset = Automation.ThermalOverride.safetyResetIfHotSync(
                                MainActivity.this, hotTemp, tLogs);
                            uiHandler.post(new Runnable() {
                                @Override public void run() {
                                    for (String l : tLogs) log(l);
                                    if (didReset) {
                                        toast(Automation.ThermalOverride.TOAST_SAFETY_RESET);
                                        refreshThermalOverrideUi();
                                    }
                                }
                            });
                        } finally {
                            mainThermalSafetyBusy = false;
                        }
                    }
                }).start();
            }
            updateBypassChargingLive(bat);
            updateAutoBatterySaverLive(bat);
            if (dashTick % 5 == 1) evaluateGameModeScheduleLive();
            if (dashTick % 15 == 2) evaluateAutoJunkScheduleLive();
            if (dashTick % 900 == 2) evaluateWeeklyCacheLive();
            if (dashTick % 900 == 3) evaluateStatsPruneLive();
            // v2.15.0 (No. 114, 125, 106): evaluasi mingguan + pengikut penghemat data sistem.
            if (dashTick % 900 == 4) evaluateAutoUpdateCheckLive();
            if (dashTick % 900 == 5) evaluateNotifPruneLive();
            if (dashTick % 60 == 11) evaluateSystemDataSaverLive();
            checkTournamentLive();
            refreshViewModeUi();
            refreshSoundRadarUi();
            refreshRadarCalibrationUi();
            refreshIpadViewUi();
            refreshAutoCoolerUi();

            if (!bgSampleBusy) {
                bgSampleBusy = true;
                final boolean doPing = (dashTick % 3 == 1);
                new Thread(new Runnable() {
                    @Override public void run() {
                        try {
                            cachedCpu = cpuSampler.samplePercent(true);
                            if (doPing) cachedPing = SysStats.pingDnsMs(1200);
                        } finally {
                            bgSampleBusy = false;
                        }
                    }
                }).start();
            }
            uiHandler.postDelayed(this, 1000);
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE);
        prefs = getSharedPreferences("gamebooster", MODE_PRIVATE);
        // v2.17.0: keamanan PIN dihapus atas permintaan pengguna; bersihkan data PIN lama sekali jalan.
        if (prefs.contains("fl_pin_sha256") || prefs.contains("fl_pin_salt")) {
            prefs.edit().remove("fl_pin_sha256").remove("fl_pin_salt").apply();
        }
        Strings.setLang(Strings.loadLang(prefs));
        AppGuard.checkOnLaunch(this);
        reducedMotion = LingXuanBackgroundView.checkReducedMotion(this);
        if (prefs.getBoolean("gm_active", false)) {
            getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        }
        if (Build.VERSION.SDK_INT >= 21) {
            getWindow().setStatusBarColor(C_SHADOW);
            getWindow().setNavigationBarColor(C_SHADOW);
        }

        FrameLayout frame = new FrameLayout(this);
        frame.setBackgroundColor(C_BG);

        bgView = new LingXuanBackgroundView(this);
        frame.addView(bgView, new FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        final LinearLayout shell = new LinearLayout(this);
        shell.setOrientation(LinearLayout.HORIZONTAL);
        shell.setBackgroundColor(Color.TRANSPARENT);
        // Safe-area: konten tidak tertutup status bar, nav bar, atau notch landscape
        shell.setOnApplyWindowInsetsListener(new View.OnApplyWindowInsetsListener() {
            @Override public WindowInsets onApplyWindowInsets(View v, WindowInsets insets) {
                int l, t, r, b;
                if (Build.VERSION.SDK_INT >= 30) {
                    android.graphics.Insets sys = insets.getInsets(
                        WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
                    l = sys.left; t = sys.top; r = sys.right; b = sys.bottom;
                } else {
                    l = insets.getSystemWindowInsetLeft();
                    t = insets.getSystemWindowInsetTop();
                    r = insets.getSystemWindowInsetRight();
                    b = insets.getSystemWindowInsetBottom();
                    if (Build.VERSION.SDK_INT >= 28) {
                        DisplayCutout dc = insets.getDisplayCutout();
                        if (dc != null) {
                            l = Math.max(l, dc.getSafeInsetLeft());
                            t = Math.max(t, dc.getSafeInsetTop());
                            r = Math.max(r, dc.getSafeInsetRight());
                            b = Math.max(b, dc.getSafeInsetBottom());
                        }
                    }
                }
                v.setPadding(l, t, r, b);
                return insets;
            }
        });
        frame.addView(shell, new FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        // Sidebar kiri (188dp)
        LinearLayout sidebar = new LinearLayout(this);
        sidebar.setOrientation(LinearLayout.VERTICAL);
        sidebar.setBackgroundColor(ThemeSpec.SIDEBAR_BG);
        sidebar.setPadding(dp(ThemeSpec.SPACE_CARD_PAD_DP), dp(ThemeSpec.SPACE_CARD_PAD_DP),
            dp(ThemeSpec.SPACE_CARD_PAD_DP), dp(ThemeSpec.SPACE_CARD_PAD_DP));
        shell.addView(sidebar, new LinearLayout.LayoutParams(
            dp(ThemeSpec.SIDEBAR_WIDTH_DP), ViewGroup.LayoutParams.MATCH_PARENT));

        View sideDivider = new View(this);
        sideDivider.setBackgroundColor(C_BORDER);
        shell.addView(sideDivider, new LinearLayout.LayoutParams(
            Math.max(1, dp(1)), ViewGroup.LayoutParams.MATCH_PARENT));

        // Area konten kanan (5 panel sidebar + panel Panduan Fitur, gutter horizontal landscape 16dp)
        FrameLayout contentHost = new FrameLayout(this);
        contentHost.setBackgroundColor(Color.TRANSPARENT);
        shell.addView(contentHost, new LinearLayout.LayoutParams(
            0, ViewGroup.LayoutParams.MATCH_PARENT, 1f));

        for (int i = 0; i < PANEL_COUNT; i++) {
            ScrollView sv = new ScrollView(this);
            sv.setBackgroundColor(Color.TRANSPARENT);
            sv.setVerticalScrollBarEnabled(false);
            sv.setFillViewport(i == PANEL_HOME);
            LinearLayout pr = new LinearLayout(this);
            pr.setOrientation(LinearLayout.VERTICAL);
            pr.setPadding(dp(ThemeSpec.SPACE_GUTTER_DP), dp(ThemeSpec.SPACE_CARD_PAD_DP),
                dp(ThemeSpec.SPACE_GUTTER_DP), dp(ThemeSpec.SPACE_SECTION_DP));
            pr.setBackgroundColor(Color.TRANSPARENT);
            sv.addView(pr, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
            sv.setVisibility(i == PANEL_HOME ? View.VISIBLE : View.GONE);
            contentHost.addView(sv, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
            panelScrolls[i] = sv;
            panelRoots[i] = pr;
        }
        setContentView(frame);
        shell.requestApplyInsets();

        buildSidebar(sidebar);
        buildUi();
        int initialReturn = savedInstanceState != null
            ? savedInstanceState.getInt("guide_return_panel", PANEL_HOME) : PANEL_HOME;
        if (initialReturn < 0 || initialReturn >= SIDEBAR_PANEL_COUNT) initialReturn = PANEL_HOME;
        guideReturnPanel = initialReturn;
        if (savedInstanceState != null && guideSearchInput != null) {
            String savedQuery = savedInstanceState.getString("guide_query", "");
            if (savedQuery != null && !savedQuery.isEmpty()) {
                guideSearchInput.setText(savedQuery);
            }
        }
        int initialPanel = savedInstanceState != null
            ? savedInstanceState.getInt("active_panel", PANEL_HOME) : PANEL_HOME;
        if (initialPanel < 0 || initialPanel >= panelScrolls.length) initialPanel = PANEL_HOME;
        switchPanel(initialPanel, false);

        try {
            Shizuku.addBinderReceivedListenerSticky(binderReceivedListener);
            Shizuku.addBinderDeadListener(binderDeadListener);
            Shizuku.addRequestPermissionResultListener(permResultListener);
        } catch (Throwable t) {
            log("Inisialisasi listener Shizuku gagal: " + t.getMessage());
        }
        refreshShizukuUi();
        refreshRamAppList();
        evaluateWeeklyCacheLive();
        evaluateStatsPruneLive();
        // v2.15.0 (No. 114, 125, 106): evaluasi mingguan + pengikut penghemat data sistem.
        evaluateAutoUpdateCheckLive();
        evaluateNotifPruneLive();
        evaluateSystemDataSaverLive();

        // Splash pembuka non-blocking di atas dashboard (lewati seketika saat Reduced Motion / Kompetisi aktif)
        syncMotionGate();
        if (savedInstanceState == null
                && !OverlayService.hasPendingPanelFeatureRequest()
                && LingXuanSplashView.Spec.shouldShowSplash(isMotionDisabled())) {
            splashView = new LingXuanSplashView(this, new Runnable() {
                @Override public void run() {
                    splashView = null;
                }
            });
            frame.addView(splashView, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
            splashView.start();
        }
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        if (outState != null) {
            outState.putInt("active_panel", activePanel);
            outState.putInt("guide_return_panel", guideReturnPanel);
            Editable q = guideSearchInput != null ? guideSearchInput.getText() : null;
            outState.putString("guide_query", q != null ? q.toString() : "");
        }
    }

    @Override
    @SuppressWarnings("deprecation")
    public void onBackPressed() {
        if (activePanel == PANEL_GUIDE) {
            closeGuidePanel();
            return;
        }
        super.onBackPressed();
    }

    @Override
    protected void onResume() {
        super.onResume();
        reducedMotion = LingXuanBackgroundView.checkReducedMotion(this);
        syncMotionGate();
        if (bgView != null) bgView.resumeAnimation();
        if (ringView != null) ringView.resumeAnimation();
        if (!prefs.getBoolean("gm_active", false)) {
            getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        }
        drainOverlayLogs();
        refreshLastPlayedUi();
        refreshOverlayUi();
        refreshCrosshairUi();
        refreshViewModeUi();
        refreshSoundRadarUi();
        refreshRadarCalibrationUi();
        refreshIpadViewUi();
        refreshQsTileUi();
        refreshNotifHistoryUi();
        refreshGameModeUi();
        refreshShizukuUi();
        refreshPermissionAndMotionUi();
        refreshBypassChargingUi();
        refreshAutoBatteryUi();
        refreshAutoBoostUi();
        refreshChargingPerfUi();
        refreshSystemPowerSaveUi();
        refreshScheduleUi();
        refreshAutoJunkScheduleUi();
        refreshLangUi();
        refreshDataSaverUi();
        refreshFpsDropUi();
        refreshThermalOverrideUi();
        refreshAutoCoolerUi();
        refreshBloatFreezeUi();
        // v2.15.0 (No. 101, 106, 114, 125)
        refreshSysDataSaverUi();
        refreshAutoUpdateCheckUi();
        refreshNotifPruneUi();
        refreshNotifFilterUi();
        refreshBoostAppPolicySummary();
        refreshJunkCleanUi();
        refreshStatsUi();
        refreshTournamentUi();
        refreshDpiUi();
        refreshMediaVolUi();
        refreshProfileUi();
        refreshHomeStateUi();
        rebuildGameLauncher();
        if (activePanel == PANEL_SETTINGS) refreshHeavyUsageList();
        if (!batteryReceiverRegistered) {
            try {
                IntentFilter bf = new IntentFilter();
                bf.addAction(Intent.ACTION_POWER_CONNECTED);
                bf.addAction(Intent.ACTION_POWER_DISCONNECTED);
                bf.addAction(Intent.ACTION_BATTERY_CHANGED);
                if (Build.VERSION.SDK_INT >= 33) {
                    registerReceiver(batteryReceiver, bf, Context.RECEIVER_NOT_EXPORTED);
                } else {
                    registerReceiver(batteryReceiver, bf);
                }
                batteryReceiverRegistered = true;
            } catch (Exception ignored) {}
        }
        if (!powerSaveReceiverRegistered) {
            try {
                IntentFilter psf = new IntentFilter(PowerManager.ACTION_POWER_SAVE_MODE_CHANGED);
                if (Build.VERSION.SDK_INT >= 33) {
                    registerReceiver(powerSaveReceiver, psf, Context.RECEIVER_NOT_EXPORTED);
                } else {
                    registerReceiver(powerSaveReceiver, psf);
                }
                powerSaveReceiverRegistered = true;
            } catch (Exception ignored) {}
        }
        // v2.15.0 (No. 106): perubahan Penghemat Data sistem Android.
        if (!restrictReceiverRegistered) {
            try {
                IntentFilter rf = new IntentFilter(ConnectivityManager.ACTION_RESTRICT_BACKGROUND_CHANGED);
                if (Build.VERSION.SDK_INT >= 33) {
                    registerReceiver(restrictReceiver, rf, Context.RECEIVER_NOT_EXPORTED);
                } else {
                    registerReceiver(restrictReceiver, rf);
                }
                restrictReceiverRegistered = true;
            } catch (Exception ignored) {}
        }
        updateAutoBatterySaverLive(SysStats.readBattery(this));
        scanForNewInstalledGames();
        uiHandler.removeCallbacks(dashboardTick);
        uiHandler.post(dashboardTick);
        handlePendingPanelFeatureRequest();
    }

    private boolean rejectIfAppGuardBlocked() {
        if (!AppGuard.isLockedFeatureBlocked()) return false;
        log("[DITOLAK] " + AppGuard.Spec.MSG_BLOCKED);
        toast(AppGuard.Spec.MSG_BLOCKED);
        return true;
    }

    private void handlePendingPanelFeatureRequest() {
        int req = OverlayService.consumePendingPanelFeatureRequest();
        if (req == OverlayService.PANEL_REQ_NONE) return;
        if (splashView != null) splashView.skip();
        if (req == OverlayService.PANEL_REQ_RECORD) { requestScreenRecordingFromPanel(); return; }
        if (rejectIfAppGuardBlocked()) return;
        switchPanel(PANEL_TOOLS, false);
        if (req == OverlayService.PANEL_REQ_RADAR) {
            if (!OverlayService.soundRadarRunning) toggleSoundRadar();
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (batteryReceiverRegistered) {
            try { unregisterReceiver(batteryReceiver); } catch (Exception ignored) {}
            batteryReceiverRegistered = false;
        }
        if (powerSaveReceiverRegistered) {
            try { unregisterReceiver(powerSaveReceiver); } catch (Exception ignored) {}
            powerSaveReceiverRegistered = false;
        }
        // v2.15.0 (No. 106)
        if (restrictReceiverRegistered) {
            try { unregisterReceiver(restrictReceiver); } catch (Exception ignored) {}
            restrictReceiverRegistered = false;
        }
        if (splashView != null) splashView.skip();
        stopBoostBtnPulse();
        if (bgView != null) bgView.pauseAnimation();
        if (ringView != null) ringView.pauseAnimation();
        uiHandler.removeCallbacks(dashboardTick);
    }

    @Override
    protected void onDestroy() {
        activityDestroyed = true;
        if (batteryReceiverRegistered) {
            try { unregisterReceiver(batteryReceiver); } catch (Exception ignored) {}
            batteryReceiverRegistered = false;
        }
        if (powerSaveReceiverRegistered) {
            try { unregisterReceiver(powerSaveReceiver); } catch (Exception ignored) {}
            powerSaveReceiverRegistered = false;
        }
        // v2.15.0 (No. 106)
        if (restrictReceiverRegistered) {
            try { unregisterReceiver(restrictReceiver); } catch (Exception ignored) {}
            restrictReceiverRegistered = false;
        }
        if (isFinishing()) {
            final boolean ipadActive = IpadView.isActive(this);
            final boolean dpiActive = prefs != null
                && prefs.getBoolean(GameStats.DpiPerGame.PREF_OVERRIDE_ACTIVE, false);
            final boolean sysBoostActive = Automation.SystemBoost.isActive(this);
            final boolean thermalActive = Automation.ThermalOverride.isActive(this);
            final boolean coolerActive = prefs != null
                && (prefs.getInt(Automation.AutoCooler.PREF_ACTIVE_STAGE, 0) > 0
                    || prefs.getBoolean(Automation.AutoCooler.PREF_SAVED_ORIG, false));
            final boolean bypassHeld = BypassCharging.currentState(this)
                != BypassCharging.Spec.STATE_IDLE;
            if (ipadActive || dpiActive || sysBoostActive || thermalActive || coolerActive || bypassHeld) {
                try { sendOverlayService(OverlayService.ACTION_IPAD_WATCH_STOP, false, null); }
                catch (Exception ignored) {}
                Thread t = new Thread(new Runnable() {
                    @Override public void run() {
                        if (ipadActive) {
                            IpadView.RestoreResult rr = IpadView.restoreSync(MainActivity.this, "App ditutup", false);
                            if (rr.message != null && !rr.message.isEmpty()) OverlayService.recordLog(rr.message);
                        }
                        if (dpiActive) {
                            String dm = OverlayService.restoreDpiOverrideSync(MainActivity.this, "App ditutup");
                            if (dm != null && !dm.isEmpty()) OverlayService.recordLog(dm);
                        }
                        if (sysBoostActive) {
                            List<String> sysLines = Automation.SystemBoost.restoreSync(MainActivity.this, "App ditutup");
                            for (String sl : sysLines) OverlayService.recordLog(sl);
                        }
                        if (thermalActive) {
                            List<String> thLines = Automation.ThermalOverride.resetSync(MainActivity.this, "App ditutup");
                            for (String tl : thLines) OverlayService.recordLog(tl);
                        }
                        if (coolerActive) {
                            List<String> clLines = Automation.AutoCooler.restoreSync(MainActivity.this, "App ditutup");
                            for (String cl : clLines) OverlayService.recordLog(cl);
                        }
                        if (bypassHeld) {
                            List<String> bpLines = BypassCharging.restoreSync(MainActivity.this, "App ditutup");
                            for (String bl : bpLines) OverlayService.recordLog(bl);
                        }
                    }
                });
                t.start();
                try { t.join(2500); } catch (InterruptedException ignored) {}
            }
            if (OverlayService.viewModeRunning) {
                try { sendOverlayService(OverlayService.ACTION_VIEW_MODE_OFF, false, null); }
                catch (Exception ignored) {}
            }
            if (OverlayService.soundRadarRunning) {
                try { sendOverlayService(OverlayService.ACTION_SOUND_RADAR_OFF, false, null); }
                catch (Exception ignored) {}
            }
            if (OverlayService.screenRecordingRunning) {
                try { sendOverlayService(OverlayService.ACTION_RECORD_STOP, false, null); }
                catch (Exception ignored) {}
            }
        }
        if (splashView != null) splashView.skip();
        voiceChanger.release();
        uiHandler.removeCallbacksAndMessages(null);
        try {
            Shizuku.removeBinderReceivedListener(binderReceivedListener);
            Shizuku.removeBinderDeadListener(binderDeadListener);
            Shizuku.removeRequestPermissionResultListener(permResultListener);
        } catch (Throwable ignored) {}
        ShizukuHelper.unbindUserService();
        super.onDestroy();
    }

    // ==================== UI BUILDERS (LINGXUAN + ANGULAR UI/UX) ====================

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }

    private float dpF(float v) {
        return v * getResources().getDisplayMetrics().density;
    }

    private static TimeInterpolator easeOut() {
        if (Build.VERSION.SDK_INT >= 21) {
            return new PathInterpolator(ThemeSpec.EASE_X1, ThemeSpec.EASE_Y1, ThemeSpec.EASE_X2, ThemeSpec.EASE_Y2);
        }
        return new DecelerateInterpolator();
    }

    private static Typeface typefaceMedium(boolean serif) {
        Typeface base = serif ? Typeface.SERIF : Typeface.SANS_SERIF;
        if (Build.VERSION.SDK_INT >= 28) {
            return Typeface.create(base, 500, false);
        }
        return Typeface.create(base, Typeface.BOLD);
    }

    private static void applyTabularNums(TextView tv) {
        if (tv != null && Build.VERSION.SDK_INT >= 21) {
            tv.setFontFeatureSettings("tnum");
        }
    }

    /** Ikon vektor garis konsisten (tanpa emoji) untuk menu sidebar. */
    private static final class NavIconDrawable extends Drawable {
        private final int kind;
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path path = new Path();

        NavIconDrawable(int kind, float strokePx) {
            this.kind = kind;
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(strokePx);
            paint.setStrokeCap(Paint.Cap.ROUND);
            paint.setStrokeJoin(Paint.Join.ROUND);
        }

        void setTintColor(int color) {
            paint.setColor(color);
            invalidateSelf();
        }

        @Override public void draw(Canvas c) {
            Rect b = getBounds();
            float w = b.width(), h = b.height();
            float l = b.left, t = b.top;
            path.reset();
            if (kind == PANEL_HOME) {
                path.moveTo(l + w * 0.15f, t + h * 0.48f);
                path.lineTo(l + w * 0.50f, t + h * 0.16f);
                path.lineTo(l + w * 0.85f, t + h * 0.48f);
                path.moveTo(l + w * 0.26f, t + h * 0.45f);
                path.lineTo(l + w * 0.26f, t + h * 0.84f);
                path.lineTo(l + w * 0.74f, t + h * 0.84f);
                path.lineTo(l + w * 0.74f, t + h * 0.45f);
                c.drawPath(path, paint);
            } else if (kind == PANEL_BOOST) {
                path.moveTo(l + w * 0.56f, t + h * 0.12f);
                path.lineTo(l + w * 0.22f, t + h * 0.54f);
                path.lineTo(l + w * 0.52f, t + h * 0.54f);
                path.lineTo(l + w * 0.44f, t + h * 0.88f);
                path.lineTo(l + w * 0.78f, t + h * 0.46f);
                path.lineTo(l + w * 0.48f, t + h * 0.46f);
                path.close();
                c.drawPath(path, paint);
            } else if (kind == PANEL_TOOLS) {
                float cx = l + w * 0.5f, cy = t + h * 0.5f, r = Math.min(w, h) * 0.28f;
                c.drawCircle(cx, cy, r, paint);
                c.drawLine(cx, t + h * 0.12f, cx, t + h * 0.30f, paint);
                c.drawLine(cx, t + h * 0.70f, cx, t + h * 0.88f, paint);
                c.drawLine(l + w * 0.12f, cy, l + w * 0.30f, cy, paint);
                c.drawLine(l + w * 0.70f, cy, l + w * 0.88f, cy, paint);
            } else if (kind == PANEL_SETTINGS) {
                float y1 = t + h * 0.28f, y2 = t + h * 0.50f, y3 = t + h * 0.72f;
                c.drawLine(l + w * 0.16f, y1, l + w * 0.84f, y1, paint);
                c.drawLine(l + w * 0.16f, y2, l + w * 0.84f, y2, paint);
                c.drawLine(l + w * 0.16f, y3, l + w * 0.84f, y3, paint);
                float r = w * 0.08f;
                c.drawCircle(l + w * 0.36f, y1, r, paint);
                c.drawCircle(l + w * 0.64f, y2, r, paint);
                c.drawCircle(l + w * 0.44f, y3, r, paint);
            } else {
                float cx = l + w * 0.5f, cy = t + h * 0.5f, r = Math.min(w, h) * 0.36f;
                c.drawCircle(cx, cy, r, paint);
                c.drawLine(cx, t + h * 0.46f, cx, t + h * 0.70f, paint);
                c.drawPoint(cx, t + h * 0.32f, paint);
            }
        }

        @Override public void setAlpha(int alpha) { paint.setAlpha(alpha); }
        @Override public void setColorFilter(ColorFilter cf) { paint.setColorFilter(cf); }
        @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
    }

    private Drawable withRipple(Drawable content, int rippleColor) {
        if (Build.VERSION.SDK_INT >= 21) {
            return new RippleDrawable(ColorStateList.valueOf(rippleColor), content, null);
        }
        return content;
    }

    private void addSidebarGroupHeader(LinearLayout navList, String title, boolean first) {
        TextView g = new TextView(this);
        g.setText(Strings.t(title));
        g.setTextSize(ThemeSpec.TEXT_SMALL_SP);
        g.setTypeface(typefaceMedium(false));
        g.setTextColor(C_MUTED);
        g.setPadding(dp(8), first ? dp(4) : dp(ThemeSpec.SPACE_GROUP_DP), dp(8), dp(4));
        navList.addView(g);
    }

    private void addSidebarNavItem(LinearLayout navList, final int idx) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setMinimumHeight(dp(ThemeSpec.TOUCH_TARGET_MIN_DP));
        row.setPadding(dp(8), dp(8), dp(8), dp(8));
        LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        rlp.setMargins(0, 0, 0, dp(4));
        row.setLayoutParams(rlp);

        View bar = new View(this);
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(dp(2), dp(20));
        blp.setMargins(0, 0, dp(ThemeSpec.SPACE_ITEM_DP), 0);
        bar.setLayoutParams(blp);
        row.addView(bar);

        NavIconDrawable iconDr = new NavIconDrawable(idx, dpF(ThemeSpec.ICON_STROKE_DP));
        ImageView iconView = new ImageView(this);
        iconView.setImageDrawable(iconDr);
        iconView.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        int iconPx = dp(ThemeSpec.ICON_SIZE_DP);
        LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams(iconPx, iconPx);
        ilp.setMargins(0, 0, dp(ThemeSpec.SPACE_ITEM_DP), 0);
        iconView.setLayoutParams(ilp);
        row.addView(iconView);

        TextView label = new TextView(this);
        label.setText(MENU_LABELS[idx]);
        label.setTextSize(ThemeSpec.TEXT_BODY_SP);
        row.addView(label);

        row.setContentDescription("Menu " + MENU_LABELS[idx]);
        row.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { switchPanel(idx, true); }
        });
        navRows[idx] = row;
        navBars[idx] = bar;
        navIcons[idx] = iconDr;
        navTexts[idx] = label;
        navList.addView(row);
    }

    private void buildSidebar(LinearLayout sidebar) {
        TextView logo = new TextView(this);
        logo.setText(LingXuanBackgroundView.Spec.BRAND_TITLE);
        logo.setTextSize(ThemeSpec.TEXT_APP_TITLE_SP);
        logo.setTypeface(typefaceMedium(true));
        logo.setTextColor(C_TEXT);
        logo.setPadding(dp(4), 0, dp(4), 0);
        sidebar.addView(logo);

        TextView tag = new TextView(this);
        tag.setText(LingXuanBackgroundView.Spec.BRAND_TAGLINE);
        tag.setTextSize(ThemeSpec.TEXT_SMALL_SP);
        tag.setTextColor(C_MUTED);
        tag.setPadding(dp(4), dp(4), dp(4), dp(ThemeSpec.SPACE_ITEM_DP));
        sidebar.addView(tag);

        View topDiv = new View(this);
        topDiv.setBackgroundColor(C_BORDER);
        LinearLayout.LayoutParams tdLp = new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, Math.max(1, dp(1)));
        tdLp.setMargins(0, 0, 0, dp(ThemeSpec.SPACE_ITEM_DP));
        sidebar.addView(topDiv, tdLp);

        ScrollView navScroll = new ScrollView(this);
        navScroll.setVerticalScrollBarEnabled(false);
        LinearLayout navList = new LinearLayout(this);
        navList.setOrientation(LinearLayout.VERTICAL);
        navScroll.addView(navList);
        sidebar.addView(navScroll, new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        // Menu dikelompokkan (sentence case, jarak dalam grup < jarak antar grup)
        addSidebarGroupHeader(navList, "Utama", true);
        addSidebarNavItem(navList, PANEL_HOME);
        addSidebarNavItem(navList, PANEL_BOOST);
        addSidebarGroupHeader(navList, "Alat", false);
        addSidebarNavItem(navList, PANEL_TOOLS);
        addSidebarGroupHeader(navList, "Sistem", false);
        addSidebarNavItem(navList, PANEL_SETTINGS);
        addSidebarNavItem(navList, PANEL_ABOUT);

        View botDiv = new View(this);
        botDiv.setBackgroundColor(C_BORDER);
        LinearLayout.LayoutParams bdLp = new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, Math.max(1, dp(1)));
        bdLp.setMargins(0, dp(ThemeSpec.SPACE_ITEM_DP), 0, dp(ThemeSpec.SPACE_ITEM_DP));
        sidebar.addView(botDiv, bdLp);

        TextView footVer = new TextView(this);
        footVer.setText("LingXuan v2.21.0");
        footVer.setTextSize(ThemeSpec.TEXT_SMALL_SP);
        footVer.setTypeface(typefaceMedium(false));
        footVer.setTextColor(C_SECONDARY);
        footVer.setPadding(dp(4), 0, dp(4), 0);
        sidebar.addView(footVer);

        TextView footHint = new TextView(this);
        footHint.setText(Strings.t("Tampilan landscape"));
        footHint.setTextSize(ThemeSpec.TEXT_SMALL_SP);
        footHint.setTextColor(C_MUTED);
        footHint.setPadding(dp(4), dp(4), dp(4), 0);
        sidebar.addView(footHint);
    }

    private boolean isMotionDisabled() {
        String prof = prefs != null ? prefs.getString("active_profile", "seimbang") : "seimbang";
        return ThemeSpec.MotionGate.isMotionDisabled(reducedMotion, prof);
    }

    private void syncMotionGate() {
        boolean off = isMotionDisabled();
        if (bgView != null) {
            bgView.setMotionDisabled(off);
            bgView.setHomeVisible(activePanel == PANEL_HOME);
        }
        if (ringView != null) ringView.setMotionDisabled(off);
        if (sparklineView != null) sparklineView.setMotionDisabled(off);
        if (pingSparkline != null) pingSparkline.setMotionDisabled(off);
        if (off) stopBoostBtnPulse();
    }

    private void setTickerText(TextView tv, String nextText) {
        if (tv == null || nextText == null) return;
        CharSequence cur = tv.getText();
        if (cur != null && nextText.equals(cur.toString())) return;
        tv.setText(nextText);
        if (!isMotionDisabled() && activePanel == PANEL_HOME) {
            tv.animate().cancel();
            tv.setAlpha(0.72f);
            tv.setTranslationY(dpF(3.5f));
            tv.animate()
                .alpha(1f)
                .translationY(0f)
                .setDuration(130L)
                .setInterpolator(easeOut())
                .start();
        }
    }

    private void attachPressFeedback(final View v) {
        if (v == null) return;
        v.setOnTouchListener(new View.OnTouchListener() {
            @Override public boolean onTouch(View view, MotionEvent ev) {
                if (isMotionDisabled() || !view.isEnabled()) return false;
                int act = ev.getActionMasked();
                if (act == MotionEvent.ACTION_DOWN) {
                    view.animate().cancel();
                    view.animate()
                        .scaleX(ThemeSpec.PRESS_SCALE)
                        .scaleY(ThemeSpec.PRESS_SCALE)
                        .setDuration(80L)
                        .setInterpolator(easeOut())
                        .start();
                } else if (act == MotionEvent.ACTION_UP || act == MotionEvent.ACTION_CANCEL) {
                    view.animate().cancel();
                    view.animate()
                        .scaleX(1f)
                        .scaleY(1f)
                        .setDuration(140L)
                        .setInterpolator(easeOut())
                        .start();
                }
                return false;
            }
        });
    }

    private void startBoostBtnPulse() {
        stopBoostBtnPulse();
        if (isMotionDisabled()) return;
        Button target = (activePanel == PANEL_HOME && homeBoostBtn != null) ? homeBoostBtn : boostBtn;
        if (target == null) return;
        boostBtnPulseAnim = ObjectAnimator.ofPropertyValuesHolder(
            target,
            PropertyValuesHolder.ofFloat(View.SCALE_X, 1f, 1.025f, 1f),
            PropertyValuesHolder.ofFloat(View.SCALE_Y, 1f, 1.025f, 1f));
        boostBtnPulseAnim.setDuration(750L);
        boostBtnPulseAnim.setRepeatCount(ValueAnimator.INFINITE);
        boostBtnPulseAnim.setInterpolator(easeOut());
        boostBtnPulseAnim.start();
    }

    private void stopBoostBtnPulse() {
        if (boostBtnPulseAnim != null) {
            boostBtnPulseAnim.cancel();
            boostBtnPulseAnim = null;
        }
        if (homeBoostBtn != null) {
            homeBoostBtn.setScaleX(1f);
            homeBoostBtn.setScaleY(1f);
        }
        if (boostBtn != null) {
            boostBtn.setScaleX(1f);
            boostBtn.setScaleY(1f);
        }
    }

    private void staggerPanelCardsOnce(int idx) {
        if (idx < 0 || idx >= panelRoots.length || panelStaggered[idx]) return;
        panelStaggered[idx] = true;
        if (isMotionDisabled()) return;
        LinearLayout root = panelRoots[idx];
        if (root == null) return;
        int n = Math.min(root.getChildCount(), ThemeSpec.MOTION_STAGGER_MAX_ITEMS);
        for (int i = 0; i < n; i++) {
            View child = root.getChildAt(i);
            if (child == null || child.getVisibility() != View.VISIBLE) continue;
            child.animate().cancel();
            child.setAlpha(0f);
            child.setTranslationY(dpF(10f));
            child.animate()
                .alpha(1f)
                .translationY(0f)
                .setStartDelay(i * ThemeSpec.MOTION_STAGGER_MS)
                .setDuration(ThemeSpec.MOTION_MEDIUM_MS)
                .setInterpolator(easeOut())
                .start();
        }
    }

    private void showAnimatedDialog(android.app.Dialog dlg) {
        if (dlg == null) return;
        dlg.show();
        if (!isMotionDisabled() && dlg.getWindow() != null) {
            View decor = dlg.getWindow().getDecorView();
            if (decor != null) {
                decor.setAlpha(0f);
                decor.setScaleX(0.96f);
                decor.setScaleY(0.96f);
                decor.animate()
                    .alpha(1f)
                    .scaleX(1f)
                    .scaleY(1f)
                    .setDuration(ThemeSpec.MOTION_SHORT_MS)
                    .setInterpolator(easeOut())
                    .start();
            }
        }
    }

    private void switchPanel(int idx, boolean animate) {
        if (idx < 0 || idx >= panelScrolls.length) return;
        activePanel = idx;
        if (bgView != null) bgView.setHomeVisible(idx == PANEL_HOME);
        if (idx == PANEL_ABOUT) refreshAboutDeviceInfo();
        if (idx == PANEL_SETTINGS) {
            if (!appPolicyLoaded && !appPolicyLoading) {
                loadInstalledAppsForPolicy();
            }
            if (!heavyUsageLoaded && !heavyUsageBusy) {
                refreshHeavyUsageList();
            }
            refreshQsTileUi();
            refreshNotifHistoryUi();
            refreshFullChargeUi();
            refreshWeeklyCacheUi();
            refreshStatsPruneUi();
            refreshThermalOverrideUi();
            refreshAutoCoolerUi();
            refreshBloatFreezeUi();
        }
        if (idx == PANEL_TOOLS) {
            refreshViewModeUi();
            refreshRadarCalibrationUi();
            if (pingSparkline != null && !isMotionDisabled()) pingSparkline.playRevealAnimation();
        }
        if (idx == PANEL_HOME && sparklineView != null && !isMotionDisabled()) {
            sparklineView.playRevealAnimation();
        }
        int sidebarActive = (idx < SIDEBAR_PANEL_COUNT) ? idx : guideReturnPanel;
        if (sidebarActive < 0 || sidebarActive >= SIDEBAR_PANEL_COUNT) sidebarActive = PANEL_HOME;
        for (int i = 0; i < SIDEBAR_PANEL_COUNT; i++) {
            boolean sel = (i == sidebarActive);
            GradientDrawable rowBg = new GradientDrawable();
            rowBg.setCornerRadius(dp(ThemeSpec.CORNER_BTN_DP));
            if (sel) {
                rowBg.setColor(ThemeSpec.SURFACE_RAISED);
                rowBg.setStroke(Math.max(1, dp(1)), ThemeSpec.HAIRLINE);
            } else {
                rowBg.setColor(Color.TRANSPARENT);
            }
            navRows[i].setBackground(withRipple(rowBg, ThemeSpec.RIPPLE_GOLD));
            navRows[i].setSelected(sel);
            navBars[i].setBackgroundColor(sel ? C_GOLD : Color.TRANSPARENT);
            if (navIcons[i] != null) navIcons[i].setTintColor(sel ? C_TEXT : C_MUTED);
            navTexts[i].setTextColor(sel ? C_TEXT : C_SECONDARY);
            navTexts[i].setTypeface(sel ? typefaceMedium(false) : Typeface.DEFAULT);
        }
        boolean motionOff = isMotionDisabled();
        for (int i = 0; i < panelScrolls.length; i++) {
            boolean sel = (i == idx);
            ScrollView sv = panelScrolls[i];
            if (sv == null) continue;
            sv.animate().cancel();
            if (sel) {
                sv.setVisibility(View.VISIBLE);
                if (animate && !motionOff) {
                    sv.setAlpha(0f);
                    sv.setTranslationY(dpF(12f));
                    sv.animate()
                        .alpha(1f)
                        .translationY(0f)
                        .setDuration(ThemeSpec.MOTION_MEDIUM_MS)
                        .setInterpolator(easeOut())
                        .start();
                } else {
                    sv.setAlpha(1f);
                    sv.setTranslationY(0f);
                }
                staggerPanelCardsOnce(i);
            } else {
                sv.setVisibility(View.GONE);
            }
        }
    }

    private void openGuidePanel() {
        if (activePanel >= 0 && activePanel < SIDEBAR_PANEL_COUNT) {
            guideReturnPanel = activePanel;
        }
        switchPanel(PANEL_GUIDE, true);
        if (panelScrolls[PANEL_GUIDE] != null) {
            panelScrolls[PANEL_GUIDE].scrollTo(0, 0);
        }
    }

    private void closeGuidePanel() {
        int target = (guideReturnPanel >= 0 && guideReturnPanel < SIDEBAR_PANEL_COUNT)
            ? guideReturnPanel : PANEL_HOME;
        switchPanel(target, true);
    }

    private void animateToggleTransition(View v) {
        if (v == null || isMotionDisabled()) return;
        v.animate().cancel();
        v.setScaleX(0.97f);
        v.setScaleY(0.97f);
        v.animate()
            .scaleX(1f)
            .scaleY(1f)
            .setDuration(120L)
            .setInterpolator(easeOut())
            .start();
    }

    private void tintSeekBar(SeekBar sb) {
        if (Build.VERSION.SDK_INT >= 21) {
            sb.setProgressTintList(ColorStateList.valueOf(C_GOLD));
            sb.setThumbTintList(ColorStateList.valueOf(C_GOLD_GLOW));
            sb.setProgressBackgroundTintList(ColorStateList.valueOf(ThemeSpec.SMOKE));
        }
    }

    private void styleSwitch(Switch sw) {
        if (Build.VERSION.SDK_INT >= 23) {
            int[][] states = new int[][] {
                new int[] { android.R.attr.state_checked },
                new int[] {}
            };
            sw.setThumbTintList(new ColorStateList(states, new int[] { C_GOLD_GLOW, C_TEXT }));
            sw.setTrackTintList(new ColorStateList(states, new int[] { C_GOLD, 0xFF444444 }));
        }
    }

    /** Kartu LingXuan: hero (strip emas + tepi emas halus), standard (charcoal), quiet (permukaan lebih tenang). */
    private Drawable makeAngularCardBg(int cardStyle, boolean clickable) {
        GradientDrawable base = new GradientDrawable();
        if (cardStyle == ThemeSpec.CARD_STYLE_QUIET) {
            base.setColor(ThemeSpec.SURFACE_QUIET);
            base.setStroke(Math.max(1, dp(1)), ThemeSpec.HAIRLINE);
        } else if (cardStyle == ThemeSpec.CARD_STYLE_HERO) {
            base.setColor(C_CARD);
            base.setStroke(Math.max(1, dp(1)), ThemeSpec.withAlpha(C_GOLD, 0x77));
        } else {
            base.setColor(C_CARD);
            base.setStroke(Math.max(1, dp(1)), ThemeSpec.HAIRLINE);
        }
        base.setCornerRadius(dp(ThemeSpec.CORNER_CARD_DP));
        return clickable ? withRipple(base, ThemeSpec.RIPPLE_GOLD) : base;
    }

    private Drawable makeAngularCardBg(boolean strongBorder, boolean clickable) {
        return makeAngularCardBg(
            strongBorder ? ThemeSpec.CARD_STYLE_HERO : ThemeSpec.CARD_STYLE_STANDARD, clickable);
    }

    private LinearLayout makeAngularBox(int cardStyle, boolean clickable) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        int pad = dp(ThemeSpec.SPACE_CARD_PAD_DP);
        box.setPadding(pad, pad, pad, pad);
        box.setBackground(makeAngularCardBg(cardStyle, clickable));
        return box;
    }

    private LinearLayout makeAngularBox(boolean strongBorder, boolean clickable) {
        return makeAngularBox(
            strongBorder ? ThemeSpec.CARD_STYLE_HERO : ThemeSpec.CARD_STYLE_STANDARD, clickable);
    }

    /** Header section berkarakter LingXuan dengan strip aksen emas 3dp (variasi per tipe kartu). */
    private void addAccentHeader(LinearLayout box, String title, int cardStyle) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);

        View strip = new View(this);
        GradientDrawable stripBg = new GradientDrawable();
        stripBg.setCornerRadius(dp(2));
        stripBg.setColor(cardStyle == ThemeSpec.CARD_STYLE_HERO ? C_GOLD_GLOW
            : (cardStyle == ThemeSpec.CARD_STYLE_QUIET ? ThemeSpec.withAlpha(C_GOLD, 0x66) : C_GOLD));
        strip.setBackground(stripBg);
        LinearLayout.LayoutParams sLp = new LinearLayout.LayoutParams(
            dp(ThemeSpec.ACCENT_STRIP_DP), dp(cardStyle == ThemeSpec.CARD_STYLE_HERO ? 18 : 14));
        sLp.setMargins(0, 0, dp(ThemeSpec.SPACE_ITEM_DP), 0);
        row.addView(strip, sLp);

        TextView h = new TextView(this);
        h.setText(Strings.t(title));
        h.setTextSize(ThemeSpec.TEXT_SECTION_TITLE_SP);
        h.setTypeface(typefaceMedium(true));
        h.setTextColor(cardStyle == ThemeSpec.CARD_STYLE_HERO ? C_GOLD_GLOW : C_TEXT);
        row.addView(h);
        box.addView(row);

        View line = new View(this);
        line.setBackgroundColor(cardStyle == ThemeSpec.CARD_STYLE_HERO
            ? ThemeSpec.withAlpha(C_GOLD, 0x38) : ThemeSpec.HAIRLINE);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, Math.max(1, dp(1)));
        lp.setMargins(0, dp(ThemeSpec.SPACE_ITEM_DP), 0, dp(ThemeSpec.SPACE_ITEM_DP));
        box.addView(line, lp);
    }

    private void addAccentHeader(LinearLayout box, String title) {
        addAccentHeader(box, title, ThemeSpec.CARD_STYLE_STANDARD);
    }

    private LinearLayout cardStyled(LinearLayout parent, String header, int cardStyle) {
        LinearLayout box = makeAngularBox(cardStyle, false);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.setMargins(0, 0, 0, dp(ThemeSpec.SPACE_GROUP_DP));
        box.setLayoutParams(lp);
        addAccentHeader(box, header, cardStyle);
        parent.addView(box);
        return box;
    }

    private LinearLayout card(LinearLayout parent, String header) {
        return cardStyled(parent, header, ThemeSpec.CARD_STYLE_STANDARD);
    }

    private LinearLayout cardHero(LinearLayout parent, String header) {
        return cardStyled(parent, header, ThemeSpec.CARD_STYLE_HERO);
    }

    private LinearLayout cardQuiet(LinearLayout parent, String header) {
        return cardStyled(parent, header, ThemeSpec.CARD_STYLE_QUIET);
    }

    private TextView addText(LinearLayout parent, String s, int color, int sp, boolean mono) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextColor(color);
        t.setTextSize(Math.max(ThemeSpec.TEXT_SMALL_SP, sp));
        if (mono) {
            t.setTypeface(Typeface.MONOSPACE);
            applyTabularNums(t);
        }
        t.setLineSpacing(dp(2), 1f);
        t.setPadding(0, dp(4), 0, dp(4));
        parent.addView(t);
        return t;
    }

    private void styleBtn(Button b, int mode) {
        GradientDrawable bg = new GradientDrawable();
        bg.setCornerRadius(dp(ThemeSpec.CORNER_BTN_DP));
        int textColor;
        int ripple = ThemeSpec.RIPPLE_GOLD;
        if (mode == BTN_GOLD) {
            bg.setColor(C_GOLD);
            bg.setStroke(Math.max(1, dp(1)), C_GOLD);
            textColor = ThemeSpec.ON_ACCENT;
            ripple = ThemeSpec.RIPPLE_ON_GOLD;
            b.setTypeface(typefaceMedium(false));
            b.setAlpha(1f);
        } else if (mode == BTN_GOLD_OUTLINE) {
            bg.setColor(ThemeSpec.SURFACE_RAISED);
            bg.setStroke(Math.max(1, dp(1)), ThemeSpec.withAlpha(C_GOLD, 0x77));
            textColor = C_TEXT;
            b.setTypeface(typefaceMedium(false));
            b.setAlpha(1f);
        } else if (mode == BTN_DANGER) {
            bg.setColor(C_DANGER_BG);
            bg.setStroke(Math.max(1, dp(1)), ThemeSpec.DANGER_BORDER);
            textColor = C_TEXT;
            b.setTypeface(typefaceMedium(false));
            b.setAlpha(1f);
        } else if (mode == BTN_DISABLED) {
            bg.setColor(ThemeSpec.DISABLED_BG);
            bg.setStroke(Math.max(1, dp(1)), ThemeSpec.DISABLED_BORDER);
            textColor = ThemeSpec.DISABLED_TEXT;
            b.setTypeface(Typeface.DEFAULT);
            b.setAlpha(0.60f);
        } else {
            bg.setColor(ThemeSpec.SUB_ROW);
            bg.setStroke(Math.max(1, dp(1)), ThemeSpec.HAIRLINE);
            textColor = C_TEXT;
            b.setTypeface(Typeface.DEFAULT);
            b.setAlpha(1f);
        }
        b.setBackground(mode == BTN_DISABLED ? bg : withRipple(bg, ripple));
        b.setTextColor(textColor);
    }

    private void styleBoostButtonView(Button target, boolean loading, boolean success) {
        if (target == null) return;
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(loading ? ThemeSpec.SURFACE_RAISED : (success ? C_GOLD_GLOW : C_GOLD));
        bg.setCornerRadius(dp(ThemeSpec.CORNER_BTN_DP));
        bg.setStroke(Math.max(1, dp(1)), loading ? ThemeSpec.HAIRLINE : C_GOLD);
        target.setBackground(loading ? bg : withRipple(bg, ThemeSpec.RIPPLE_ON_GOLD));
        target.setTextColor(loading ? C_TEXT : ThemeSpec.ON_ACCENT);
        target.setAlpha(loading ? 0.85f : 1f);
    }

    private void styleBoostButton(boolean loading, boolean success) {
        styleBoostButtonView(boostBtn, loading, success);
        styleBoostButtonView(homeBoostBtn, loading, success);
    }

    private Games.Game selectedFpsGame() {
        int idx = (selectedFpsGameIdx >= 0 && selectedFpsGameIdx < Games.LIST.length) ? selectedFpsGameIdx : 1;
        return Games.LIST[idx];
    }

    private void attachGoldBoostBehavior(final Button btn) {
        btn.setTypeface(typefaceMedium(false));
        btn.setMinimumHeight(dp(48));
        btn.setMinHeight(dp(48));
        styleBoostButtonView(btn, false, false);
        btn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                runBoost(selectedFpsGame().pkg, null);
            }
        });
    }

    private Button addBtn(LinearLayout parent, String label, int mode) {
        Button b = new Button(this);
        b.setText(Strings.t(label));
        b.setAllCaps(false);
        b.setTextSize(ThemeSpec.TEXT_BODY_SP);
        b.setMinHeight(dp(ThemeSpec.TOUCH_TARGET_MIN_DP));
        b.setMinimumHeight(dp(ThemeSpec.TOUCH_TARGET_MIN_DP));
        styleBtn(b, mode);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.setMargins(0, 0, 0, dp(ThemeSpec.SPACE_ITEM_DP));
        b.setLayoutParams(lp);
        b.setPadding(dp(12), dp(8), dp(12), dp(8));
        attachPressFeedback(b);
        parent.addView(b);
        return b;
    }

    private void log(final String msg) {
        final String ts = new SimpleDateFormat("HH:mm:ss", Locale.US).format(new Date());
        uiHandler.post(new Runnable() {
            @Override public void run() {
                if (logView != null) logView.append("\n[" + ts + "] " + msg);
            }
        });
    }

    private void toast(final String msg) {
        uiHandler.post(new Runnable() {
            @Override public void run() {
                if (activityDestroyed) return;
                Toast.makeText(getApplicationContext(), msg, Toast.LENGTH_SHORT).show();
            }
        });
    }

    private boolean isInstalled(String pkg) {
        if (pkg == null || pkg.isEmpty()) return false;
        try {
            PackageManager pm = getPackageManager();
            return pm != null && pm.getPackageInfo(pkg, 0) != null;
        } catch (Exception e) {
            return false;
        }
    }

    private void drainOverlayLogs() {
        List<String> extra = OverlayService.drainLogs();
        if (logView == null || extra.isEmpty()) return;
        for (String line : extra) {
            logView.append("\n" + line);
        }
    }

    private void refreshLastPlayedUi() {
        String lastGame = prefs.getString(OverlayService.PanelSpec.PREF_LAST_GAME, "");
        String lastProf = prefs.getString(OverlayService.PanelSpec.PREF_LAST_PROFILE, "");
        String activeGame = prefs.getString(OverlayService.PanelSpec.PREF_ACTIVE_GAME, "");
        if (dashLastPlayed != null) {
            dashLastPlayed.setText(OverlayService.PanelSpec.formatLastPlayed(lastGame, lastProf));
        }
        String activeText = OverlayService.PanelSpec.formatActiveStatus(activeGame);
        boolean active = activeGame != null && !activeGame.trim().isEmpty();
        if (dashBoosterStatus != null) {
            dashBoosterStatus.setText(activeText);
            dashBoosterStatus.setTextColor(active ? C_GREEN : C_MUTED);
        }
        if (launcherStatus != null) {
            launcherStatus.setText(activeText);
            launcherStatus.setTextColor(active ? C_GREEN : C_MUTED);
        }
    }

    private void buildUi() {
        buildHomePanel(panelRoots[PANEL_HOME]);
        buildBoostPanel(panelRoots[PANEL_BOOST]);
        buildToolsPanel(panelRoots[PANEL_TOOLS]);
        buildSettingsPanel(panelRoots[PANEL_SETTINGS]);
        buildAboutPanel(panelRoots[PANEL_ABOUT]);
        buildGuidePanel(panelRoots[PANEL_GUIDE]);

        refreshLastPlayedUi();
        refreshProfileUi();
        refreshGameModeUi();
        refreshOverlayUi();
        refreshCrosshairUi();
        refreshViewModeUi();
        refreshVoiceUi();
        refreshPermissionAndMotionUi();
        refreshBypassChargingUi();
        refreshAutoBatteryUi();
        refreshAutoBoostUi();
        refreshChargingPerfUi();
        refreshSystemPowerSaveUi();
        refreshScheduleUi();
        refreshAutoJunkScheduleUi();
        refreshLangUi();
        refreshDataSaverUi();
        refreshFpsDropUi();
        refreshThermalOverrideUi();
        refreshAutoCoolerUi();
        refreshBloatFreezeUi();
        // v2.15.0 (No. 101, 106, 114, 125)
        refreshSysDataSaverUi();
        refreshAutoUpdateCheckUi();
        refreshNotifPruneUi();
        refreshNotifFilterUi();
        refreshBoostAppPolicySummary();
        refreshJunkCleanUi();
        refreshStatsUi();
        refreshTournamentUi();
        refreshDpiUi();
        refreshMediaVolUi();
        refreshProfileUi();
        refreshHomeStateUi();
    }

    private void buildHomePanel(LinearLayout home) {
        // Top bar: judul app 20sp + status tenang (muncul setelah BOOST sukses, tanpa tanda seru & tanpa pill menyala)
        LinearLayout topBar = new LinearLayout(this);
        topBar.setOrientation(LinearLayout.HORIZONTAL);
        topBar.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams tbLp = new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        tbLp.setMargins(0, 0, 0, dp(ThemeSpec.SPACE_GROUP_DP));
        topBar.setLayoutParams(tbLp);

        LinearLayout titleCol = new LinearLayout(this);
        titleCol.setOrientation(LinearLayout.VERTICAL);
        titleCol.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView homeTitle = new TextView(this);
        homeTitle.setText(Strings.t("Ruang Kontrol Game"));
        homeTitle.setTextSize(ThemeSpec.TEXT_APP_TITLE_SP);
        homeTitle.setTypeface(typefaceMedium(true));
        homeTitle.setTextColor(C_TEXT);
        titleCol.addView(homeTitle);

        TextView homeSub = new TextView(this);
        homeSub.setText(Build.MODEL + " | Android " + Build.VERSION.RELEASE + " | Non-Root + Shizuku");
        homeSub.setTextSize(ThemeSpec.TEXT_SMALL_SP);
        homeSub.setTextColor(C_MUTED);
        titleCol.addView(homeSub);
        topBar.addView(titleCol);

        Button homeGuideBtn = new Button(this);
        homeGuideBtn.setText(Strings.t(FeatureGuide.TITLE));
        homeGuideBtn.setAllCaps(false);
        homeGuideBtn.setTextSize(ThemeSpec.TEXT_SMALL_SP);
        homeGuideBtn.setMinHeight(dp(ThemeSpec.TOUCH_TARGET_MIN_DP));
        homeGuideBtn.setMinimumHeight(dp(ThemeSpec.TOUCH_TARGET_MIN_DP));
        homeGuideBtn.setPadding(dp(12), dp(8), dp(12), dp(8));
        styleBtn(homeGuideBtn, BTN_GOLD_OUTLINE);
        LinearLayout.LayoutParams hgLp = new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        hgLp.setMargins(dp(ThemeSpec.SPACE_ITEM_DP), 0, dp(ThemeSpec.SPACE_ITEM_DP), 0);
        homeGuideBtn.setLayoutParams(hgLp);
        homeGuideBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { openGuidePanel(); }
        });
        topBar.addView(homeGuideBtn);

        optimizedPill = new TextView(this);
        optimizedPill.setText(Strings.t("Optimasi selesai"));
        optimizedPill.setTextSize(ThemeSpec.TEXT_SMALL_SP);
        optimizedPill.setTypeface(Typeface.MONOSPACE);
        applyTabularNums(optimizedPill);
        optimizedPill.setTextColor(C_GREEN);
        optimizedPill.setPadding(dp(12), dp(4), dp(12), dp(4));
        GradientDrawable pillBg = new GradientDrawable();
        pillBg.setColor(ThemeSpec.SUB_ROW);
        pillBg.setCornerRadius(dp(ThemeSpec.CORNER_PILL_DP));
        pillBg.setStroke(Math.max(1, dp(1)), ThemeSpec.HAIRLINE);
        optimizedPill.setBackground(pillBg);
        optimizedPill.setVisibility(View.GONE);
        topBar.addView(optimizedPill);
        home.addView(topBar);

        // Baris utama 3 kolom (komposisi layar pertama utuh tanpa band kosong)
        LinearLayout mainRow = new LinearLayout(this);
        mainRow.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams mrLp = new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f);
        mrLp.setMargins(0, 0, 0, dp(ThemeSpec.SPACE_GROUP_DP));
        mainRow.setLayoutParams(mrLp);
        home.addView(mainRow);

        // Kolom 1: Performance Status (1. Dashboard Live)
        LinearLayout colStatus = makeAngularBox(false, false);
        LinearLayout.LayoutParams csLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1.15f);
        csLp.setMargins(0, 0, dp(ThemeSpec.SPACE_GROUP_DP), 0);
        colStatus.setLayoutParams(csLp);
        mainRow.addView(colStatus);

        addAccentHeader(colStatus, "Performance Status");

        TextView psSub = new TextView(this);
        psSub.setText(Strings.t("1. Dashboard Live — data sistem per detik"));
        psSub.setTextSize(ThemeSpec.TEXT_SMALL_SP);
        psSub.setTextColor(C_MUTED);
        psSub.setPadding(0, 0, 0, dp(ThemeSpec.SPACE_ITEM_DP));
        colStatus.addView(psSub);

        LinearLayout mRow1 = new LinearLayout(this);
        mRow1.setOrientation(LinearLayout.HORIZONTAL);
        colStatus.addView(mRow1);
        TextView[] fpsCell = addHomeMetricCell(mRow1, "Refresh Rate", "-", true);
        homeFpsLabel = fpsCell[0];
        homeFpsVal = fpsCell[1];
        TextView[] pingCell = addHomeMetricCell(mRow1, "Ping 8.8.8.8", "-", false);
        homePingVal = pingCell[1];

        LinearLayout mRow2 = new LinearLayout(this);
        mRow2.setOrientation(LinearLayout.HORIZONTAL);
        colStatus.addView(mRow2);
        TextView[] cpuCell = addHomeMetricCell(mRow2, "CPU", "...", true);
        homeCpuVal = cpuCell[1];
        TextView[] ramCell = addHomeMetricCell(mRow2, "RAM", "-", false);
        homeRamVal = ramCell[1];

        homeRamDetail = new TextView(this);
        homeRamDetail.setText("RAM: -");
        homeRamDetail.setTextSize(ThemeSpec.TEXT_SMALL_SP);
        homeRamDetail.setTypeface(Typeface.MONOSPACE);
        applyTabularNums(homeRamDetail);
        homeRamDetail.setTextColor(C_MUTED);
        homeRamDetail.setPadding(0, dp(ThemeSpec.SPACE_ITEM_DP), 0, dp(ThemeSpec.SPACE_ITEM_DP));
        colStatus.addView(homeRamDetail);

        sparklineView = new SparklineView(this);
        LinearLayout.LayoutParams spLp = new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, dp(48));
        spLp.setMargins(0, 0, 0, dp(ThemeSpec.SPACE_ITEM_DP));
        colStatus.addView(sparklineView, spLp);

        dashLastPlayed = addText(colStatus, "Terakhir dimainkan: belum ada", C_SECONDARY, ThemeSpec.TEXT_SMALL_SP, false);
        dashBoosterStatus = addText(colStatus, "Status: Siap", C_MUTED, ThemeSpec.TEXT_SMALL_SP, false);

        // Kolom 2: Cincin Emas + Boost Now
        LinearLayout colRing = makeAngularBox(true, false);
        colRing.setGravity(Gravity.CENTER_HORIZONTAL);
        LinearLayout.LayoutParams crLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 0.95f);
        crLp.setMargins(0, 0, dp(ThemeSpec.SPACE_GROUP_DP), 0);
        colRing.setLayoutParams(crLp);
        mainRow.addView(colRing);

        ringView = new LingXuanRingView(this);
        ringView.setRingSizeDp(144);
        colRing.addView(ringView, new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, dp(144)));

        ringBasisView = new TextView(this);
        ringBasisView.setText("Memindai data sistem");
        ringBasisView.setTextSize(ThemeSpec.TEXT_SMALL_SP);
        ringBasisView.setTextColor(C_MUTED);
        ringBasisView.setGravity(Gravity.CENTER);
        ringBasisView.setPadding(0, dp(4), 0, dp(ThemeSpec.SPACE_ITEM_DP));
        colRing.addView(ringBasisView);

        homeBoostBtn = addBtn(colRing, "Boost Now", BTN_GOLD);
        homeBoostBtn.setTextSize(ThemeSpec.TEXT_SECTION_TITLE_SP);
        homeBoostBtn.setPadding(dp(12), dp(12), dp(12), dp(12));
        attachGoldBoostBehavior(homeBoostBtn);

        homeAssistantBtn = addBtn(colRing, OverlayService.PanelSpec.BTN_HOME_ASSISTANT_ON, BTN_GOLD_OUTLINE);
        homeAssistantBtn.setTextSize(ThemeSpec.TEXT_SMALL_SP);
        homeAssistantBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                toggleAssistant();
            }
        });

        // Kolom 3: Boost Features (4 toggle terhubung aksi nyata)
        LinearLayout colFeat = makeAngularBox(false, false);
        LinearLayout.LayoutParams cfLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1.15f);
        colFeat.setLayoutParams(cfLp);
        mainRow.addView(colFeat);

        addAccentHeader(colFeat, "Boost Features");

        TextView[] tSub = new TextView[1];
        swTurbo = addHomeToggleRow(colFeat, "Turbo Mode", "Mode penuh: 120Hz, terang, tahan update", tSub);
        homeTurboSub = tSub[0];
        swTurbo.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override public void onCheckedChanged(CompoundButton b, boolean isChecked) {
                if (updatingHomeToggles) return;
                onToggleTurboMode(isChecked);
            }
        });

        TextView[] rSub = new TextView[1];
        swRamCleaner = addHomeToggleRow(colFeat, "RAM Cleaner", "Tutup app latar & hapus cache", rSub);
        homeRamSub = rSub[0];
        swRamCleaner.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override public void onCheckedChanged(CompoundButton b, boolean isChecked) {
                if (updatingHomeToggles) return;
                onToggleRamCleaner(isChecked);
            }
        });

        TextView[] nSub = new TextView[1];
        swNetOpt = addHomeToggleRow(colFeat, "Network Optimizer", "Hentikan sinkronisasi latar", nSub);
        homeNetSub = nSub[0];
        swNetOpt.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override public void onCheckedChanged(CompoundButton b, boolean isChecked) {
                if (updatingHomeToggles) return;
                onToggleNetworkOptimizer(isChecked);
            }
        });

        TextView[] fSub = new TextView[1];
        swFpsBoost = addHomeToggleRow(colFeat, "FPS Boost", "Atur layar & driver (Flash clamp 60)", fSub);
        homeFpsSub = fSub[0];
        swFpsBoost.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override public void onCheckedChanged(CompoundButton b, boolean isChecked) {
                if (updatingHomeToggles) return;
                onToggleFpsBoost(isChecked);
            }
        });

        homeFeatureNote = new TextView(this);
        homeFeatureNote.setText("Semua toggle mengubah pengaturan sistem langsung");
        homeFeatureNote.setTextSize(ThemeSpec.TEXT_SMALL_SP);
        homeFeatureNote.setTextColor(C_MUTED);
        homeFeatureNote.setPadding(0, dp(4), 0, 0);
        colFeat.addView(homeFeatureNote);

        // Baris bawah: 4 kartu aksi cepat (jarak antar grup 16dp)
        LinearLayout bottomRow = new LinearLayout(this);
        bottomRow.setOrientation(LinearLayout.HORIZONTAL);
        home.addView(bottomRow);

        homeCardGmState = addHomeQuickCard(bottomRow, "Game Mode", "Nonaktif",
            "Terang, layar menyala & tahan update", true, new View.OnClickListener() {
                @Override public void onClick(View v) {
                    if (prefs.getBoolean("gm_active", false)) disableGameMode();
                    else enableGameMode();
                }
            });

        homeCardJunkState = addHomeQuickCard(bottomRow, "Junk Cleaner", "Siap",
            "Hapus cache via Shizuku", true, new View.OnClickListener() {
                @Override public void onClick(View v) {
                    trimCaches2G();
                }
            });

        LinearLayout tempCard = makeAngularBox(false, true);
        tempCard.setMinimumHeight(dp(ThemeSpec.TOUCH_TARGET_MIN_DP));
        LinearLayout.LayoutParams tcLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f);
        tcLp.setMargins(0, 0, dp(ThemeSpec.SPACE_GROUP_DP), 0);
        tempCard.setLayoutParams(tcLp);
        TextView tcTitle = new TextView(this);
        tcTitle.setText("Temp Monitor");
        tcTitle.setTextSize(ThemeSpec.TEXT_BODY_SP);
        tcTitle.setTypeface(typefaceMedium(false));
        tcTitle.setTextColor(C_TEXT);
        tempCard.addView(tcTitle);
        homeCardTempVal = new TextView(this);
        homeCardTempVal.setText("-");
        homeCardTempVal.setTextSize(ThemeSpec.TEXT_SECTION_TITLE_SP);
        homeCardTempVal.setTypeface(Typeface.MONOSPACE);
        applyTabularNums(homeCardTempVal);
        homeCardTempVal.setTextColor(C_TEXT);
        homeCardTempVal.setPadding(0, dp(4), 0, dp(4));
        tempCard.addView(homeCardTempVal);
        homeCardTempStatus = new TextView(this);
        homeCardTempStatus.setText("-");
        homeCardTempStatus.setTextSize(ThemeSpec.TEXT_SMALL_SP);
        homeCardTempStatus.setTextColor(C_MUTED);
        tempCard.addView(homeCardTempStatus);
        tempCard.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                SysStats.BatteryInfo b = SysStats.readBattery(MainActivity.this);
                String tMsg = (b.tempC >= 0f ? String.format(Locale.US, "%.1f°C", b.tempC) : "-")
                    + (b.levelPct >= 0 ? (" | Baterai " + b.levelPct + "%") : "");
                log("[INFO] Temp Monitor: " + tMsg);
                toast("Suhu: " + tMsg);
            }
        });
        bottomRow.addView(tempCard);

        homeCardBatSaverState = addHomeQuickCard(bottomRow, "Battery Saver", "Nonaktif",
            "Mode hemat daya (60Hz)", false, new View.OnClickListener() {
                @Override public void onClick(View v) {
                    String cur = prefs.getString("active_profile", "seimbang");
                    Games.Profile target = "hemat".equals(cur)
                        ? Games.profileById("seimbang")
                        : Games.profileById("hemat");
                    int effBright = OverlayService.PanelSpec.resolveEffectiveBrightness(
                        OverlayService.isBrightFullLocked(MainActivity.this), target.brightness);
                    prefs.edit()
                        .putString("active_profile", target.id)
                        .putInt("gm_target_bright", effBright)
                        .apply();
                    refreshProfileUi();
                    syncMotionGate();
                    refreshPermissionAndMotionUi();
                    refreshGameModeUi();
                    rebuildGameLauncher();
                    applyProfile(target, Games.LIST[selectedFpsGameIdx].pkg, false, null);
                }
            });
    }

    private TextView[] addHomeMetricCell(LinearLayout row, String label, String initVal, boolean marginRight) {
        LinearLayout cell = new LinearLayout(this);
        cell.setOrientation(LinearLayout.VERTICAL);
        cell.setPadding(dp(8), dp(8), dp(8), dp(8));
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(ThemeSpec.SUB_ROW);
        bg.setCornerRadius(dp(ThemeSpec.CORNER_BTN_DP));
        bg.setStroke(Math.max(1, dp(1)), ThemeSpec.HAIRLINE);
        cell.setBackground(bg);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        lp.setMargins(0, 0, marginRight ? dp(ThemeSpec.SPACE_ITEM_DP) : 0, dp(ThemeSpec.SPACE_ITEM_DP));
        cell.setLayoutParams(lp);

        TextView l = new TextView(this);
        l.setText(Strings.t(label));
        l.setTextSize(ThemeSpec.TEXT_SMALL_SP);
        l.setTextColor(C_MUTED);
        cell.addView(l);

        TextView v = new TextView(this);
        v.setText(initVal);
        v.setTextSize(ThemeSpec.TEXT_BODY_SP);
        v.setTypeface(Typeface.MONOSPACE);
        applyTabularNums(v);
        v.setTextColor(C_TEXT);
        v.setGravity(Gravity.END);
        v.setLayoutParams(new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        cell.addView(v);

        row.addView(cell);
        return new TextView[] { l, v };
    }

    private Switch addHomeToggleRow(LinearLayout parent, String title, String sub, TextView[] subOut) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setMinimumHeight(dp(ThemeSpec.TOUCH_TARGET_MIN_DP));
        row.setPadding(dp(12), dp(8), dp(8), dp(8));
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(ThemeSpec.SUB_ROW);
        bg.setCornerRadius(dp(ThemeSpec.CORNER_BTN_DP));
        bg.setStroke(Math.max(1, dp(1)), ThemeSpec.HAIRLINE);
        row.setBackground(bg);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.setMargins(0, 0, 0, dp(ThemeSpec.SPACE_ITEM_DP));
        row.setLayoutParams(lp);

        LinearLayout textCol = new LinearLayout(this);
        textCol.setOrientation(LinearLayout.VERTICAL);
        textCol.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView t = new TextView(this);
        t.setText(Strings.t(title));
        t.setTextSize(ThemeSpec.TEXT_BODY_SP);
        t.setTypeface(typefaceMedium(false));
        t.setTextColor(C_TEXT);
        textCol.addView(t);

        TextView s = new TextView(this);
        s.setText(Strings.t(sub));
        s.setTextSize(ThemeSpec.TEXT_SMALL_SP);
        s.setTextColor(C_MUTED);
        textCol.addView(s);
        subOut[0] = s;
        row.addView(textCol);

        Switch sw = new Switch(this);
        sw.setContentDescription(title);
        styleSwitch(sw);
        row.addView(sw);
        parent.addView(row);
        return sw;
    }

    private TextView addHomeQuickCard(LinearLayout row, String title, String stateInit, String desc,
                                      boolean marginRight, View.OnClickListener onClick) {
        LinearLayout cardBox = makeAngularBox(false, true);
        cardBox.setMinimumHeight(dp(ThemeSpec.TOUCH_TARGET_MIN_DP));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f);
        lp.setMargins(0, 0, marginRight ? dp(ThemeSpec.SPACE_GROUP_DP) : 0, 0);
        cardBox.setLayoutParams(lp);

        TextView t = new TextView(this);
        t.setText(Strings.t(title));
        t.setTextSize(ThemeSpec.TEXT_BODY_SP);
        t.setTypeface(typefaceMedium(false));
        t.setTextColor(C_TEXT);
        cardBox.addView(t);

        TextView st = new TextView(this);
        st.setText(Strings.t(stateInit));
        st.setTextSize(ThemeSpec.TEXT_BODY_SP);
        st.setTypeface(typefaceMedium(false));
        st.setTextColor(C_SECONDARY);
        st.setPadding(0, dp(4), 0, dp(4));
        cardBox.addView(st);

        TextView d = new TextView(this);
        d.setText(Strings.t(desc));
        d.setTextSize(ThemeSpec.TEXT_SMALL_SP);
        d.setTextColor(C_MUTED);
        cardBox.addView(d);

        cardBox.setOnClickListener(onClick);
        attachPressFeedback(cardBox);
        row.addView(cardBox);
        return st;
    }

    private void onToggleTurboMode(boolean on) {
        Games.Profile target = on ? Games.profileById("kompetisi") : Games.profileById("seimbang");
        int effBright = OverlayService.PanelSpec.resolveEffectiveBrightness(
            OverlayService.isBrightFullLocked(this), target.brightness);
        prefs.edit()
            .putString("active_profile", target.id)
            .putInt("gm_target_bright", effBright)
            .apply();
        refreshProfileUi();
        refreshGameModeUi();
        rebuildGameLauncher();
        log("[Home] Turbo Mode " + (on ? "ON -> Profil Kompetisi" : "OFF -> Profil Seimbang"));
        applyProfile(target, selectedFpsGame().pkg, false, new Runnable() {
            @Override public void run() { refreshHomeStateUi(); }
        });
    }

    private void onToggleRamCleaner(boolean on) {
        if (!on) {
            ramCleanerActive = false;
            log("[Home] RAM Cleaner toggle dimatikan.");
            refreshHomeStateUi();
            return;
        }
        ramCleanerActive = true;
        if (homeRamSub != null) homeRamSub.setText("Membersihkan RAM nyata...");
        log("[Home] RAM Cleaner ON: menjalankan killBackgroundProcesses + trim-caches (bila Shizuku aktif)...");
        final String targetPkg = Games.LIST[selectedFpsGameIdx].pkg;
        new Thread(new Runnable() {
            @Override public void run() {
                final String summary = OverlayService.runQuickBoostSync(MainActivity.this, targetPkg);
                uiHandler.post(new Runnable() {
                    @Override public void run() {
                        lastRamCleanerSummary = summary;
                        log("[Home RAM Cleaner] " + summary);
                        if (boostStatus != null) boostStatus.setText(summary);
                        refreshRamAppList();
                        refreshHomeStateUi();
                    }
                });
            }
        }).start();
    }

    private void onToggleNetworkOptimizer(final boolean on) {
        netOptActive = on;
        if (homeNetSub != null) {
            homeNetSub.setText(on ? "Mematikan sync latar & cek ping..." : "Mengembalikan auto-sync...");
        }
        new Thread(new Runnable() {
            @Override public void run() {
                final List<String> lines = new ArrayList<String>();
                applyBlockUpdates(on, lines);
                final int ping = SysStats.pingDnsMs(1200);
                cachedPing = ping;
                uiHandler.post(new Runnable() {
                    @Override public void run() {
                        for (String l : lines) log("[Home NetOpt] " + l);
                        log("[Home NetOpt] Ping 8.8.8.8: " + (ping >= 0 ? (ping + " ms") : "-"));
                        refreshGameModeUi();
                        refreshHomeStateUi();
                    }
                });
            }
        }).start();
    }

    private void onToggleFpsBoost(final boolean on) {
        fpsBoostActive = on;
        if (fpsHudCheckTask != null) {
            uiHandler.removeCallbacks(fpsHudCheckTask);
            fpsHudCheckTask = null;
        }
        final Games.Game g = Games.LIST[selectedFpsGameIdx];
        final int targetHz = on ? Games.clampFpsForGame(g, 120) : 60;
        if (homeFpsSub != null) {
            homeFpsSub.setText(on
                ? ("Menerapkan " + targetHz + "Hz untuk " + g.name + "...")
                : "Mengembalikan 60Hz...");
        }
        if (on) {
            if (ensureOverlayPermission("FPS Boost")) {
                try {
                    sendOverlayService(OverlayService.ACTION_HUD_ON, true, null);
                    fpsHudRequested = true;
                    log("[Home FPS Boost] Overlay FPS HUD dinyalakan.");
                    fpsHudCheckTask = new Runnable() {
                        @Override public void run() {
                            fpsHudCheckTask = null;
                            if (!fpsBoostActive || !fpsHudRequested) return;
                            if (!OverlayService.hudRunning) {
                                log("[Home FPS Boost] HUD FPS belum aktif setelah 700ms, mengirim ulang ACTION_HUD_ON sekali...");
                                try {
                                    sendOverlayService(OverlayService.ACTION_HUD_ON, true, null);
                                } catch (Exception e) {
                                    log("[GAGAL] Kirim ulang Overlay FPS: " + e.getMessage());
                                }
                                uiHandler.postDelayed(new Runnable() {
                                    @Override public void run() {
                                        refreshOverlayUi();
                                        if (!OverlayService.hudRunning && fpsBoostActive) {
                                            log("[GAGAL] Home FPS Boost: HUD FPS masih belum aktif setelah percobaan ulang.");
                                        }
                                    }
                                }, 400L);
                            }
                        }
                    };
                    uiHandler.postDelayed(fpsHudCheckTask, 700L);
                } catch (Exception e) {
                    log("[GAGAL] Nyalakan Overlay FPS: " + e.getMessage());
                }
            } else {
                log("[Home FPS Boost] Overlay FPS HUD belum aktif sampai izin overlay diberikan.");
            }
            uiHandler.postDelayed(new Runnable() {
                @Override public void run() { refreshOverlayUi(); }
            }, 200L);
        } else if (OverlayService.hudRunning || fpsHudRequested) {
            fpsHudRequested = false;
            try {
                sendOverlayService(OverlayService.ACTION_HUD_OFF, false, null);
                log("[Home FPS Boost] Overlay FPS HUD dimatikan.");
            } catch (Exception e) {
                log("[GAGAL] Matikan Overlay FPS: " + e.getMessage());
            }
            uiHandler.postDelayed(new Runnable() {
                @Override public void run() { refreshOverlayUi(); }
            }, 200L);
        }
        new Thread(new Runnable() {
            @Override public void run() {
                final List<String> lines = new ArrayList<String>();
                boolean hasShizuku = ShizukuHelper.isGranted();
                boolean canWrite = Settings.System.canWrite(MainActivity.this);
                if (hasShizuku) {
                    ShizukuHelper.Result r1 = ShizukuHelper.exec("settings put system peak_refresh_rate " + targetHz + ".0", 3000);
                    ShizukuHelper.Result r2 = ShizukuHelper.exec("settings put system min_refresh_rate " + (on ? targetHz : 60) + ".0", 3000);
                    ShizukuHelper.exec("settings put system user_refresh_rate " + targetHz, 3000);
                    lines.add((r1.ok && r2.ok ? "[OK]" : "[GAGAL]") + " FPS Boost refresh rate " + targetHz + "Hz via Shizuku");
                    String gdCmd = on
                        ? ("settings put global game_driver_opt_in_app " + g.pkg)
                        : "settings delete global game_driver_opt_in_app";
                    ShizukuHelper.Result rg = ShizukuHelper.exec(gdCmd, 3000);
                    lines.add((rg.ok ? "[OK]" : "[GAGAL]") + " game_driver_opt_in_app (" + (on ? g.pkg : "hapus") + ")");
                } else if (canWrite) {
                    try {
                        Settings.System.putString(getContentResolver(), "peak_refresh_rate", targetHz + ".0");
                        Settings.System.putString(getContentResolver(), "min_refresh_rate", (on ? targetHz : 60) + ".0");
                        Settings.System.putString(getContentResolver(), "user_refresh_rate", String.valueOf(targetHz));
                        lines.add("[OK] FPS Boost refresh rate " + targetHz + "Hz via Settings.System");
                    } catch (Exception e) {
                        lines.add("[GAGAL] FPS Boost refresh rate: " + e.getMessage());
                    }
                } else {
                    lines.add("[GAGAL] FPS Boost: butuh izin WRITE_SETTINGS atau Shizuku");
                }
                if (g.isFlash() && on) {
                    lines.add("[INFO] PUBG Mobile Flash tetap di-clamp 60Hz (terkunci 60fps resmi).");
                }
                uiHandler.post(new Runnable() {
                    @Override public void run() {
                        for (String l : lines) log("[Home FPS Boost] " + l);
                        uiHandler.postDelayed(new Runnable() {
                            @Override public void run() {
                                refreshOverlayUi();
                                refreshHomeStateUi();
                            }
                        }, 200L);
                    }
                });
            }
        }).start();
    }

    private void refreshHomeStateUi() {
        updatingHomeToggles = true;
        try {
            String activeProfId = prefs.getString("active_profile", "seimbang");
            boolean isTurbo = "kompetisi".equals(activeProfId);
            boolean isHemat = "hemat".equals(activeProfId);
            boolean gmActive = prefs.getBoolean("gm_active", false);
            boolean netOn = netOptActive || prefs.getBoolean("gm_saved_sync", false)
                || prefs.getBoolean("gm_saved_vending_op", false);
            boolean shGranted = ShizukuHelper.isGranted();
            Games.Game selGame = Games.LIST[selectedFpsGameIdx];
            int clampedHz = Games.clampFpsForGame(selGame, 120);

            if (optimizedPill != null) {
                optimizedPill.setVisibility(boostDoneOnce ? View.VISIBLE : View.GONE);
            }
            if (swTurbo != null) swTurbo.setChecked(isTurbo);
            if (homeTurboSub != null) {
                homeTurboSub.setText(isTurbo
                    ? "Aktif • 120Hz & senyap"
                    : "Profil: " + resolveProfile(activeProfId).label);
            }
            if (swRamCleaner != null) swRamCleaner.setChecked(ramCleanerActive);
            if (homeRamSub != null) {
                homeRamSub.setText(ramCleanerActive && !lastRamCleanerSummary.isEmpty()
                    ? "Selesai • lihat di Log"
                    : "Tutup app latar & hapus cache");
            }
            if (swNetOpt != null) swNetOpt.setChecked(netOn);
            if (homeNetSub != null) {
                homeNetSub.setText(netOn
                    ? "Aktif • sinkronisasi mati"
                    : "Hentikan sinkronisasi latar");
            }
            if (swFpsBoost != null) swFpsBoost.setChecked(fpsBoostActive);
            if (homeFpsSub != null) {
                homeFpsSub.setText(selGame.name + " • " + clampedHz + "Hz"
                    + (selGame.isFlash() ? " (clamp 60)" : "")
                    + (fpsBoostActive ? " • Aktif" : ""));
            }
            if (homeCardGmState != null) {
                homeCardGmState.setText(gmActive ? "Aktif" : "Nonaktif");
                homeCardGmState.setTextColor(gmActive ? C_GREEN : C_MUTED);
            }
            if (homeCardJunkState != null) {
                if (!lastJunkStatus.isEmpty()) {
                    homeCardJunkState.setText(lastJunkStatus);
                    homeCardJunkState.setTextColor(lastJunkStatus.startsWith("OK") ? C_GREEN : C_RED);
                } else {
                    homeCardJunkState.setText(shGranted ? "Siap (Shizuku)" : "Butuh Shizuku");
                    homeCardJunkState.setTextColor(shGranted ? C_SECONDARY : C_MUTED);
                }
            }
            if (homeCardBatSaverState != null) {
                homeCardBatSaverState.setText(isHemat ? "Aktif (60Hz)" : "Nonaktif");
                homeCardBatSaverState.setTextColor(isHemat ? C_GREEN : C_MUTED);
            }
        } finally {
            updatingHomeToggles = false;
        }
    }

    private void refreshPermissionAndMotionUi() {
        boolean ov = Build.VERSION.SDK_INT < 23 || Settings.canDrawOverlays(this);
        boolean ws = Build.VERSION.SDK_INT < 23 || Settings.System.canWrite(this);
        boolean mic = Build.VERSION.SDK_INT < 23
            || checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED;
        boolean sh = ShizukuHelper.isGranted();
        boolean usagePerm = SysStats.hasUsageStatsPermission(this);
        if (permStatusView != null) {
            permStatusView.setText(
                "Overlay di atas app: " + (ov ? "Aktif" : "Belum") + "\n" +
                "Ubah pengaturan sistem: " + (ws ? "Aktif" : "Belum") + "\n" +
                "Mikrofon: " + (mic ? "Aktif" : "Belum") + "\n" +
                "Akses Penggunaan: " + (usagePerm ? "Aktif" : "Belum") + "\n" +
                "Shizuku: " + (sh ? "Aktif" : ShizukuHelper.statusText(this)));
        }
        if (securityPermListView != null) {
            boolean[] states = new boolean[] { ov, ws, mic, sh };
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < SecurityCenter.Spec.DISPLAY_PERMISSIONS.length; i++) {
                String[] item = SecurityCenter.Spec.DISPLAY_PERMISSIONS[i];
                if (i > 0) sb.append('\n');
                sb.append("- ").append(item[0]).append(" [")
                    .append(i < states.length && states[i] ? "Aktif" : "Belum")
                    .append("]: ").append(item[2]);
            }
            securityPermListView.setText(sb.toString());
        }
        if (reducedMotionView != null) {
            float scale = 1f;
            try {
                scale = Settings.Global.getFloat(getContentResolver(), Settings.Global.ANIMATOR_DURATION_SCALE, 1f);
            } catch (Exception ignored) {}
            boolean motionOff = isMotionDisabled();
            String reasonNote = reducedMotion
                ? "Aktif (Reduced Motion sistem)"
                : (motionOff ? "Aktif (profil Kompetisi 0.0x)" : "Nonaktif (skala " + scale + "x)");
            reducedMotionView.setText(
                "Animasi antarmuka: " + reasonNote +
                "\nAtur Reduced Motion di Pengaturan > Aksesibilitas > Hapus animasi");
            reducedMotionView.setTextColor(motionOff ? C_GOLD_GLOW : C_TEXT);
        }
    }

    private void buildBoostPanel(LinearLayout parent) {
        // 2. BOOST & CACHE
        LinearLayout boost = cardHero(parent, "2. One-Tap BOOST");
        boostStatus = addText(boost, "Tutup app latar yang tidak dipakai (game dan sistem tetap aman)", C_MUTED, ThemeSpec.TEXT_BODY_SP, false);
        boostBatteryNoteView = addText(boost, "", C_GOLD_GLOW, ThemeSpec.TEXT_SMALL_SP, false);
        boostBatteryNoteView.setVisibility(View.GONE);
        boostAppPolicySummary = addText(boost, "", C_MUTED, ThemeSpec.TEXT_SMALL_SP, false);
        addBtn(boost, "Atur App Tutup & Lindungi", BTN_CHARCOAL).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { switchPanel(PANEL_SETTINGS, true); }
        });
        TextView[] junkSub = new TextView[1];
        swJunkClean = addHomeToggleRow(boost, GameStats.JunkClean.TITLE, "Butuh Shizuku (pm trim-caches).", junkSub);
        swJunkClean.setContentDescription("Aktifkan bersihkan sampah sebelum main");
        swJunkClean.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override public void onCheckedChanged(CompoundButton b, boolean isChecked) {
                if (updatingJunkCleanUi) return;
                prefs.edit().putBoolean(GameStats.JunkClean.PREF_ENABLED, isChecked).apply();
                log(isChecked ? "Bersihkan Sampah Sebelum Main diaktifkan (trim-caches via Shizuku sebelum game dibuka)."
                    : "Bersihkan Sampah Sebelum Main dimatikan.");
                refreshJunkCleanUi();
            }
        });
        boostBtn = addBtn(boost, "Boost sekarang", BTN_GOLD);
        boostBtn.setTextSize(ThemeSpec.TEXT_SECTION_TITLE_SP);
        boostBtn.setPadding(dp(16), dp(12), dp(16), dp(12));
        attachGoldBoostBehavior(boostBtn);
        addBtn(boost, "Pilih App Berat untuk Dihentikan", BTN_CHARCOAL).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { pickHeavyAppsDialog(); }
        });
        cacheBtn = addBtn(boost, "Bersihkan Cache Sistem", BTN_GOLD_OUTLINE);
        cacheBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { cleanCache(); }
        });

        // 2b. OPTIMASI RAM
        LinearLayout ramCard = card(parent, "2b. Optimasi RAM");
        addText(ramCard, "Info jujur: RAM fisik tidak bisa ditambah. App ini hanya hentikan app berat, cegah hidup lagi, dan hapus cache.", C_MUTED, ThemeSpec.TEXT_SMALL_SP, false);
        ramOptStatus = addText(ramCard, "Memindai app latar...", C_TEXT, ThemeSpec.TEXT_BODY_SP, false);
        addBtn(ramCard, "Segarkan Daftar App Latar", BTN_CHARCOAL).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { refreshRamAppList(); }
        });
        ramAppsBox = new LinearLayout(this);
        ramAppsBox.setOrientation(LinearLayout.VERTICAL);
        ramCard.addView(ramAppsBox);

        addBtn(ramCard, "Stop app yang dipilih", BTN_DANGER).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { stopSelectedRamApps(); }
        });
        LinearLayout ramOpRow = new LinearLayout(this);
        ramOpRow.setOrientation(LinearLayout.HORIZONTAL);
        ramCard.addView(ramOpRow);
        Button preventBtn = makeRowBtn(ramOpRow, "Cegah hidup lagi", 1f);
        styleBtn(preventBtn, BTN_GOLD_OUTLINE);
        preventBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { restrictSelectedRamApps(true); }
        });
        Button restoreAppBtn = makeRowBtn(ramOpRow, "Pulihkan", 1f);
        styleBtn(restoreAppBtn, BTN_CHARCOAL);
        restoreAppBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { restrictSelectedRamApps(false); }
        });
        ramTrimBtn = addBtn(ramCard, "Hapus Cache (Shizuku)", BTN_GOLD_OUTLINE);
        ramTrimBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { trimCaches2G(); }
        });

        // 3. PROFIL PERFORMA
        LinearLayout prof = card(parent, "3. Profil Performa");
        LinearLayout profRow = new LinearLayout(this);
        profRow.setOrientation(LinearLayout.HORIZONTAL);
        prof.addView(profRow);
        for (int i = 0; i < Games.PROFILES.length; i++) {
            final Games.Profile p = Games.PROFILES[i];
            Button b = makeRowBtn(profRow, p.label, 1f);
            b.setTextSize(ThemeSpec.TEXT_BODY_SP);
            b.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    if (isTournamentActive()) {
                        toast("Mode Turnamen aktif — profil terkunci sampai turnamen selesai");
                        log("[INFO] Ganti profil ditolak: Mode Turnamen aktif.");
                        return;
                    }
                    animateToggleTransition(v);
                    int effBright = OverlayService.PanelSpec.resolveEffectiveBrightness(
                        OverlayService.isBrightFullLocked(MainActivity.this), p.brightness);
                    prefs.edit()
                        .putString("active_profile", p.id)
                        .putInt("gm_target_bright", effBright)
                        .apply();
                    refreshProfileUi();
                    syncMotionGate();
                    refreshPermissionAndMotionUi();
                    refreshGameModeUi();
                    rebuildGameLauncher();
                    applyProfile(p, Games.LIST[selectedFpsGameIdx].pkg, true, null);
                }
            });
            profileBtns[i] = b;
        }
        customProfilesBox = new LinearLayout(this);
        customProfilesBox.setOrientation(LinearLayout.VERTICAL);
        prof.addView(customProfilesBox);
        addText(prof, CustomProfiles.Spec.HONEST_NOTE, C_MUTED, ThemeSpec.TEXT_SMALL_SP, false);
        profileStatus = addText(prof, "", C_TEXT, ThemeSpec.TEXT_BODY_SP, false);
        addBtn(prof, "Terapkan Ulang Profil Aktif", BTN_GOLD_OUTLINE).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                Games.Profile active = resolveProfile(prefs.getString("active_profile", "seimbang"));
                applyProfile(active, Games.LIST[selectedFpsGameIdx].pkg, true, null);
            }
        });
        addBtn(prof, "Buka Izin Ubah Pengaturan Sistem", BTN_CHARCOAL).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { openWriteSettings(); }
        });
        // v2.14.0: Bagikan / impor profil kustom sebagai file teks (No. 107)
        addText(prof, CustomProfiles.Share.HONEST_NOTE, C_MUTED, ThemeSpec.TEXT_SMALL_SP, false);
        LinearLayout profShareRow = new LinearLayout(this);
        profShareRow.setOrientation(LinearLayout.HORIZONTAL);
        prof.addView(profShareRow);
        Button exportProfBtn = makeRowBtn(profShareRow, "Bagikan Profil Kustom", 1f);
        exportProfBtn.setTextSize(ThemeSpec.TEXT_SMALL_SP);
        styleBtn(exportProfBtn, BTN_GOLD_OUTLINE);
        exportProfBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { exportCustomProfiles(); }
        });
        Button importProfBtn = makeRowBtn(profShareRow, "Impor Profil Kustom", 1f);
        importProfBtn.setTextSize(ThemeSpec.TEXT_SMALL_SP);
        styleBtn(importProfBtn, BTN_GOLD_OUTLINE);
        importProfBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { importCustomProfiles(); }
        });

        // 4. GAME MODE
        LinearLayout gm = card(parent, "4. Game Mode");
        gameModeStatus = addText(gm, "", C_TEXT, ThemeSpec.TEXT_BODY_SP, false);
        addText(gm, "Info jujur: Game Mode mengunci kecerahan, menjaga layar tetap menyala, dan menghentikan sinkronisasi latar. DND tidak lagi dipakai karena menghilangkan suara game di sebagian HP.", C_MUTED, ThemeSpec.TEXT_SMALL_SP, false);
        gmBrightLabel = addText(gm, "", C_TEXT, ThemeSpec.TEXT_BODY_SP, false);
        gmBrightSeek = new SeekBar(this);
        gmBrightSeek.setMax(MAX_BRIGHT - MIN_BRIGHT);
        gmBrightSeek.setMinimumHeight(dp(ThemeSpec.TOUCH_TARGET_MIN_DP));
        gmBrightSeek.setPadding(dp(8), dp(8), dp(8), dp(8));
        tintSeekBar(gmBrightSeek);
        gmBrightSeek.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                if (!fromUser) return;
                int val = progress + MIN_BRIGHT;
                prefs.edit()
                    .putBoolean(OverlayService.PREF_BRIGHT_FULL_LOCK, false)
                    .putInt("gm_target_bright", val)
                    .apply();
                gmBrightLabel.setText("Kecerahan Layar: " + val + "/255");
            }
            @Override public void onStartTrackingTouch(SeekBar seekBar) {}
            @Override public void onStopTrackingTouch(SeekBar seekBar) {
                int val = seekBar.getProgress() + MIN_BRIGHT;
                OverlayService.setBrightFullLock(MainActivity.this, false);
                log(applyBrightnessManual(val, false));
            }
        });
        gm.addView(gmBrightSeek);
        addBtn(gm, "Aktifkan Game Mode", BTN_GOLD).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                if (isTournamentActive()) {
                    toast("Mode Turnamen aktif — Game Mode terkunci sampai turnamen selesai");
                    return;
                }
                animateToggleTransition(v); enableGameMode();
            }
        });
        addBtn(gm, "Matikan Game Mode & Kembalikan", BTN_CHARCOAL).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                if (isTournamentActive()) {
                    toast("Mode Turnamen aktif — pakai tombol 'Akhiri Mode Turnamen' atau Stop Booster");
                    return;
                }
                animateToggleTransition(v); disableGameMode();
            }
        });
        addBtn(gm, "Buka Pengaturan Play Store", BTN_GOLD_OUTLINE).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { openPlayStoreSettings(); }
        });

        // 9. GAME LAUNCHER
        LinearLayout gl = card(parent, "9. Game Launcher");
        addText(gl, "Ketuk Main + Boost untuk atur profil, boost, nyalakan asisten, lalu buka game. " + OverlayService.PanelSpec.HONEST_OVERLAY_NOTE, C_MUTED, ThemeSpec.TEXT_SMALL_SP, false);
        addText(gl, GameStats.LAUNCHER_RAM_HONEST_NOTE + " " + GameStats.CustomGames.HONEST_NOTE, C_MUTED, ThemeSpec.TEXT_SMALL_SP, false);
        addText(gl, SysStats.GameDataUsage.HONEST_NOTE + " Ukuran game memakai total (app + data + cache) bila Akses Penggunaan diberikan, bila tidak tampil ukuran file APK saja.", C_MUTED, ThemeSpec.TEXT_SMALL_SP, false);
        launcherStatus = addText(gl, OverlayService.PanelSpec.formatActiveStatus(prefs.getString(OverlayService.PanelSpec.PREF_ACTIVE_GAME, "")), C_MUTED, ThemeSpec.TEXT_BODY_SP, false);
        addBtn(gl, "Cek Ulang Game Terpasang", BTN_CHARCOAL).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                rebuildGameLauncher();
                log("Daftar game diperbarui.");
            }
        });
        // v2.14.0: Urutkan launcher (No. 115) — Nama (A-Z) atau Ukuran (terbesar dulu)
        LinearLayout sortRow = new LinearLayout(this);
        sortRow.setOrientation(LinearLayout.HORIZONTAL);
        sortRow.setGravity(Gravity.CENTER_VERTICAL);
        gl.addView(sortRow);
        TextView sortLbl = new TextView(this);
        sortLbl.setText("Urutkan:");
        sortLbl.setTextColor(C_MUTED);
        sortLbl.setTextSize(ThemeSpec.TEXT_SMALL_SP);
        sortLbl.setPadding(0, 0, dp(8), 0);
        sortRow.addView(sortLbl);
        launcherSortSpinner = new Spinner(this);
        String[] sortNames = new String[] { "Nama (A-Z)", "Ukuran (terbesar dulu)" };
        ArrayAdapter<String> sortAd = new ArrayAdapter<String>(this, android.R.layout.simple_spinner_dropdown_item, sortNames);
        launcherSortSpinner.setAdapter(sortAd);
        GradientDrawable sortSpBg = new GradientDrawable();
        sortSpBg.setColor(C_CHARCOAL);
        sortSpBg.setCornerRadius(dp(ThemeSpec.CORNER_BTN_DP));
        sortSpBg.setStroke(Math.max(1, dp(1)), C_BORDER);
        launcherSortSpinner.setBackground(sortSpBg);
        launcherSortSpinner.setMinimumHeight(dp(ThemeSpec.TOUCH_TARGET_MIN_DP));
        int savedSort = prefs.getInt("launcher_sort", 0);
        launcherSortMode = (savedSort == 1) ? 1 : 0;
        launcherSortSpinner.setSelection(launcherSortMode);
        launcherSortSpinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override public void onItemSelected(AdapterView<?> parentView, View view, int pos, long id) {
                int mode = (pos == 1) ? 1 : 0;
                if (mode == launcherSortMode) return;
                launcherSortMode = mode;
                prefs.edit().putInt("launcher_sort", mode).apply();
                log("Urutan launcher: " + (mode == 1 ? "Ukuran (terbesar dulu)" : "Nama (A-Z)"));
                rebuildGameLauncher();
            }
            @Override public void onNothingSelected(AdapterView<?> parentView) {}
        });
        LinearLayout.LayoutParams sortSpLp = new LinearLayout.LayoutParams(
            0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        launcherSortSpinner.setLayoutParams(sortSpLp);
        sortRow.addView(launcherSortSpinner);
        launcherBox = new LinearLayout(this);
        launcherBox.setOrientation(LinearLayout.VERTICAL);
        gl.addView(launcherBox);
        rebuildGameLauncher();

        // v2.14.0: Game lama tidak dimainkan (No. 108) — saran bersih-bersih, tidak pernah hapus otomatis
        LinearLayout staleCard = card(parent, "Game Lama Tidak Dimainkan");
        addText(staleCard, "Game yang sudah 30 hari tidak dimainkan atau belum pernah dimainkan. Hanya saran — LingXuan tidak pernah menghapus game otomatis.", C_MUTED, ThemeSpec.TEXT_SMALL_SP, false);
        staleGamesBox = new LinearLayout(this);
        staleGamesBox.setOrientation(LinearLayout.VERTICAL);
        staleCard.addView(staleGamesBox);
        refreshStaleGamesUi();

        // 10. FPS UNLOCK
        LinearLayout fps = card(parent, "10. FPS Unlock");
        addText(fps, "Peringatan jujur: PUBG Flash dikunci 60 FPS resmi (clamp 60). PUBG biasa bisa 120 FPS tapi berisiko ban — tes di akun cadangan dulu.", C_RED, ThemeSpec.TEXT_BODY_SP, false);

        Spinner sp = new Spinner(this);
        String[] names = new String[Games.LIST.length];
        for (int i = 0; i < Games.LIST.length; i++) {
            Games.Game g = Games.LIST[i];
            names[i] = g.name + (isInstalled(g.pkg) ? " [Terpasang]" : "");
        }
        ArrayAdapter<String> ad = new ArrayAdapter<String>(this, android.R.layout.simple_spinner_dropdown_item, names);
        sp.setAdapter(ad);
        GradientDrawable spBg = new GradientDrawable();
        spBg.setColor(C_CHARCOAL);
        spBg.setCornerRadius(dp(ThemeSpec.CORNER_BTN_DP));
        spBg.setStroke(Math.max(1, dp(1)), C_BORDER);
        sp.setBackground(spBg);
        sp.setMinimumHeight(dp(ThemeSpec.TOUCH_TARGET_MIN_DP));
        sp.setSelection(selectedFpsGameIdx);
        sp.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override public void onItemSelected(AdapterView<?> parentView, View view, int pos, long id) {
                selectedFpsGameIdx = pos;
                if (view instanceof TextView) ((TextView) view).setTextColor(C_GOLD_GLOW);
                rebuildFpsUnlockControls();
                refreshHomeStateUi();
            }
            @Override public void onNothingSelected(AdapterView<?> parentView) {}
        });
        LinearLayout.LayoutParams spLp = new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        spLp.setMargins(0, 0, 0, dp(ThemeSpec.SPACE_ITEM_DP));
        sp.setLayoutParams(spLp);
        fps.addView(sp);

        fpsGameInfo = addText(fps, "", C_TEXT, ThemeSpec.TEXT_BODY_SP, false);
        fpsActionBox = new LinearLayout(this);
        fpsActionBox.setOrientation(LinearLayout.VERTICAL);
        fps.addView(fpsActionBox);

        addBtn(fps, "Izin Semua File", BTN_CHARCOAL).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { requestAllFiles(); }
        });
        addBtn(fps, "Panduan Folder Android/data", BTN_GOLD_OUTLINE).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { showDataFixGuide(); }
        });
        rebuildFpsUnlockControls();
    }

    private void buildToolsPanel(LinearLayout parent) {
        // 5. FLOATING OVERLAY
        LinearLayout ov = card(parent, "5. Floating Overlay");
        addText(ov, "Tab 'GB' di tepi kanan membuka panel kontrol cepat di atas game. " + OverlayService.PanelSpec.HONEST_OVERLAY_NOTE, C_MUTED, ThemeSpec.TEXT_SMALL_SP, false);
        overlayStatus = addText(ov, "", C_TEXT, ThemeSpec.TEXT_BODY_SP, false);
        assistantBtn = addBtn(ov, OverlayService.PanelSpec.BTN_HOME_ASSISTANT_ON, BTN_GOLD);
        assistantBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { animateToggleTransition(v); toggleAssistant(); }
        });
        overlayBtn = addBtn(ov, "Buka Floating Overlay", BTN_GOLD_OUTLINE);
        overlayBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { animateToggleTransition(v); toggleOverlay(); }
        });

        // 6. CROSSHAIR OVERLAY
        LinearLayout ch = card(parent, "6. Crosshair Overlay");
        addText(ch, "Peringatan: Hanya gambar bidikan di atas layar (bukan cheat/suntik). Coba di akun cadangan dulu.", C_RED, ThemeSpec.TEXT_BODY_SP, false);
        crosshairStatus = addText(ch, "", C_TEXT, ThemeSpec.TEXT_BODY_SP, false);
        crosshairBtn = addBtn(ch, "Tampilkan Crosshair", BTN_GOLD_OUTLINE);
        crosshairBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { animateToggleTransition(v); toggleCrosshair(); }
        });

        LinearLayout posRow = new LinearLayout(this);
        posRow.setOrientation(LinearLayout.HORIZONTAL);
        ch.addView(posRow);
        crosshairEditBtn = makeRowBtn(posRow, "Atur Posisi (Geser)", 2f);
        crosshairEditBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { animateToggleTransition(v); toggleCrosshairEditMode(); }
        });
        Button resetPosBtn = makeRowBtn(posRow, "Reset (0,0)", 1f);
        styleBtn(resetPosBtn, BTN_CHARCOAL);
        resetPosBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                prefs.edit().putInt(CrosshairView.KEY_OFFSET_X, 0).putInt(CrosshairView.KEY_OFFSET_Y, 0).apply();
                notifyCrosshairUpdate(OverlayService.crosshairEditMode);
                refreshCrosshairUi();
                log("[OK] Posisi crosshair direset ke tengah (0, 0).");
            }
        });

        addText(ch, "Preset Cepat:", C_MUTED, ThemeSpec.TEXT_SMALL_SP, false);
        LinearLayout presetRow = new LinearLayout(this);
        presetRow.setOrientation(LinearLayout.HORIZONTAL);
        ch.addView(presetRow);
        addPresetBtn(presetRow, "PUBG\n(Silang Hijau)", "pubg", BTN_GOLD_OUTLINE);
        addPresetBtn(presetRow, "Free Fire\n(Titik Kuning)", "ff", BTN_GOLD_OUTLINE);
        addPresetBtn(presetRow, "CODM\n(Lingkaran Putih)", "codm", BTN_CHARCOAL);

        addText(ch, "Bentuk:", C_MUTED, ThemeSpec.TEXT_SMALL_SP, false);
        LinearLayout shapeRow = new LinearLayout(this);
        shapeRow.setOrientation(LinearLayout.HORIZONTAL);
        ch.addView(shapeRow);
        for (int i = 0; i < CrosshairView.SHAPE_LABELS.length; i++) {
            final int idx = i;
            Button b = makeRowBtn(shapeRow, CrosshairView.SHAPE_LABELS[i], 1f);
            b.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    animateToggleTransition(v);
                    prefs.edit().putInt(CrosshairView.KEY_SHAPE, idx).apply();
                    notifyCrosshairUpdate(OverlayService.crosshairEditMode);
                    refreshCrosshairUi();
                }
            });
            chShapeBtns[i] = b;
        }

        addText(ch, "Warna:", C_MUTED, ThemeSpec.TEXT_SMALL_SP, false);
        LinearLayout colorRow = new LinearLayout(this);
        colorRow.setOrientation(LinearLayout.HORIZONTAL);
        ch.addView(colorRow);
        for (int i = 0; i < CrosshairView.COLOR_LABELS.length; i++) {
            final int idx = i;
            Button b = makeRowBtn(colorRow, CrosshairView.COLOR_LABELS[i], 1f);
            b.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    animateToggleTransition(v);
                    prefs.edit().putInt(CrosshairView.KEY_COLOR, idx).apply();
                    notifyCrosshairUpdate(OverlayService.crosshairEditMode);
                    refreshCrosshairUi();
                }
            });
            chColorBtns[i] = b;
        }

        chSizeLabel = addText(ch, "", C_TEXT, ThemeSpec.TEXT_BODY_SP, false);
        chSizeSeek = addSeekBar(ch, CrosshairView.MAX_SIZE_DP - CrosshairView.MIN_SIZE_DP,
            CrosshairView.KEY_SIZE, CrosshairView.MIN_SIZE_DP);
        chThickLabel = addText(ch, "", C_TEXT, ThemeSpec.TEXT_BODY_SP, false);
        chThickSeek = addSeekBar(ch, CrosshairView.MAX_THICK_DP - CrosshairView.MIN_THICK_DP,
            CrosshairView.KEY_THICK, CrosshairView.MIN_THICK_DP);
        chAlphaLabel = addText(ch, "", C_TEXT, ThemeSpec.TEXT_BODY_SP, false);
        chAlphaSeek = addSeekBar(ch, CrosshairView.MAX_ALPHA_PCT - CrosshairView.MIN_ALPHA_PCT,
            CrosshairView.KEY_ALPHA, CrosshairView.MIN_ALPHA_PCT);

        // 7. VOICE CHANGER (OFFLINE)
        LinearLayout vc = card(parent, "7. Voice Changer (Offline)");
        addText(vc, "Info jujur: Fitur ini untuk rekam lalu ubah suara secara offline. Android non-root tidak mengizinkan aplikasi mengubah suara secara live di dalam game lain.", C_RED, ThemeSpec.TEXT_BODY_SP, false);
        voiceStatus = addText(vc, "", C_TEXT, ThemeSpec.TEXT_BODY_SP, false);
        voiceRecBtn = addBtn(vc, "Rekam Suara", BTN_DANGER);
        voiceRecBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { animateToggleTransition(v); toggleVoiceRecord(); }
        });
        addText(vc, "Pilih Efek:", C_MUTED, ThemeSpec.TEXT_SMALL_SP, false);
        LinearLayout effRow1 = new LinearLayout(this);
        effRow1.setOrientation(LinearLayout.HORIZONTAL);
        vc.addView(effRow1);
        LinearLayout effRow2 = new LinearLayout(this);
        effRow2.setOrientation(LinearLayout.HORIZONTAL);
        vc.addView(effRow2);
        for (int i = 0; i < VoiceChanger.Dsp.EFFECT_LABELS.length; i++) {
            final int idx = i;
            LinearLayout targetRow = (i < 3) ? effRow1 : effRow2;
            Button b = makeRowBtn(targetRow, VoiceChanger.Dsp.EFFECT_LABELS[i], 1f);
            b.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    animateToggleTransition(v);
                    selectedVoiceEffect = idx;
                    refreshVoiceUi();
                    log("Efek suara dipilih: " + VoiceChanger.Dsp.EFFECT_LABELS[idx]);
                }
            });
            voiceEffectBtns[i] = b;
        }
        LinearLayout vcActRow = new LinearLayout(this);
        vcActRow.setOrientation(LinearLayout.HORIZONTAL);
        vc.addView(vcActRow);
        voicePlayBtn = makeRowBtn(vcActRow, "Putar Hasil", 1f);
        styleBtn(voicePlayBtn, BTN_GOLD_OUTLINE);
        voicePlayBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { animateToggleTransition(v); toggleVoicePlay(); }
        });
        Button voiceSaveBtn = makeRowBtn(vcActRow, "Simpan WAV", 1f);
        styleBtn(voiceSaveBtn, BTN_CHARCOAL);
        voiceSaveBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { saveVoiceWav(); }
        });

        // MODE IPAD VIEW (NON-ROOT VIA SHIZUKU wm size + wm density, TANPA TULIS FILE GAME)
        LinearLayout ipadCard = card(parent, IpadView.Spec.TITLE);
        addText(ipadCard, IpadView.Spec.HONEST_WARNING, C_RED, ThemeSpec.TEXT_BODY_SP, false);
        addText(ipadCard, IpadView.Spec.SHIZUKU_REQUIRED_NOTE, C_MUTED, ThemeSpec.TEXT_SMALL_SP, false);
        ipadViewStatus = addText(ipadCard, "", C_TEXT, ThemeSpec.TEXT_BODY_SP, true);

        selectedIpadModeId = prefs.getString(IpadView.Spec.PREF_SELECTED_MODE, IpadView.Spec.MODE_4_3);
        if (!IpadView.Spec.modeById(selectedIpadModeId).available) {
            selectedIpadModeId = IpadView.Spec.MODE_4_3;
        }
        addText(ipadCard, "Pilih Rasio (3 Mode):", C_MUTED, ThemeSpec.TEXT_SMALL_SP, false);
        LinearLayout ipadModeRow = new LinearLayout(this);
        ipadModeRow.setOrientation(LinearLayout.HORIZONTAL);
        ipadCard.addView(ipadModeRow);
        for (int i = 0; i < IpadView.Spec.MODES.length; i++) {
            final IpadView.Spec.Mode m = IpadView.Spec.MODES[i];
            Button mb = makeRowBtn(ipadModeRow, m.label, 1f);
            if (!m.available) {
                mb.setEnabled(false);
                styleBtn(mb, BTN_DISABLED);
            } else {
                mb.setOnClickListener(new View.OnClickListener() {
                    @Override public void onClick(View v) {
                        animateToggleTransition(v);
                        selectedIpadModeId = m.id;
                        prefs.edit().putString(IpadView.Spec.PREF_SELECTED_MODE, m.id).apply();
                        refreshIpadViewUi();
                        log("Rasio Mode iPad View dipilih: " + m.label + " (" + m.shortDesc + ").");
                    }
                });
            }
            ipadModeBtns[i] = mb;
        }
        ipadModeNote = addText(ipadCard, "", C_GOLD_GLOW, ThemeSpec.TEXT_SMALL_SP, false);
        addText(ipadCard, IpadView.Spec.LETTERBOX_UNAVAILABLE_REASON, C_MUTED, ThemeSpec.TEXT_SMALL_SP, false);

        addText(ipadCard, "Game yang Dibuka (Reuse Main + Boost):", C_MUTED, ThemeSpec.TEXT_SMALL_SP, false);
        selectedIpadGameIdx = 0;
        for (int i = 0; i < 3 && i < Games.LIST.length; i++) {
            if (isInstalled(Games.LIST[i].pkg)) {
                selectedIpadGameIdx = i;
                break;
            }
        }
        Spinner ipadSp = new Spinner(this);
        String[] ipadGameNames = new String[Games.LIST.length];
        for (int i = 0; i < Games.LIST.length; i++) {
            Games.Game g = Games.LIST[i];
            ipadGameNames[i] = g.name + (isInstalled(g.pkg) ? " [Terpasang]" : "");
        }
        ArrayAdapter<String> ipadAd = new ArrayAdapter<String>(
            this, android.R.layout.simple_spinner_dropdown_item, ipadGameNames);
        ipadSp.setAdapter(ipadAd);
        GradientDrawable ipadSpBg = new GradientDrawable();
        ipadSpBg.setColor(C_CHARCOAL);
        ipadSpBg.setCornerRadius(dp(ThemeSpec.CORNER_BTN_DP));
        ipadSpBg.setStroke(Math.max(1, dp(1)), C_BORDER);
        ipadSp.setBackground(ipadSpBg);
        ipadSp.setMinimumHeight(dp(ThemeSpec.TOUCH_TARGET_MIN_DP));
        ipadSp.setSelection(selectedIpadGameIdx);
        ipadSp.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override public void onItemSelected(AdapterView<?> parentView, View view, int pos, long id) {
                selectedIpadGameIdx = pos;
                if (view instanceof TextView) ((TextView) view).setTextColor(C_GOLD_GLOW);
            }
            @Override public void onNothingSelected(AdapterView<?> parentView) {}
        });
        LinearLayout.LayoutParams ipadSpLp = new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        ipadSpLp.setMargins(0, dp(4), 0, dp(ThemeSpec.SPACE_ITEM_DP));
        ipadSp.setLayoutParams(ipadSpLp);
        ipadCard.addView(ipadSp);

        ipadApplyBtn = addBtn(ipadCard, IpadView.Spec.BTN_APPLY_LAUNCH, BTN_GOLD);
        ipadApplyBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                animateToggleTransition(v);
                applyIpadViewAndLaunch();
            }
        });
        ipadRestoreBtn = addBtn(ipadCard, IpadView.Spec.BTN_RESTORE, BTN_GOLD_OUTLINE);
        ipadRestoreBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                animateToggleTransition(v);
                restoreIpadViewManual();
            }
        });
        ipadShizukuBtn = addBtn(ipadCard, IpadView.Spec.BTN_GOTO_SHIZUKU, BTN_CHARCOAL);
        ipadShizukuBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                openShizukuPanelWithGuide();
            }
        });

        // v2.5.0 — Grafik Ping (No. 17)
        LinearLayout pingCard = card(parent, "Grafik Ping Selama Main");
        addText(pingCard, "Ping ke 8.8.8.8 diukur dashboard tiap ~3 detik (skala 0–200 ms, 30 sampel terakhir).", C_MUTED, ThemeSpec.TEXT_SMALL_SP, false);
        pingSparkline = new SparklineView(this, GameStats.PingHistory.MAX_MS);
        LinearLayout.LayoutParams pingSpLp = new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, dp(72));
        pingSpLp.setMargins(0, dp(4), 0, dp(4));
        pingSparkline.setLayoutParams(pingSpLp);
        pingCard.addView(pingSparkline);
        pingStatusView = addText(pingCard, "Belum ada sampel ping.", C_TEXT, ThemeSpec.TEXT_BODY_SP, false);

        // v2.9.0: Tes ping ke server game (No. 56)
        LinearLayout gamePingCard = card(parent, NetworkTools.GamePing.TITLE);
        addText(gamePingCard, NetworkTools.GamePing.HONEST_NOTE, C_MUTED, ThemeSpec.TEXT_SMALL_SP, false);
        gamePingResultView = addText(gamePingCard, "Belum dites. Ketuk Mulai Tes Ping.", C_TEXT, ThemeSpec.TEXT_SMALL_SP, true);
        gamePingBtn = addBtn(gamePingCard, NetworkTools.GamePing.BTN_START, BTN_GOLD_OUTLINE);
        gamePingBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { runGamePingTest(); }
        });

        // v2.9.0: Tes kecepatan internet unduh saja (No. 64)
        LinearLayout speedCard = card(parent, NetworkTools.SpeedTest.TITLE);
        addText(speedCard, NetworkTools.SpeedTest.HONEST_NOTE, C_MUTED, ThemeSpec.TEXT_SMALL_SP, false);
        speedTestResultView = addText(speedCard, "Belum dites. Ketuk Mulai Tes Unduh.", C_TEXT, ThemeSpec.TEXT_SMALL_SP, true);
        speedTestBtn = addBtn(speedCard, NetworkTools.SpeedTest.BTN_START, BTN_GOLD_OUTLINE);
        speedTestBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { runInternetSpeedTest(); }
        });

        // v2.5.0 — Statistik Game + Bagikan (No. 26 & 40)
        LinearLayout statsCard = card(parent, "Statistik Game");
        addText(statsCard, "Sesi tercatat otomatis saat game dibuka lewat Main + Boost dan selesai saat Stop Booster. Total jam & jumlah sesi tersimpan lokal di HP.", C_MUTED, ThemeSpec.TEXT_SMALL_SP, false);
        statsStatusView = addText(statsCard, "Belum ada sesi tercatat.", C_TEXT, ThemeSpec.TEXT_BODY_SP, false);
        addBtn(statsCard, "Bagikan Statistik Sesi (Gambar)", BTN_GOLD).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { shareSessionStats(); }
        });
        addBtn(statsCard, "Hapus Semua Statistik", BTN_CHARCOAL).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                SharedPreferences.Editor ed = prefs.edit();
                for (Games.Game g : GameStats.CustomGames.allLauncherGames(prefs)) {
                    ed.remove(GameStats.statsMinutesKey(g.pkg));
                    ed.remove(GameStats.statsSessionsKey(g.pkg));
                }
                ed.remove(GameStats.PREF_LAST_SESSION_SUMMARY)
                    .remove(GameStats.PREF_LAST_SESSION_MS)
                    .remove(GameStats.PREF_BEST_AVG_FPS)
                    .remove(GameStats.PREF_LONGEST_SESSION_MS);
                for (GameStats.Milestones.Def d : GameStats.Milestones.ALL) {
                    ed.remove(GameStats.Milestones.unlockKey(d.id));
                }
                ed.apply();
                log("Semua statistik game dihapus.");
                refreshStatsUi();
                refreshMilestonesUi();
            }
        });

        // v2.14.0 — Pencapaian Pribadi / milestone (No. 111)
        LinearLayout milestoneCard = card(parent, "Pencapaian Pribadi");
        addText(milestoneCard, GameStats.Milestones.HONEST_NOTE, C_MUTED, ThemeSpec.TEXT_SMALL_SP, false);
        milestonesStatusView = addText(milestoneCard, "Belum ada pencapaian.", C_TEXT, ThemeSpec.TEXT_BODY_SP, false);
        refreshMilestonesUi();

        // v2.5.0 — Mode Turnamen (No. 30)
        LinearLayout tourneyCard = card(parent, GameStats.Tournament.TITLE);
        addText(tourneyCard, GameStats.Tournament.HONEST_NOTE, C_MUTED, ThemeSpec.TEXT_SMALL_SP, false);
        tournamentStatusView = addText(tourneyCard, "Mode Turnamen: Nonaktif", C_TEXT, ThemeSpec.TEXT_BODY_SP, false);
        tournamentCountdownView = addText(tourneyCard, "", C_GOLD_GLOW, ThemeSpec.TEXT_BODY_SP, false);
        LinearLayout tourneyDurRow = new LinearLayout(this);
        tourneyDurRow.setOrientation(LinearLayout.HORIZONTAL);
        tourneyCard.addView(tourneyDurRow);
        for (int i = 0; i < GameStats.Tournament.DURATION_OPTIONS_MIN.length; i++) {
            final int durMin = GameStats.Tournament.DURATION_OPTIONS_MIN[i];
            tournamentDurBtns[i] = makeRowBtn(tourneyDurRow, durMin + " mnt", 1f);
            tournamentDurBtns[i].setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    selectedTournamentDurMin = durMin;
                    refreshTournamentUi();
                }
            });
        }
        tournamentBtn = addBtn(tourneyCard, "Mulai Mode Turnamen", BTN_GOLD);
        tournamentBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                if (isTournamentActive()) {
                    endTournament(false);
                } else {
                    startTournament();
                }
            }
        });

        // v2.5.0 — DPI per Game (No. 21)
        LinearLayout dpiCard = card(parent, GameStats.DpiPerGame.TITLE);
        addText(dpiCard, GameStats.DpiPerGame.HONEST_NOTE, C_MUTED, ThemeSpec.TEXT_SMALL_SP, false);
        dpiGameSpinner = new Spinner(this);
        String[] dpiNames = new String[Games.LIST.length];
        for (int i = 0; i < Games.LIST.length; i++) {
            Games.Game g = Games.LIST[i];
            dpiNames[i] = g.name + (isInstalled(g.pkg) ? " [Terpasang]" : "");
        }
        ArrayAdapter<String> dpiAd = new ArrayAdapter<String>(this, android.R.layout.simple_spinner_dropdown_item, dpiNames);
        dpiGameSpinner.setAdapter(dpiAd);
        GradientDrawable dpiSpBg = new GradientDrawable();
        dpiSpBg.setColor(C_CHARCOAL);
        dpiSpBg.setCornerRadius(dp(ThemeSpec.CORNER_BTN_DP));
        dpiSpBg.setStroke(Math.max(1, dp(1)), C_BORDER);
        dpiGameSpinner.setBackground(dpiSpBg);
        dpiGameSpinner.setMinimumHeight(dp(ThemeSpec.TOUCH_TARGET_MIN_DP));
        dpiGameSpinner.setSelection(selectedDpiGameIdx);
        dpiGameSpinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override public void onItemSelected(AdapterView<?> parentView, View view, int pos, long id) {
                selectedDpiGameIdx = pos;
                if (view instanceof TextView) ((TextView) view).setTextColor(C_GOLD_GLOW);
                refreshDpiUi();
            }
            @Override public void onNothingSelected(AdapterView<?> parentView) {}
        });
        LinearLayout.LayoutParams dpiSpLp = new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        dpiSpLp.setMargins(0, 0, 0, dp(ThemeSpec.SPACE_ITEM_DP));
        dpiGameSpinner.setLayoutParams(dpiSpLp);
        dpiCard.addView(dpiGameSpinner);
        LinearLayout dpiRow = new LinearLayout(this);
        dpiRow.setOrientation(LinearLayout.HORIZONTAL);
        dpiCard.addView(dpiRow);
        for (int i = 0; i < GameStats.DpiPerGame.DPI_OPTIONS.length; i++) {
            final int dpi = GameStats.DpiPerGame.DPI_OPTIONS[i];
            dpiOptionBtns[i] = makeRowBtn(dpiRow, GameStats.DpiPerGame.formatDpiLabel(dpi), 1f);
            dpiOptionBtns[i].setTextSize(ThemeSpec.TEXT_SMALL_SP);
            dpiOptionBtns[i].setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    Games.Game g = Games.LIST[selectedDpiGameIdx];
                    prefs.edit().putInt(GameStats.DpiPerGame.prefKey(g.pkg), dpi).apply();
                    log("DPI " + g.name + " diatur ke " + GameStats.DpiPerGame.formatDpiLabel(dpi)
                        + " (berlaku saat game dibuka lewat Main + Boost).");
                    refreshDpiUi();
                }
            });
        }
        dpiStatusView = addText(dpiCard, "", C_TEXT, ThemeSpec.TEXT_BODY_SP, false);

        // Volume Media per Game (No. 69)
        LinearLayout volCard = card(parent, GameStats.MediaVolume.TITLE);
        addText(volCard, GameStats.MediaVolume.HONEST_NOTE, C_MUTED, ThemeSpec.TEXT_SMALL_SP, false);
        mediaVolGameSpinner = new Spinner(this);
        String[] volNames = new String[Games.LIST.length];
        for (int i = 0; i < Games.LIST.length; i++) {
            Games.Game g = Games.LIST[i];
            volNames[i] = g.name + (isInstalled(g.pkg) ? " [Terpasang]" : "");
        }
        ArrayAdapter<String> volAd = new ArrayAdapter<String>(
            this, android.R.layout.simple_spinner_dropdown_item, volNames);
        mediaVolGameSpinner.setAdapter(volAd);
        GradientDrawable volSpBg = new GradientDrawable();
        volSpBg.setColor(C_CHARCOAL);
        volSpBg.setCornerRadius(dp(ThemeSpec.CORNER_BTN_DP));
        volSpBg.setStroke(Math.max(1, dp(1)), C_BORDER);
        mediaVolGameSpinner.setBackground(volSpBg);
        mediaVolGameSpinner.setMinimumHeight(dp(ThemeSpec.TOUCH_TARGET_MIN_DP));
        mediaVolGameSpinner.setSelection(selectedMediaVolGameIdx);
        mediaVolGameSpinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override public void onItemSelected(AdapterView<?> parentView, View view, int pos, long id) {
                selectedMediaVolGameIdx = pos;
                if (view instanceof TextView) ((TextView) view).setTextColor(C_GOLD_GLOW);
                refreshMediaVolUi();
            }
            @Override public void onNothingSelected(AdapterView<?> parentView) {}
        });
        LinearLayout.LayoutParams volSpLp = new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        volSpLp.setMargins(0, 0, 0, dp(ThemeSpec.SPACE_ITEM_DP));
        mediaVolGameSpinner.setLayoutParams(volSpLp);
        volCard.addView(mediaVolGameSpinner);
        mediaVolStatusView = addText(volCard, "", C_TEXT, ThemeSpec.TEXT_BODY_SP, false);
        mediaVolSeek = new SeekBar(this);
        mediaVolSeek.setMax(100);
        mediaVolSeek.setMinimumHeight(dp(ThemeSpec.TOUCH_TARGET_MIN_DP));
        mediaVolSeek.setPadding(dp(8), dp(8), dp(8), dp(8));
        tintSeekBar(mediaVolSeek);
        mediaVolSeek.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                if (!fromUser || updatingMediaVolUi) return;
                Games.Game g = Games.LIST[selectedMediaVolGameIdx];
                if (mediaVolStatusView != null) {
                    mediaVolStatusView.setText(g.name + ": " + progress + "% (berlaku saat dibuka lewat Main + Boost)");
                }
            }
            @Override public void onStartTrackingTouch(SeekBar seekBar) {}
            @Override public void onStopTrackingTouch(SeekBar seekBar) {
                Games.Game g = Games.LIST[selectedMediaVolGameIdx];
                int pct = GameStats.MediaVolume.clampPct(seekBar.getProgress());
                prefs.edit().putInt(GameStats.MediaVolume.prefKey(g.pkg), pct).apply();
                log("Volume media " + g.name + " diatur ke " + pct + "% (berlaku saat dibuka lewat Main + Boost).");
                refreshMediaVolUi();
            }
        });
        volCard.addView(mediaVolSeek);
        addBtn(volCard, "Hapus", BTN_CHARCOAL).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                Games.Game g = Games.LIST[selectedMediaVolGameIdx];
                prefs.edit().remove(GameStats.MediaVolume.prefKey(g.pkg)).apply();
                log("Pengaturan volume media " + g.name + " dihapus (kembali ke volume HP saat ini).");
                refreshMediaVolUi();
            }
        });

        // Kalibrasi Sound Radar (No. 10: diagnostik AudioPlaybackCapture RMS)
        LinearLayout calibCard = card(parent, SoundRadarEngine.Calibration.TITLE);
        addText(calibCard, SoundRadarEngine.Calibration.HONEST_NOTE, C_MUTED, ThemeSpec.TEXT_SMALL_SP, false);
        radarCalibStatusView = addText(calibCard, "", C_TEXT, ThemeSpec.TEXT_SMALL_SP, true);
        radarCalibStartBtn = addBtn(calibCard, SoundRadarEngine.Calibration.BTN_START, BTN_GOLD_OUTLINE);
        radarCalibStartBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { startSoundRadarCalibrationFlow(); }
        });
        radarCalibApplyBtn = addBtn(calibCard, SoundRadarEngine.Calibration.BTN_APPLY_REC, BTN_CHARCOAL);
        radarCalibApplyBtn.setVisibility(View.GONE);
        radarCalibApplyBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { applyCalibratedSensitivity(); }
        });

        // Pemulihan Darurat (No. 44)
        LinearLayout restoreCard = card(parent, "Pemulihan Darurat");
        addText(restoreCard,
            "Akhiri Mode Turnamen, pulihkan DPI, iPad View, Game Mode, dan volume media tersimpan dalam satu ketukan. Mode View dan Sound Radar tidak disentuh.",
            C_MUTED, ThemeSpec.TEXT_SMALL_SP, false);
        restoreAllBtn = addBtn(restoreCard, "Pulihkan Semua", BTN_GOLD_OUTLINE);
        restoreAllBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { runRestoreAll(); }
        });

        // 7b. MODE VIEW (filter visual layar, TANPA PIN)
        LinearLayout vmCard = card(parent, ViewModeOverlayView.Spec.TITLE);
        addText(vmCard, ViewModeOverlayView.Spec.HONEST_NOTE, C_GOLD_GLOW, ThemeSpec.TEXT_SMALL_SP, false);
        viewModeStatus = addText(vmCard, "", C_TEXT, ThemeSpec.TEXT_SMALL_SP, true);
        LinearLayout vmPresetRow = new LinearLayout(this);
        vmPresetRow.setOrientation(LinearLayout.HORIZONTAL);
        vmCard.addView(vmPresetRow);
        for (int i = 0; i < ViewModeOverlayView.Spec.PRESET_IDS.length; i++) {
            final String pid = ViewModeOverlayView.Spec.PRESET_IDS[i];
            Button pb = makeRowBtn(vmPresetRow, ViewModeOverlayView.Spec.PRESET_LABELS[i], 1f);
            pb.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    animateToggleTransition(v);
                    setViewModePreset(pid);
                }
            });
            viewModePresetBtns[i] = pb;
        }
        viewModeIntensityLabel = addText(vmCard, "", C_TEXT, ThemeSpec.TEXT_BODY_SP, true);
        viewModeIntensitySeek = new SeekBar(this);
        viewModeIntensitySeek.setMax(ViewModeOverlayView.Spec.MAX_INTENSITY);
        viewModeIntensitySeek.setMinimumHeight(dp(ThemeSpec.TOUCH_TARGET_MIN_DP));
        viewModeIntensitySeek.setPadding(dp(8), dp(8), dp(8), dp(8));
        tintSeekBar(viewModeIntensitySeek);
        int savedVmInt = ViewModeOverlayView.Spec.clampIntensity(
            prefs.getInt(ViewModeOverlayView.Spec.PREF_INTENSITY, ViewModeOverlayView.Spec.DEFAULT_INTENSITY));
        viewModeIntensitySeek.setProgress(savedVmInt);
        viewModeIntensitySeek.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                int val = ViewModeOverlayView.Spec.clampIntensity(progress);
                if (viewModeIntensityLabel != null) {
                    viewModeIntensityLabel.setText("Intensitas filter: " + val + "%");
                }
                if (!fromUser) return;
                prefs.edit().putInt(ViewModeOverlayView.Spec.PREF_INTENSITY, val).apply();
                if (OverlayService.viewModeRunning) {
                    try { sendOverlayService(OverlayService.ACTION_VIEW_MODE_UPDATE, false, null); }
                    catch (Exception ignored) {}
                }
            }
            @Override public void onStartTrackingTouch(SeekBar seekBar) {}
            @Override public void onStopTrackingTouch(SeekBar seekBar) {
                int val = ViewModeOverlayView.Spec.clampIntensity(seekBar.getProgress());
                log("[OK] Intensitas Mode View diset ke " + val + "%.");
                refreshViewModeUi();
            }
        });
        vmCard.addView(viewModeIntensitySeek);
        viewModeToggleBtn = addBtn(vmCard, ViewModeOverlayView.Spec.BTN_START, BTN_GOLD);
        viewModeToggleBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { animateToggleTransition(v); toggleViewMode(); }
        });

        // 7c. SOUND RADAR LANGKAH KAKI (FFT L/R + perkiraan jarak + meter live + log event langkah)
        LinearLayout srCard = cardHero(parent, "7c. " + SoundRadarEngine.Spec.TITLE);
        addText(srCard, SoundRadarEngine.Spec.HONEST_PROTOTYPE_NOTE, C_GOLD_GLOW, ThemeSpec.TEXT_BODY_SP, false);
        addText(srCard, SoundRadarEngine.Spec.CAPTURE_TECH_NOTE, C_MUTED, ThemeSpec.TEXT_SMALL_SP, false);

        toolsRadarView = new SoundRadarView(this, false);
        LinearLayout.LayoutParams srvLp = new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, dp(92));
        srvLp.setMargins(0, dp(ThemeSpec.SPACE_ITEM_DP), 0, dp(ThemeSpec.SPACE_ITEM_DP));
        srCard.addView(toolsRadarView, srvLp);

        soundRadarMeterLabel = addText(srCard, "Level audio live: 0%", C_MUTED, ThemeSpec.TEXT_SMALL_SP, true);
        soundRadarMeterBar = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        soundRadarMeterBar.setMax(100);
        soundRadarMeterBar.setProgress(0);
        if (Build.VERSION.SDK_INT >= 21) {
            soundRadarMeterBar.setProgressTintList(ColorStateList.valueOf(ThemeSpec.ACCENT));
            soundRadarMeterBar.setProgressBackgroundTintList(ColorStateList.valueOf(ThemeSpec.CHARCOAL));
        }
        LinearLayout.LayoutParams meterLp = new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, dp(10));
        meterLp.setMargins(0, dp(4), 0, dp(ThemeSpec.SPACE_ITEM_DP));
        srCard.addView(soundRadarMeterBar, meterLp);

        soundRadarStatus = addText(srCard, "", C_TEXT, ThemeSpec.TEXT_SMALL_SP, true);
        soundRadarCalibRecView = addText(srCard, "", C_MUTED, ThemeSpec.TEXT_SMALL_SP, false);
        soundRadarBtn = addBtn(srCard, SoundRadarEngine.Spec.BTN_START, BTN_GOLD);
        soundRadarBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { animateToggleTransition(v); toggleSoundRadar(); }
        });

        soundRadarSensLabel = addText(srCard, "", C_TEXT, ThemeSpec.TEXT_BODY_SP, true);
        soundRadarSensSeek = new SeekBar(this);
        soundRadarSensSeek.setMax(80);
        soundRadarSensSeek.setMinimumHeight(dp(ThemeSpec.TOUCH_TARGET_MIN_DP));
        soundRadarSensSeek.setPadding(dp(8), dp(8), dp(8), dp(8));
        tintSeekBar(soundRadarSensSeek);
        float savedSens = SoundRadarEngine.Calibration.resolveEffectiveSensitivity(
            prefs.contains(SoundRadarEngine.Spec.PREF_SENSITIVITY),
            prefs.getFloat(SoundRadarEngine.Spec.PREF_SENSITIVITY, SoundRadarEngine.Spec.DEFAULT_SENSITIVITY),
            prefs.getString(SoundRadarEngine.Calibration.PREF_LAST_STATUS, ""),
            prefs.getFloat(SoundRadarEngine.Calibration.PREF_LAST_REC_SENS, -1f));
        soundRadarSensSeek.setProgress(SoundRadarEngine.Spec.sensitivityToProgress(savedSens));
        soundRadarSensSeek.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                float s = SoundRadarEngine.Spec.progressToSensitivity(progress);
                if (soundRadarSensLabel != null) {
                    soundRadarSensLabel.setText(String.format(Locale.US, "Sensitivitas Langkah: %d%%", Math.round(s * 100f)));
                }
                if (!fromUser) return;
                prefs.edit().putFloat(SoundRadarEngine.Spec.PREF_SENSITIVITY, s).apply();
                if (OverlayService.soundRadarRunning) {
                    Intent cfg = new Intent(MainActivity.this, OverlayService.class);
                    cfg.setAction(OverlayService.ACTION_SOUND_RADAR_CONFIG);
                    cfg.putExtra(OverlayService.EXTRA_RADAR_SENSITIVITY, s);
                    try { startService(cfg); } catch (Exception ignored) {}
                }
            }
            @Override public void onStartTrackingTouch(SeekBar seekBar) {}
            @Override public void onStopTrackingTouch(SeekBar seekBar) {
                float s = SoundRadarEngine.Spec.progressToSensitivity(seekBar.getProgress());
                log(String.format(Locale.US, "[OK] Sensitivitas Sound Radar diset ke %d%%", Math.round(s * 100f)));
            }
        });
        srCard.addView(soundRadarSensSeek);

        addText(srCard, "Log langkah terakhir (sesi ini)", C_SECONDARY, ThemeSpec.TEXT_SMALL_SP, false);
        soundRadarStepLogView = addText(srCard, "Belum ada langkah terdeteksi di sesi ini", C_MUTED, ThemeSpec.TEXT_SMALL_SP, true);

    }

    private void buildSettingsPanel(LinearLayout parent) {
        // v2.9.0: Pengaturan Bahasa Inggris/Indonesia (No. 67)
        LinearLayout langCard = card(parent, "Bahasa / Language");
        addText(langCard, "Indonesia adalah bahasa bawaan. Pengaturan tersimpan lokal dan diterapkan ulang saat diubah. Teks yang belum diterjemahkan tetap tampil dalam bahasa Indonesia.", C_MUTED, ThemeSpec.TEXT_SMALL_SP, false);
        langStatusView = addText(langCard, "", C_TEXT, ThemeSpec.TEXT_SMALL_SP, false);
        LinearLayout langRow = new LinearLayout(this);
        langRow.setOrientation(LinearLayout.HORIZONTAL);
        langCard.addView(langRow);
        langIdBtn = makeRowBtn(langRow, "Indonesia", 1f);
        langIdBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { setAppLanguage(Strings.LANG_ID); }
        });
        langEnBtn = makeRowBtn(langRow, "English", 1f);
        langEnBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { setAppLanguage(Strings.LANG_EN); }
        });

        // 8. SHIZUKU
        LinearLayout sh = card(parent, "8. Shizuku");
        addText(sh, "Aktifkan Shizuku untuk fitur lanjutan tanpa root.", C_MUTED, ThemeSpec.TEXT_SMALL_SP, false);
        shizukuStatus = addText(sh, "Memeriksa status Shizuku...", C_TEXT, ThemeSpec.TEXT_BODY_SP, false);
        addBtn(sh, "Buka Aplikasi Shizuku", BTN_GOLD_OUTLINE).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                if (ShizukuHelper.openManager(MainActivity.this)) {
                    log("Membuka Shizuku...");
                } else {
                    log("[GAGAL] Shizuku belum terpasang (paket: " + ShizukuHelper.MANAGER_PKG + "). Install dari Play Store.");
                    toast("Shizuku belum terpasang");
                }
            }
        });
        shizukuPermBtn = addBtn(sh, "Minta Izin Shizuku", BTN_GOLD);
        shizukuPermBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                String res = ShizukuHelper.requestPermission();
                log(res);
                toast(res);
                refreshShizukuUi();
            }
        });
        shizukuTestBtn = addBtn(sh, "Tes Shizuku", BTN_GOLD_OUTLINE);
        shizukuTestBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { testShizukuShell(); }
        });
        addBtn(sh, "Panduan Aktifkan Shizuku", BTN_CHARCOAL).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                log(ShizukuHelper.pairingGuide());
                toast("Panduan Shizuku ditampilkan di Log bawah");
            }
        });

        // v2.12.0: Boost Sistem (Shizuku uid 2000 non-root)
        LinearLayout sysBoostCard = card(parent, Automation.SystemBoost.TITLE);
        addText(sysBoostCard, Automation.SystemBoost.HONEST_NOTE, C_MUTED, ThemeSpec.TEXT_SMALL_SP, false);
        TextView[] sysBoostSub = new TextView[1];
        swSystemBoost = addHomeToggleRow(sysBoostCard, Automation.SystemBoost.TITLE, "", sysBoostSub);
        swSystemBoost.setContentDescription("Aktifkan Boost Sistem lewat Shizuku");
        systemBoostStatusView = sysBoostSub[0];
        swSystemBoost.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override public void onCheckedChanged(CompoundButton b, boolean isChecked) {
                if (updatingSystemBoostUi) return;
                prefs.edit().putBoolean(Automation.SystemBoost.PREF_ENABLED, isChecked).apply();
                log(isChecked
                    ? "[OK] Boost Sistem (Shizuku) diaktifkan (berjalan saat Boost bila Shizuku aktif)."
                    : "[OK] Boost Sistem (Shizuku) dinonaktifkan.");
                refreshSystemBoostUi();
            }
        });

        // v2.16.0 (Bagian D): Nonaktifkan Batas Thermal (Shizuku, default MATI demi keamanan)
        LinearLayout thermalCard = card(parent, Automation.ThermalOverride.TITLE);
        addText(thermalCard, Automation.ThermalOverride.HONEST_NOTE, C_GOLD_GLOW, ThemeSpec.TEXT_SMALL_SP, false);
        TextView[] thermalSub = new TextView[1];
        swThermalOverride = addHomeToggleRow(thermalCard, Automation.ThermalOverride.TITLE, "", thermalSub);
        swThermalOverride.setContentDescription("Aktifkan nonaktifkan batas thermal lewat Shizuku");
        thermalOverrideStatusView = thermalSub[0];
        swThermalOverride.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override public void onCheckedChanged(CompoundButton b, boolean isChecked) {
                if (updatingThermalOverrideUi) return;
                prefs.edit().putBoolean(Automation.ThermalOverride.PREF_ENABLED, isChecked).apply();
                if (isChecked) {
                    log("[OK] Nonaktifkan Batas Thermal (Shizuku) diaktifkan (berjalan saat Game Mode aktif, auto-reset >= 45°C).");
                    if (prefs.getBoolean("gm_active", false)) {
                        new Thread(new Runnable() {
                            @Override public void run() {
                                final List<String> lines = Automation.ThermalOverride.applyIfEnabledSync(MainActivity.this);
                                uiHandler.post(new Runnable() {
                                    @Override public void run() {
                                        for (String l : lines) log(l);
                                        refreshThermalOverrideUi();
                                    }
                                });
                            }
                        }).start();
                    }
                } else {
                    log("[OK] Nonaktifkan Batas Thermal (Shizuku) dimatikan.");
                    if (Automation.ThermalOverride.isActive(MainActivity.this)) {
                        new Thread(new Runnable() {
                            @Override public void run() {
                                final List<String> lines = Automation.ThermalOverride.resetSync(MainActivity.this, "dimatikan pengguna");
                                uiHandler.post(new Runnable() {
                                    @Override public void run() {
                                        for (String l : lines) log(l);
                                        refreshThermalOverrideUi();
                                    }
                                });
                            }
                        }).start();
                    }
                }
                refreshThermalOverrideUi();
            }
        });

        // v2.16.0 (Bagian F): Pendingin Otomatis (default AKTIF, ambang 40/42/44°C, histeresis 2°C)
        LinearLayout coolerCard = cardHero(parent, Automation.AutoCooler.TITLE);
        addText(coolerCard, Automation.AutoCooler.HONEST_NOTE, C_MUTED, ThemeSpec.TEXT_SMALL_SP, false);
        TextView[] coolerSub = new TextView[1];
        swAutoCooler = addHomeToggleRow(coolerCard, Automation.AutoCooler.TITLE, "", coolerSub);
        swAutoCooler.setContentDescription("Aktifkan pendingin otomatis saat Game Mode");
        autoCoolerStatusView = coolerSub[0];
        swAutoCooler.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override public void onCheckedChanged(CompoundButton b, boolean isChecked) {
                if (updatingAutoCoolerUi) return;
                prefs.edit().putBoolean(Automation.AutoCooler.PREF_ENABLED, isChecked).apply();
                log("[OK] Pendingin Otomatis: " + (isChecked ? "Aktif" : "Nonaktif"));
                if (!isChecked) {
                    new Thread(new Runnable() {
                        @Override public void run() {
                            final List<String> lines = Automation.AutoCooler.restoreSync(MainActivity.this, "dimatikan pengguna");
                            uiHandler.post(new Runnable() {
                                @Override public void run() {
                                    for (String l : lines) log(l);
                                    refreshAutoCoolerUi();
                                }
                            });
                        }
                    }).start();
                }
                refreshAutoCoolerUi();
            }
        });
        addText(coolerCard, "Ambang suhu mulai pendinginan:", C_SECONDARY, ThemeSpec.TEXT_SMALL_SP, false);
        LinearLayout coolerThrRow = new LinearLayout(this);
        coolerThrRow.setOrientation(LinearLayout.HORIZONTAL);
        coolerCard.addView(coolerThrRow);
        for (int i = 0; i < Automation.AutoCooler.THRESHOLD_OPTIONS.length; i++) {
            final int thrOpt = Automation.AutoCooler.THRESHOLD_OPTIONS[i];
            Button tb = makeRowBtn(coolerThrRow, thrOpt + "°C", 1f);
            tb.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    animateToggleTransition(v);
                    prefs.edit().putInt(Automation.AutoCooler.PREF_THRESHOLD_C, thrOpt).apply();
                    log("[OK] Ambang Pendingin Otomatis diset ke " + thrOpt + "°C.");
                    refreshAutoCoolerUi();
                }
            });
            autoCoolerThrBtns[i] = tb;
        }

        // v2.16.0 (Bagian E): Bekukan Aplikasi Bawaan (Shizuku, daftar kurasi aman)
        LinearLayout bloatCard = card(parent, Automation.BloatwareFreeze.TITLE);
        addText(bloatCard, Automation.BloatwareFreeze.HONEST_NOTE, C_MUTED, ThemeSpec.TEXT_SMALL_SP, false);
        bloatFreezeStatusView = addText(bloatCard, "", C_TEXT, ThemeSpec.TEXT_SMALL_SP, false);
        LinearLayout bloatBtnRow = new LinearLayout(this);
        bloatBtnRow.setOrientation(LinearLayout.HORIZONTAL);
        bloatCard.addView(bloatBtnRow);
        Button bloatScanBtn = makeRowBtn(bloatBtnRow, "Pindai Ulang", 1f);
        styleBtn(bloatScanBtn, BTN_CHARCOAL);
        bloatScanBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { refreshBloatFreezeUi(); }
        });
        bloatUnfreezeAllBtn = makeRowBtn(bloatBtnRow, "Cairkan Semua", 1f);
        styleBtn(bloatUnfreezeAllBtn, BTN_GOLD_OUTLINE);
        bloatUnfreezeAllBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { runBloatUnfreezeAll(); }
        });
        bloatFreezeListBox = new LinearLayout(this);
        bloatFreezeListBox.setOrientation(LinearLayout.VERTICAL);
        bloatCard.addView(bloatFreezeListBox);

        // v2.13.0: Mode Tes Live Terpadu (No. 91)
        LinearLayout liveTestCard = card(parent, SecurityCenter.LiveCheck.TITLE);
        addText(liveTestCard, SecurityCenter.LiveCheck.HONEST_NOTE, C_MUTED, ThemeSpec.TEXT_SMALL_SP, false);
        liveTestStatusView = addText(liveTestCard, "Belum pernah diuji sesi ini.", C_TEXT, ThemeSpec.TEXT_SMALL_SP, false);
        liveTestRunBtn = addBtn(liveTestCard, SecurityCenter.LiveCheck.BTN_RUN_ALL, BTN_GOLD);
        liveTestRunBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { runLiveTestAll(); }
        });
        liveTestListBox = new LinearLayout(this);
        liveTestListBox.setOrientation(LinearLayout.VERTICAL);
        liveTestCard.addView(liveTestListBox);
        refreshLiveTestRows(SecurityCenter.LiveCheck.initialUntestedItems());

        // Izin Sistem & Reduced Motion
        LinearLayout permCard = card(parent, "Izin Sistem & Animasi");
        permStatusView = addText(permCard, "Memeriksa izin", C_TEXT, ThemeSpec.TEXT_BODY_SP, true);
        LinearLayout permRow = new LinearLayout(this);
        permRow.setOrientation(LinearLayout.HORIZONTAL);
        permCard.addView(permRow);
        Button bWrite = makeRowBtn(permRow, "Izin Pengaturan", 1f);
        styleBtn(bWrite, BTN_CHARCOAL);
        bWrite.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { openWriteSettings(); }
        });
        Button bOv = makeRowBtn(permRow, "Izin Overlay", 1f);
        styleBtn(bOv, BTN_CHARCOAL);
        bOv.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { ensureOverlayPermission("Overlay"); }
        });
        reducedMotionView = addText(permCard, "", C_TEXT, ThemeSpec.TEXT_SMALL_SP, false);

        // BYPASS CHARGING v2.19.0 (JUJUR: pengingat + kontrol pengisian best-effort via Shizuku, BUKAN bypass hardware)
        LinearLayout bypassCard = card(parent, BypassCharging.Spec.TITLE);
        addText(bypassCard, BypassCharging.Spec.HONEST_NOTE, C_GOLD_GLOW, ThemeSpec.TEXT_SMALL_SP, false);

        LinearLayout bypassToggleRow = new LinearLayout(this);
        bypassToggleRow.setOrientation(LinearLayout.HORIZONTAL);
        bypassToggleRow.setGravity(Gravity.CENTER_VERTICAL);
        bypassToggleRow.setMinimumHeight(dp(ThemeSpec.TOUCH_TARGET_MIN_DP));
        bypassToggleRow.setPadding(dp(12), dp(8), dp(8), dp(8));
        GradientDrawable btBg = new GradientDrawable();
        btBg.setColor(ThemeSpec.SUB_ROW);
        btBg.setCornerRadius(dp(ThemeSpec.CORNER_BTN_DP));
        btBg.setStroke(Math.max(1, dp(1)), ThemeSpec.HAIRLINE);
        bypassToggleRow.setBackground(btBg);
        LinearLayout.LayoutParams btLp = new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        btLp.setMargins(0, dp(4), 0, dp(ThemeSpec.SPACE_ITEM_DP));
        bypassToggleRow.setLayoutParams(btLp);
        TextView btLabel = new TextView(this);
        btLabel.setText("Pengingat batas baterai saat Game Mode");
        btLabel.setTextSize(ThemeSpec.TEXT_BODY_SP);
        btLabel.setTextColor(C_TEXT);
        btLabel.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        bypassToggleRow.addView(btLabel);
        swBypassCharging = new Switch(this);
        swBypassCharging.setContentDescription("Aktifkan pengingat Bypass Charging");
        styleSwitch(swBypassCharging);
        swBypassCharging.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override public void onCheckedChanged(CompoundButton b, boolean isChecked) {
                if (updatingBypassUi) return;
                prefs.edit().putBoolean(BypassCharging.Spec.PREF_ENABLED, isChecked).apply();
                if (isChecked && Build.VERSION.SDK_INT >= 33
                    && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                    requestPermissions(new String[] { Manifest.permission.POST_NOTIFICATIONS }, REQ_NOTIF);
                }
                chargeAlertSentInCycle = false;
                log("[OK] Pengingat Bypass Charging: " + (isChecked ? "Aktif" : "Nonaktif"));
                refreshBypassChargingUi();
            }
        });
        bypassToggleRow.addView(swBypassCharging);
        bypassCard.addView(bypassToggleRow);

        addText(bypassCard, "Batas baterai pengingat (default 80%)", C_MUTED, ThemeSpec.TEXT_SMALL_SP, false);
        LinearLayout limitRow = new LinearLayout(this);
        limitRow.setOrientation(LinearLayout.HORIZONTAL);
        bypassCard.addView(limitRow);
        for (int i = 0; i < BypassCharging.Spec.LIMIT_OPTIONS.length; i++) {
            final int pct = BypassCharging.Spec.LIMIT_OPTIONS[i];
            Button lb = makeRowBtn(limitRow, pct + "%", 1f);
            lb.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    prefs.edit().putInt(BypassCharging.Spec.PREF_LIMIT_PCT, pct).apply();
                    chargeAlertSentInCycle = false;
                    log("[OK] Batas pengingat baterai diset ke " + pct + "%");
                    refreshBypassChargingUi();
                }
            });
            bypassLimitBtns[i] = lb;
        }

        bypassLiveStatus = addText(bypassCard, "Memantau baterai", C_TEXT, ThemeSpec.TEXT_SMALL_SP, true);
        bypassAlertBanner = addText(bypassCard, "", C_RED, ThemeSpec.TEXT_BODY_SP, false);
        bypassAlertBanner.setVisibility(View.GONE);
        bypassSysfsView = addText(bypassCard, "Memeriksa jalur kontrol pengisian", C_MUTED, ThemeSpec.TEXT_SMALL_SP, true);
        bypassSupportView = addText(bypassCard, "Dukungan HP ini: belum diuji", C_TEXT, ThemeSpec.TEXT_SMALL_SP, true);
        bypassStateView = addText(bypassCard, "Keadaan: pengingat saja (kontrol otomatis mati)", C_MUTED, ThemeSpec.TEXT_SMALL_SP, true);
        LinearLayout bypassTestRow = new LinearLayout(this);
        bypassTestRow.setOrientation(LinearLayout.HORIZONTAL);
        bypassCard.addView(bypassTestRow);
        bypassTestBtn = makeRowBtn(bypassTestRow, "Uji Dukungan HP Ini", 1f);
        bypassTestBtn.setContentDescription("Uji dukungan kontrol pengisian di HP ini lewat Shizuku");
        bypassTestBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { runBypassSupportTest(); }
        });
        TextView[] bypassAutoSub = new TextView[1];
        swBypassAuto = addHomeToggleRow(bypassCard,
            "Hentikan Ngecas di Batas (Bila Didukung)", "", bypassAutoSub);
        swBypassAuto.setContentDescription("Aktifkan hentikan ngecas di batas bila didukung");
        swBypassAuto.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override public void onCheckedChanged(CompoundButton b, boolean isChecked) {
                if (updatingBypassUi) return;
                prefs.edit().putBoolean(BypassCharging.Spec.PREF_AUTO_ENABLED, isChecked).apply();
                log("[OK] Kontrol pengisian otomatis: " + (isChecked
                    ? "Aktif (berhenti di batas saat Game Mode, bila HP mendukung)"
                    : "Nonaktif"));
                if (!isChecked) {
                    runBypassRestoreAsync("dimatikan pengguna");
                } else {
                    evaluateBypassControlAsync(SysStats.readBattery(MainActivity.this));
                }
                refreshBypassChargingUi();
            }
        });


        // v2.13.0: Pengingat cabut charger saat baterai 100% (No. 99)
        LinearLayout fullChargeCard = card(parent, Automation.FullChargeReminder.TITLE);
        addText(fullChargeCard, Automation.FullChargeReminder.HONEST_NOTE, C_MUTED, ThemeSpec.TEXT_SMALL_SP, false);
        TextView[] fullChargeSub = new TextView[1];
        swFullChargeRemind = addHomeToggleRow(fullChargeCard, Automation.FullChargeReminder.TITLE, "", fullChargeSub);
        swFullChargeRemind.setContentDescription("Aktifkan pengingat cabut charger saat baterai 100%");
        fullChargeStatusView = fullChargeSub[0];
        swFullChargeRemind.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override public void onCheckedChanged(CompoundButton b, boolean isChecked) {
                if (updatingFullChargeUi) return;
                prefs.edit().putBoolean(Automation.FullChargeReminder.PREF_ENABLED, isChecked).apply();
                if (isChecked && Build.VERSION.SDK_INT >= 33
                    && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                    requestPermissions(new String[] { Manifest.permission.POST_NOTIFICATIONS }, REQ_NOTIF);
                }
                Automation.FullChargeReminder.resetSession();
                log("[OK] Pengingat Cabut Charger (100%): " + (isChecked ? "Aktif" : "Nonaktif"));
                refreshFullChargeUi();
            }
        });

        // OTOMATISASI v2.4.0 — Hemat Baterai Otomatis (No. 13)
        LinearLayout autoBatCard = card(parent, Automation.BatteryAuto.TITLE);
        addText(autoBatCard, "Baterai di bawah 20% saat Game Mode aktif: profil pindah otomatis ke Hemat. Pulih ke profil sebelumnya bila di-charge di atas 25%.", C_MUTED, ThemeSpec.TEXT_SMALL_SP, false);
        TextView[] autoBatSub = new TextView[1];
        swAutoBatSaver = addHomeToggleRow(autoBatCard, "Hemat Baterai Otomatis", "", autoBatSub);
        swAutoBatSaver.setContentDescription("Aktifkan hemat baterai otomatis");
        autoBatLiveStatus = autoBatSub[0];
        swAutoBatSaver.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override public void onCheckedChanged(CompoundButton b, boolean isChecked) {
                if (updatingAutoBatUi) return;
                prefs.edit().putBoolean(Automation.BatteryAuto.PREF_ENABLED, isChecked).apply();
                if (!isChecked) {
                    prefs.edit().putBoolean(Automation.BatteryAuto.PREF_TRIGGERED, false).apply();
                }
                log(isChecked ? "Hemat Baterai Otomatis diaktifkan (ambang < 20%, pulih > 25% saat charge)."
                    : "Hemat Baterai Otomatis dimatikan.");
                refreshAutoBatteryUi();
                updateAutoBatterySaverLive(SysStats.readBattery(MainActivity.this));
            }
        });
        autoBatBanner = addText(autoBatCard, "", C_GOLD_GLOW, ThemeSpec.TEXT_BODY_SP, false);
        autoBatBanner.setVisibility(View.GONE);

        // OTOMATISASI v2.8.0 — Auto-Boost Game dari Luar (No. 43)
        LinearLayout autoBoostCard = card(parent, Automation.AutoBoost.TITLE);
        addText(autoBoostCard, Automation.AutoBoost.HONEST_NOTE, C_MUTED, ThemeSpec.TEXT_SMALL_SP, false);
        TextView[] autoBoostSub = new TextView[1];
        swAutoBoostExt = addHomeToggleRow(autoBoostCard, Automation.AutoBoost.TITLE, "", autoBoostSub);
        swAutoBoostExt.setContentDescription("Aktifkan Auto-Boost saat game dibuka dari luar");
        autoBoostStatusView = autoBoostSub[0];
        swAutoBoostExt.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override public void onCheckedChanged(CompoundButton b, boolean isChecked) {
                if (updatingAutoBoostUi) return;
                prefs.edit().putBoolean(Automation.AutoBoost.PREF_ENABLED, isChecked).apply();
                if (isChecked && !SysStats.hasUsageStatsPermission(MainActivity.this)) {
                    log("[INFO] Auto-Boost diaktifkan, tetapi izin Akses Penggunaan belum diberikan.");
                    toast("Izinkan Akses Penggunaan agar Auto-Boost bisa mendeteksi game");
                } else {
                    log(isChecked ? "Auto-Boost saat game dibuka diaktifkan (jeda min 30 dtk)."
                        : "Auto-Boost saat game dibuka dimatikan.");
                }
                refreshAutoBoostUi();
            }
        });
        autoBoostPermBtn = addBtn(autoBoostCard, "Buka Pengaturan Akses Penggunaan", BTN_GOLD_OUTLINE);
        autoBoostPermBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { openUsageAccessSettings(); }
        });

        // OTOMATISASI v2.8.0 — Mode Performa Saat Charging (No. 50)
        LinearLayout chargePerfCard = card(parent, Automation.ChargingPerf.TITLE);
        addText(chargePerfCard, Automation.ChargingPerf.HONEST_NOTE, C_MUTED, ThemeSpec.TEXT_SMALL_SP, false);
        TextView[] chargePerfSub = new TextView[1];
        swChargingPerf = addHomeToggleRow(chargePerfCard, Automation.ChargingPerf.TITLE, "", chargePerfSub);
        swChargingPerf.setContentDescription("Aktifkan Mode Performa saat charging");
        chargingPerfStatusView = chargePerfSub[0];
        swChargingPerf.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override public void onCheckedChanged(CompoundButton b, boolean isChecked) {
                if (updatingChargingPerfUi) return;
                prefs.edit().putBoolean(Automation.ChargingPerf.PREF_ENABLED, isChecked).apply();
                log(isChecked ? "Mode Performa saat charging diaktifkan (Hemat sistem dan baterai < 20% tetap menang)."
                    : "Mode Performa saat charging dimatikan.");
                refreshChargingPerfUi();
                updateAutoBatterySaverLive(SysStats.readBattery(MainActivity.this));
            }
        });

        // OTOMATISASI v2.8.0 — Ikuti Mode Hemat Sistem (No. 88)
        LinearLayout sysPsCard = card(parent, Automation.SystemPowerSave.TITLE);
        addText(sysPsCard, Automation.SystemPowerSave.HONEST_NOTE, C_MUTED, ThemeSpec.TEXT_SMALL_SP, false);
        TextView[] sysPsSub = new TextView[1];
        swSysPowerSave = addHomeToggleRow(sysPsCard, Automation.SystemPowerSave.TITLE, "", sysPsSub);
        swSysPowerSave.setContentDescription("Aktifkan Ikuti Mode Hemat Sistem");
        sysPowerSaveStatusView = sysPsSub[0];
        swSysPowerSave.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override public void onCheckedChanged(CompoundButton b, boolean isChecked) {
                if (updatingSysPowerSaveUi) return;
                prefs.edit().putBoolean(Automation.SystemPowerSave.PREF_ENABLED, isChecked).apply();
                log(isChecked ? "Ikuti Mode Hemat Sistem diaktifkan (prioritas tertinggi)."
                    : "Ikuti Mode Hemat Sistem dimatikan.");
                refreshSystemPowerSaveUi();
                updateAutoBatterySaverLive(SysStats.readBattery(MainActivity.this));
            }
        });

        // OTOMATISASI v2.4.0 — Jadwal Game Mode (No. 20)
        LinearLayout schedCard = card(parent, Automation.Schedule.TITLE);
        addText(schedCard, Automation.Schedule.HONEST_BG_NOTE, C_GOLD_GLOW, ThemeSpec.TEXT_SMALL_SP, false);
        TextView[] schedSub = new TextView[1];
        swGmSchedule = addHomeToggleRow(schedCard, "Jadwal Game Mode", "", schedSub);
        swGmSchedule.setContentDescription("Aktifkan jadwal Game Mode");
        schedStatusView = schedSub[0];
        swGmSchedule.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override public void onCheckedChanged(CompoundButton b, boolean isChecked) {
                if (updatingSchedUi) return;
                prefs.edit().putBoolean(Automation.Schedule.PREF_ENABLED, isChecked).apply();
                log(isChecked ? "Jadwal Game Mode diaktifkan." : "Jadwal Game Mode dimatikan.");
                refreshScheduleUi();
            }
        });
        LinearLayout schedTimeRow = new LinearLayout(this);
        schedTimeRow.setOrientation(LinearLayout.HORIZONTAL);
        schedCard.addView(schedTimeRow);
        schedStartBtn = makeRowBtn(schedTimeRow, "Mulai 19:00", 1f);
        styleBtn(schedStartBtn, BTN_CHARCOAL);
        schedStartBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { showScheduleTimePicker(true); }
        });
        schedEndBtn = makeRowBtn(schedTimeRow, "Selesai 23:00", 1f);
        styleBtn(schedEndBtn, BTN_CHARCOAL);
        schedEndBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { showScheduleTimePicker(false); }
        });
        LinearLayout schedDayRow = new LinearLayout(this);
        schedDayRow.setOrientation(LinearLayout.HORIZONTAL);
        schedCard.addView(schedDayRow);
        for (int i = 0; i < 7; i++) {
            final int day = i;
            schedDayBtns[i] = makeRowBtn(schedDayRow, Automation.Schedule.DAY_LABELS[i], 1f);
            schedDayBtns[i].setTextSize(ThemeSpec.TEXT_SMALL_SP);
            schedDayBtns[i].setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    int mask = prefs.getInt(Automation.Schedule.PREF_DAYS_MASK, Automation.Schedule.DEFAULT_DAYS_MASK);
                    prefs.edit().putInt(Automation.Schedule.PREF_DAYS_MASK, Automation.Schedule.toggleDay(mask, day)).apply();
                    refreshScheduleUi();
                }
            });
        }

        // v2.9.0: Jadwal bersihkan sampah otomatis (No. 63)
        LinearLayout autoJunkCard = card(parent, Automation.AutoJunkSchedule.TITLE);
        addText(autoJunkCard, Automation.AutoJunkSchedule.HONEST_NOTE, C_GOLD_GLOW, ThemeSpec.TEXT_SMALL_SP, false);
        TextView[] autoJunkSub = new TextView[1];
        swAutoJunkSched = addHomeToggleRow(autoJunkCard, Automation.AutoJunkSchedule.TITLE, "", autoJunkSub);
        swAutoJunkSched.setContentDescription("Aktifkan jadwal bersihkan sampah otomatis");
        autoJunkStatusView = autoJunkSub[0];
        swAutoJunkSched.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override public void onCheckedChanged(CompoundButton b, boolean isChecked) {
                if (updatingAutoJunkUi) return;
                prefs.edit().putBoolean(Automation.AutoJunkSchedule.PREF_ENABLED, isChecked).apply();
                log(isChecked ? "Jadwal Bersihkan Sampah Otomatis diaktifkan."
                    : "Jadwal Bersihkan Sampah Otomatis dimatikan.");
                refreshAutoJunkScheduleUi();
            }
        });
        autoJunkTimeBtn = addBtn(autoJunkCard, "Jam 04:00", BTN_CHARCOAL);
        autoJunkTimeBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { showAutoJunkTimePicker(); }
        });
        LinearLayout autoJunkDayRow = new LinearLayout(this);
        autoJunkDayRow.setOrientation(LinearLayout.HORIZONTAL);
        autoJunkCard.addView(autoJunkDayRow);
        for (int i = 0; i < 7; i++) {
            final int day = i;
            autoJunkDayBtns[i] = makeRowBtn(autoJunkDayRow, Automation.Schedule.DAY_LABELS[i], 1f);
            autoJunkDayBtns[i].setTextSize(ThemeSpec.TEXT_SMALL_SP);
            autoJunkDayBtns[i].setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    int mask = prefs.getInt(Automation.AutoJunkSchedule.PREF_DAYS_MASK,
                        Automation.AutoJunkSchedule.DEFAULT_DAYS_MASK);
                    prefs.edit().putInt(Automation.AutoJunkSchedule.PREF_DAYS_MASK,
                        Automation.Schedule.toggleDay(mask, day)).apply();
                    refreshAutoJunkScheduleUi();
                }
            });
        }

        // v2.13.0: Hapus cache internal LingXuan otomatis tiap minggu (No. 137)
        LinearLayout weeklyCacheCard = card(parent, Automation.WeeklyCacheClean.TITLE);
        addText(weeklyCacheCard, Automation.WeeklyCacheClean.HONEST_NOTE, C_MUTED, ThemeSpec.TEXT_SMALL_SP, false);
        TextView[] weeklyCacheSub = new TextView[1];
        swWeeklyCacheClean = addHomeToggleRow(weeklyCacheCard, Automation.WeeklyCacheClean.TITLE, "", weeklyCacheSub);
        swWeeklyCacheClean.setContentDescription("Aktifkan hapus cache internal mingguan");
        weeklyCacheStatusView = weeklyCacheSub[0];
        swWeeklyCacheClean.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override public void onCheckedChanged(CompoundButton b, boolean isChecked) {
                if (updatingWeeklyCacheUi) return;
                prefs.edit().putBoolean(Automation.WeeklyCacheClean.PREF_ENABLED, isChecked).apply();
                log("[OK] Hapus Cache Internal Mingguan: " + (isChecked ? "Aktif" : "Nonaktif"));
                refreshWeeklyCacheUi();
            }
        });

        // v2.14.0: Hapus statistik lama otomatis (No. 124)
        LinearLayout statsPruneCard = card(parent, Automation.StatsPrune.TITLE);
        addText(statsPruneCard, Automation.StatsPrune.HONEST_NOTE, C_MUTED, ThemeSpec.TEXT_SMALL_SP, false);
        TextView[] statsPruneSub = new TextView[1];
        swStatsPrune = addHomeToggleRow(statsPruneCard, Automation.StatsPrune.TITLE, "", statsPruneSub);
        swStatsPrune.setContentDescription("Aktifkan hapus statistik lama otomatis");
        statsPruneStatusView = statsPruneSub[0];
        swStatsPrune.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override public void onCheckedChanged(CompoundButton b, boolean isChecked) {
                if (updatingStatsPruneUi) return;
                prefs.edit().putBoolean(Automation.StatsPrune.PREF_ENABLED, isChecked).apply();
                log("[OK] Hapus Statistik Lama Otomatis: " + (isChecked ? "Aktif" : "Nonaktif"));
                refreshStatsPruneUi();
            }
        });

        // OTOMATISASI v2.4.0 — Penghemat Data Saat Main (No. 38)
        LinearLayout dataCard = card(parent, Automation.DataSaver.TITLE);
        addText(dataCard, "Saat aktif, Game Mode mematikan auto-sync dan membatasi data latar Play Store (via Shizuku bila ada). Pulih otomatis saat Stop Booster. Nonaktif = Game Mode tidak memblokir data.", C_MUTED, ThemeSpec.TEXT_SMALL_SP, false);
        TextView[] dataSub = new TextView[1];
        swGmDataSaver = addHomeToggleRow(dataCard, "Penghemat Data Saat Main", "", dataSub);
        swGmDataSaver.setContentDescription("Aktifkan penghemat data saat main");
        gmDataSaverStatus = dataSub[0];
        swGmDataSaver.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override public void onCheckedChanged(CompoundButton b, boolean isChecked) {
                if (updatingDataSaverUi) return;
                prefs.edit().putBoolean(Automation.DataSaver.PREF_ENABLED, isChecked).apply();
                log(isChecked ? "Penghemat Data diaktifkan (Game Mode akan memblokir sync & data latar)."
                    : "Penghemat Data dimatikan (Game Mode tidak memblokir sync & data latar).");
                // v2.15.0 (No. 106): ubahan manual saat blokir sistem aktif dihormati
                // (pengikut berhenti sampai ada perubahan sistem berikutnya).
                final boolean nowOn = isChecked;
                new Thread(new Runnable() {
                    @Override public void run() {
                        final String res = Automation.SystemDataSaver.onManualToggleSync(MainActivity.this, nowOn);
                        if (res == null) return;
                        uiHandler.post(new Runnable() {
                            @Override public void run() {
                                if (activityDestroyed) return;
                                log(res);
                                refreshSysDataSaverUi();
                            }
                        });
                    }
                }).start();
                refreshDataSaverUi();
            }
        });

        // v2.15.0: Ikuti Penghemat Data Sistem (No. 106)
        LinearLayout sysDataCard = card(parent, Automation.SystemDataSaver.TITLE);
        addText(sysDataCard, Automation.SystemDataSaver.HONEST_NOTE, C_MUTED, ThemeSpec.TEXT_SMALL_SP, false);
        TextView[] sysDataSub = new TextView[1];
        swSysDataSaver = addHomeToggleRow(sysDataCard, Automation.SystemDataSaver.TITLE, "", sysDataSub);
        swSysDataSaver.setContentDescription("Aktifkan ikuti Penghemat Data sistem");
        sysDataSaverStatusView = sysDataSub[0];
        swSysDataSaver.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override public void onCheckedChanged(CompoundButton b, boolean isChecked) {
                if (updatingSysDataSaverUi) return;
                prefs.edit().putBoolean(Automation.SystemDataSaver.PREF_ENABLED, isChecked).apply();
                log("[OK] Ikuti Penghemat Data Sistem: " + (isChecked ? "Aktif" : "Nonaktif"));
                evaluateSystemDataSaverLive();
                refreshSysDataSaverUi();
            }
        });

        // v2.15.0: Cek Update Otomatis Mingguan (No. 114)
        LinearLayout autoUpdCard = card(parent, Automation.AutoUpdateCheck.TITLE);
        addText(autoUpdCard, Automation.AutoUpdateCheck.HONEST_NOTE, C_MUTED, ThemeSpec.TEXT_SMALL_SP, false);
        TextView[] autoUpdSub = new TextView[1];
        swAutoUpdateCheck = addHomeToggleRow(autoUpdCard, Automation.AutoUpdateCheck.TITLE, "", autoUpdSub);
        swAutoUpdateCheck.setContentDescription("Aktifkan cek update otomatis mingguan");
        autoUpdateCheckStatusView = autoUpdSub[0];
        swAutoUpdateCheck.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override public void onCheckedChanged(CompoundButton b, boolean isChecked) {
                if (updatingAutoUpdateCheckUi) return;
                prefs.edit().putBoolean(Automation.AutoUpdateCheck.PREF_ENABLED, isChecked).apply();
                log("[OK] Cek Update Otomatis Mingguan: " + (isChecked ? "Aktif" : "Nonaktif"));
                if (isChecked) evaluateAutoUpdateCheckLive();
                refreshAutoUpdateCheckUi();
            }
        });

        // OTOMATISASI v2.4.0 — Peringatan FPS Turun (No. 33)
        LinearLayout fpsDropCard = card(parent, Automation.FpsDropMonitor.TITLE);
        addText(fpsDropCard, "Bila FPS rata-rata 5 detik terakhir jatuh di bawah ambang saat overlay aktif, muncul peringatan singkat (paling sering tiap 30 detik).", C_MUTED, ThemeSpec.TEXT_SMALL_SP, false);
        TextView[] fpsSub = new TextView[1];
        swFpsDropAlert = addHomeToggleRow(fpsDropCard, "Peringatan FPS Turun", "", fpsSub);
        swFpsDropAlert.setContentDescription("Aktifkan peringatan FPS turun");
        fpsDropStatusView = fpsSub[0];
        swFpsDropAlert.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override public void onCheckedChanged(CompoundButton b, boolean isChecked) {
                if (updatingFpsDropUi) return;
                prefs.edit().putBoolean(Automation.FpsDropMonitor.PREF_ENABLED, isChecked).apply();
                log(isChecked ? "Peringatan FPS Turun diaktifkan." : "Peringatan FPS Turun dimatikan.");
                refreshFpsDropUi();
            }
        });
        LinearLayout fpsThrRow = new LinearLayout(this);
        fpsThrRow.setOrientation(LinearLayout.HORIZONTAL);
        fpsDropCard.addView(fpsThrRow);
        for (int i = 0; i < Automation.FpsDropMonitor.THRESHOLD_OPTIONS.length; i++) {
            final int thr = Automation.FpsDropMonitor.THRESHOLD_OPTIONS[i];
            fpsDropThrBtns[i] = makeRowBtn(fpsThrRow, thr + " FPS", 1f);
            fpsDropThrBtns[i].setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    prefs.edit().putInt(Automation.FpsDropMonitor.PREF_THRESHOLD, thr).apply();
                    log("Ambang peringatan FPS diubah ke " + thr + " FPS.");
                    refreshFpsDropUi();
                }
            });
        }

        // OTOMATISASI v2.4.0 — App Selalu Ditutup & Dilindungi (No. 16 & 31)
        LinearLayout policyCard = card(parent, Automation.AppPolicy.TITLE);
        addText(policyCard, "Pilih app yang selalu dihentikan tiap Boost (Tutup) dan app yang tidak pernah dihentikan (Lindungi). Bila satu app ada di kedua daftar, Lindungi menang.", C_MUTED, ThemeSpec.TEXT_SMALL_SP, false);
        appPolicySummaryView = addText(policyCard, "", C_TEXT, ThemeSpec.TEXT_BODY_SP, false);
        appPolicyConflictBanner = addText(policyCard, "", C_GOLD_GLOW, ThemeSpec.TEXT_SMALL_SP, false);
        appPolicyConflictBanner.setVisibility(View.GONE);
        appPolicyFilterInput = new EditText(this);
        appPolicyFilterInput.setHint("Cari app (nama / paket)...");
        appPolicyFilterInput.setTextSize(ThemeSpec.TEXT_BODY_SP);
        appPolicyFilterInput.setTextColor(C_TEXT);
        appPolicyFilterInput.setHintTextColor(C_MUTED);
        appPolicyFilterInput.setSingleLine(true);
        appPolicyFilterInput.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}
            @Override public void afterTextChanged(Editable s) { rebuildAppPolicyList(); }
        });
        policyCard.addView(appPolicyFilterInput);
        appPolicyLoadBtn = addBtn(policyCard, "Muat Daftar App", BTN_GOLD_OUTLINE);
        appPolicyLoadBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                appPolicyLoaded = false;
                loadInstalledAppsForPolicy();
            }
        });
        appPolicyListBox = new LinearLayout(this);
        appPolicyListBox.setOrientation(LinearLayout.VERTICAL);
        policyCard.addView(appPolicyListBox);

        // v2.9.0: Aplikasi paling boros berdasarkan UsageStats foreground 7 hari (No. 89)
        LinearLayout heavyCard = card(parent, NetworkTools.HeavyUsage.TITLE);
        addText(heavyCard, NetworkTools.HeavyUsage.HONEST_NOTE, C_MUTED, ThemeSpec.TEXT_SMALL_SP, false);
        heavyUsageStatusView = addText(heavyCard, "Memeriksa izin Akses Penggunaan...", C_TEXT, ThemeSpec.TEXT_SMALL_SP, false);
        heavyUsagePermBtn = addBtn(heavyCard, "Buka Pengaturan Akses Penggunaan", BTN_GOLD_OUTLINE);
        heavyUsagePermBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { openUsageAccessSettings(); }
        });
        heavyUsageRefreshBtn = addBtn(heavyCard, "Muat Ulang Daftar", BTN_CHARCOAL);
        heavyUsageRefreshBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { refreshHeavyUsageList(); }
        });
        heavyUsageListBox = new LinearLayout(this);
        heavyUsageListBox.setOrientation(LinearLayout.VERTICAL);
        heavyCard.addView(heavyUsageListBox);

        // v2.10.0: Quick Settings Tile (No. 7)
        LinearLayout qsCard = card(parent, BoostTileService.Spec.CARD_TITLE);
        addText(qsCard, BoostTileService.Spec.HONEST_NOTE, C_MUTED, ThemeSpec.TEXT_SMALL_SP, false);
        qsTileStatusView = addText(qsCard, "", C_TEXT, ThemeSpec.TEXT_SMALL_SP, false);
        qsTileAddBtn = addBtn(qsCard, BoostTileService.Spec.BTN_ADD_TILE, BTN_GOLD_OUTLINE);
        qsTileAddBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { requestAddBoostTile(); }
        });

        // v2.10.0: Riwayat Notifikasi Diblokir saat Game Mode aktif (No. 37)
        LinearLayout notifHistCard = card(parent, GameNotificationListener.Spec.TITLE);
        addText(notifHistCard, GameNotificationListener.Spec.HONEST_NOTE, C_MUTED, ThemeSpec.TEXT_SMALL_SP, false);
        notifHistStatusView = addText(notifHistCard, "", C_TEXT, ThemeSpec.TEXT_SMALL_SP, false);
        LinearLayout notifHistBtnRow = new LinearLayout(this);
        notifHistBtnRow.setOrientation(LinearLayout.HORIZONTAL);
        notifHistCard.addView(notifHistBtnRow);
        notifHistPermBtn = makeRowBtn(notifHistBtnRow, GameNotificationListener.Spec.BTN_OPEN_SETTINGS, 1.3f);
        styleBtn(notifHistPermBtn, BTN_GOLD_OUTLINE);
        notifHistPermBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { openNotificationListenerSettings(); }
        });
        notifHistClearBtn = makeRowBtn(notifHistBtnRow, GameNotificationListener.Spec.BTN_CLEAR, 0.9f);
        styleBtn(notifHistClearBtn, BTN_CHARCOAL);
        notifHistClearBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { clearBlockedNotifHistory(); }
        });
        notifHistListBox = new LinearLayout(this);
        notifHistListBox.setOrientation(LinearLayout.VERTICAL);
        notifHistCard.addView(notifHistListBox);

        // v2.15.0: Filter Notifikasi (No. 101)
        LinearLayout notifFilterCard = card(parent, GameNotificationListener.NotifFilter.TITLE);
        addText(notifFilterCard, GameNotificationListener.NotifFilter.HONEST_NOTE, C_MUTED, ThemeSpec.TEXT_SMALL_SP, false);
        TextView[] notifFilterSub = new TextView[1];
        swNotifFilter = addHomeToggleRow(notifFilterCard, GameNotificationListener.NotifFilter.TITLE, "", notifFilterSub);
        swNotifFilter.setContentDescription("Aktifkan filter notifikasi");
        notifFilterStatusView = notifFilterSub[0];
        swNotifFilter.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override public void onCheckedChanged(CompoundButton b, boolean isChecked) {
                if (updatingNotifFilterUi) return;
                prefs.edit().putBoolean(GameNotificationListener.NotifFilter.PREF_ENABLED, isChecked).apply();
                log("[OK] Filter Notifikasi: " + (isChecked ? "Aktif" : "Nonaktif"));
                refreshNotifFilterUi();
            }
        });
        notifFilterInput = new EditText(this);
        notifFilterInput.setHint("Cari app (nama / paket)...");
        notifFilterInput.setTextSize(ThemeSpec.TEXT_BODY_SP);
        notifFilterInput.setTextColor(C_TEXT);
        notifFilterInput.setHintTextColor(C_MUTED);
        notifFilterInput.setSingleLine(true);
        notifFilterInput.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}
            @Override public void afterTextChanged(Editable s) { rebuildNotifFilterList(); }
        });
        notifFilterCard.addView(notifFilterInput);
        notifFilterLoadBtn = addBtn(notifFilterCard, "Muat Daftar App", BTN_GOLD_OUTLINE);
        notifFilterLoadBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                if (appPolicyLoaded) {
                    rebuildNotifFilterList();
                    return;
                }
                loadInstalledAppsForPolicy();
            }
        });
        notifFilterListBox = new LinearLayout(this);
        notifFilterListBox.setOrientation(LinearLayout.VERTICAL);
        notifFilterCard.addView(notifFilterListBox);

        // v2.15.0: Hapus Riwayat Notifikasi Lama Otomatis (No. 125)
        LinearLayout notifPruneCard = card(parent, Automation.NotifHistoryPrune.TITLE);
        addText(notifPruneCard, Automation.NotifHistoryPrune.HONEST_NOTE, C_MUTED, ThemeSpec.TEXT_SMALL_SP, false);
        TextView[] notifPruneSub = new TextView[1];
        swNotifPrune = addHomeToggleRow(notifPruneCard, Automation.NotifHistoryPrune.TITLE, "", notifPruneSub);
        swNotifPrune.setContentDescription("Aktifkan hapus riwayat notifikasi lama otomatis");
        notifPruneStatusView = notifPruneSub[0];
        swNotifPrune.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override public void onCheckedChanged(CompoundButton b, boolean isChecked) {
                if (updatingNotifPruneUi) return;
                prefs.edit().putBoolean(Automation.NotifHistoryPrune.PREF_ENABLED, isChecked).apply();
                log("[OK] Hapus Riwayat Notifikasi Lama Otomatis: " + (isChecked ? "Aktif" : "Nonaktif"));
                refreshNotifPruneUi();
            }
        });

        // PUSAT KEAMANAN
        LinearLayout secCard = cardQuiet(parent, SecurityCenter.Spec.TITLE);
        addText(secCard, "Izin yang dipakai aplikasi dan fungsinya", C_SECONDARY, ThemeSpec.TEXT_BODY_SP, false);
        securityPermListView = addText(secCard, "Memuat daftar izin", C_TEXT, ThemeSpec.TEXT_SMALL_SP, false);

        StringBuilder stmtSb = new StringBuilder();
        for (int i = 0; i < SecurityCenter.Spec.HONEST_STATEMENTS.length; i++) {
            if (i > 0) stmtSb.append('\n');
            stmtSb.append("- ").append(SecurityCenter.Spec.HONEST_STATEMENTS[i]);
        }
        addText(secCard, "Pernyataan privasi dan keamanan", C_SECONDARY, ThemeSpec.TEXT_BODY_SP, false);
        addText(secCard, stmtSb.toString(), C_MUTED, ThemeSpec.TEXT_SMALL_SP, false);

        securityCheckBtn = addBtn(secCard, SecurityCenter.Spec.BTN_RUN_CHECK, BTN_GOLD_OUTLINE);
        securityCheckBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { runSecuritySelfCheck(); }
        });
        securityCheckResultView = addText(secCard, "Ketuk Periksa Keamanan untuk menjalankan pemeriksaan", C_MUTED, ThemeSpec.TEXT_SMALL_SP, true);

        // 11. LOG
        LinearLayout logCard = cardQuiet(parent, "11. Log Aktivitas");
        addBtn(logCard, "Bersihkan Log", BTN_CHARCOAL).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                if (logView != null) logView.setText("Log dibersihkan");
            }
        });
        logView = addText(logCard, "LingXuan (凌玄) v2.21.0 siap. Semua aksi tercatat di sini.", C_TEXT, ThemeSpec.TEXT_SMALL_SP, true);
        logView.setTextIsSelectable(true);
    }

    private void buildAboutPanel(LinearLayout parent) {
        LinearLayout brandCard = cardHero(parent, LingXuanBackgroundView.Spec.BRAND_TITLE);
        addText(brandCard, LingXuanBackgroundView.Spec.BRAND_TAGLINE, C_SECONDARY, ThemeSpec.TEXT_BODY_SP, false);
        addText(brandCard,
            "Versi: 2.21.0 (versionCode 36)\n" +
            "Mode: Non-Root + Shizuku | Tema LingXuan", C_TEXT, ThemeSpec.TEXT_BODY_SP, true);

        LinearLayout deviceCard = card(parent, "Perangkat Kamu");
        addDeviceInfoRow(deviceCard, "Model", SysStats.formatModel(Build.MANUFACTURER, Build.MODEL));
        addDeviceInfoRow(deviceCard, "Android", SysStats.formatAndroid(Build.VERSION.RELEASE, Build.VERSION.SDK_INT));
        addDeviceInfoRow(deviceCard, "Chipset", SysStats.formatTextOrDash(Build.HARDWARE));
        aboutRamVal = addDeviceInfoRow(deviceCard, "RAM", "-");
        aboutDisplayVal = addDeviceInfoRow(deviceCard, "Layar", "-");
        aboutBatteryVal = addDeviceInfoRow(deviceCard, "Baterai", "-");
        aboutStorageVal = addDeviceInfoRow(deviceCard, "Penyimpanan", "-");

        // v2.13.0: Ukuran APK & pemakaian RAM LingXuan sendiri (No. 139)
        LinearLayout selfCard = card(parent, SysStats.AppSelfInfo.CARD_TITLE);
        addText(selfCard, SysStats.AppSelfInfo.PSS_HONEST_NOTE, C_MUTED, ThemeSpec.TEXT_SMALL_SP, false);
        aboutApkSizeVal = addDeviceInfoRow(selfCard, "Ukuran APK", "-");
        aboutSelfRamVal = addDeviceInfoRow(selfCard, "RAM LingXuan", "-");
        aboutAppVerVal = addDeviceInfoRow(selfCard, "Versi", "-");

        // v2.9.0: Pengingat update LingXuan (cek hanya saat About dibuka atau tombol ditekan) (No. 78)
        LinearLayout updCard = card(parent, NetworkTools.UpdateCheck.TITLE);
        addText(updCard,
            "Pemeriksaan hanya berjalan saat panel About dibuka atau tombol ditekan, tanpa polling latar.",
            C_MUTED, ThemeSpec.TEXT_SMALL_SP, false);
        aboutUpdateStatusVal = addText(updCard,
            NetworkTools.UpdateCheck.formatDisplay(null), C_TEXT, ThemeSpec.TEXT_SMALL_SP, true);
        // v2.15.0 (No. 114): banner bila ada versi lebih baru yang diketahui.
        aboutUpdateBannerView = addText(updCard, "", C_GOLD_GLOW, ThemeSpec.TEXT_BODY_SP, false);
        aboutUpdateBannerView.setVisibility(View.GONE);
        aboutUpdateCheckBtn = addBtn(updCard, NetworkTools.UpdateCheck.BTN_CHECK, BTN_GOLD_OUTLINE);
        aboutUpdateCheckBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { checkLingXuanUpdate(true); }
        });
        refreshAboutDeviceInfo();

        LinearLayout guideCard = card(parent, FeatureGuide.TITLE);
        addText(guideCard,
            "Penjelasan singkat, cara pakai, syarat izin, dan batasan jujur seluruh fitur LingXuan.",
            C_MUTED, ThemeSpec.TEXT_SMALL_SP, false);
        addBtn(guideCard, FeatureGuide.BTN_OPEN, BTN_GOLD_OUTLINE).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { openGuidePanel(); }
        });

        LinearLayout honestCard = card(parent, "Catatan Penting");
        addText(honestCard, OverlayService.PanelSpec.HONEST_OVERLAY_NOTE, C_GOLD_GLOW, ThemeSpec.TEXT_BODY_SP, false);
        addText(honestCard,
            "- Data FPS, CPU, RAM, suhu, dan ping dibaca nyata dari HP\n" +
            "- PUBG Mobile Flash dikunci 60 FPS resmi (otomatis clamp 60)\n" +
            "- Bypass Charging adalah kontrol pengisian best-effort lewat Shizuku, bukan bypass hardware\n" +
            "- Lihat Pusat Keamanan di Settings untuk daftar izin dan pemeriksaan keamanan\n" +
            "- Animasi berhenti otomatis saat Reduced Motion aktif",
            C_TEXT, ThemeSpec.TEXT_BODY_SP, false);
    }

    private TextView addDeviceInfoRow(LinearLayout parent, String label, String value) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(12), dp(8), dp(12), dp(8));
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(ThemeSpec.SUB_ROW);
        bg.setCornerRadius(dp(ThemeSpec.CORNER_BTN_DP));
        bg.setStroke(Math.max(1, dp(1)), ThemeSpec.HAIRLINE);
        row.setBackground(bg);
        LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        rlp.setMargins(0, 0, 0, dp(4));
        row.setLayoutParams(rlp);

        TextView l = new TextView(this);
        l.setText(Strings.t(label));
        l.setTextSize(ThemeSpec.TEXT_SMALL_SP);
        l.setTextColor(C_MUTED);
        l.setPadding(0, 0, dp(12), 0);
        row.addView(l);

        TextView v = new TextView(this);
        v.setText(value);
        v.setTextSize(ThemeSpec.TEXT_BODY_SP);
        v.setTypeface(Typeface.MONOSPACE);
        applyTabularNums(v);
        v.setTextColor(C_TEXT);
        v.setGravity(Gravity.END);
        v.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        row.addView(v);

        parent.addView(row);
        return v;
    }

    @SuppressWarnings("deprecation")
    private void refreshAboutDeviceInfo() {
        if (aboutRamVal != null) {
            try {
                SysStats.RamInfo ram = SysStats.readRam(this);
                aboutRamVal.setText(SysStats.formatTotalFreeMb(ram.totalMb, ram.availMb));
            } catch (Exception e) {
                aboutRamVal.setText("-");
            }
        }
        if (aboutDisplayVal != null) {
            try {
                DisplayMetrics dm = new DisplayMetrics();
                WindowManager wm = (WindowManager) getSystemService(Context.WINDOW_SERVICE);
                Display d = wm != null ? wm.getDefaultDisplay() : null;
                if (d != null) {
                    d.getRealMetrics(dm);
                } else {
                    dm = getResources().getDisplayMetrics();
                }
                float hz = SysStats.readRefreshRate(this);
                aboutDisplayVal.setText(SysStats.formatDisplay(dm.widthPixels, dm.heightPixels, hz));
            } catch (Exception e) {
                aboutDisplayVal.setText("-");
            }
        }
        if (aboutBatteryVal != null) {
            try {
                SysStats.BatteryInfo bat = SysStats.readBattery(this);
                aboutBatteryVal.setText(SysStats.formatBattery(bat.levelPct, bat.tempC));
            } catch (Exception e) {
                aboutBatteryVal.setText("-");
            }
        }
        if (aboutStorageVal != null) {
            try {
                SysStats.StorageInfo st = SysStats.readInternalStorage();
                aboutStorageVal.setText(SysStats.formatTotalFreeMb(st.totalMb, st.availMb));
            } catch (Exception e) {
                aboutStorageVal.setText("-");
            }
        }
        // v2.13.0 (No. 139): nilai nyata, dibaca ulang setiap About dibuka.
        if (aboutApkSizeVal != null) {
            aboutApkSizeVal.setText(SysStats.AppSelfInfo.formatApkSizeBytes(
                SysStats.AppSelfInfo.readApkSizeBytes(this)));
        }
        if (aboutSelfRamVal != null) {
            aboutSelfRamVal.setText(SysStats.AppSelfInfo.formatPssKb(
                SysStats.AppSelfInfo.readSelfPssKb(this)));
        }
        if (aboutAppVerVal != null) {
            aboutAppVerVal.setText(SysStats.AppSelfInfo.formatVersion(
                NetworkTools.UpdateCheck.INSTALLED_VERSION,
                NetworkTools.UpdateCheck.INSTALLED_VERSION_CODE));
        }
        if (activePanel == PANEL_ABOUT) {
            checkLingXuanUpdate(false);
        }
    }

    // ==================== BYPASS CHARGING (JUJUR) & PUSAT KEAMANAN ====================

    private void refreshBypassChargingUi() {
        updatingBypassUi = true;
        try {
            boolean enabled = prefs.getBoolean(BypassCharging.Spec.PREF_ENABLED, false);
            int limit = BypassCharging.Spec.clampLimitPct(
                prefs.getInt(BypassCharging.Spec.PREF_LIMIT_PCT, BypassCharging.Spec.DEFAULT_LIMIT_PCT));
            if (swBypassCharging != null) swBypassCharging.setChecked(enabled);
            for (int i = 0; i < BypassCharging.Spec.LIMIT_OPTIONS.length; i++) {
                if (bypassLimitBtns[i] == null) continue;
                boolean sel = BypassCharging.Spec.LIMIT_OPTIONS[i] == limit;
                styleBtn(bypassLimitBtns[i], sel ? BTN_GOLD : BTN_CHARCOAL);
            }
            if (!sysfsProbed) {
                sysfsProbed = true;
                cachedSysfsPath = BypassCharging.probeSysfsReadOnly();
            }
            if (bypassSysfsView != null) {
                bypassSysfsView.setText(BypassCharging.Spec.formatSysfsReport(cachedSysfsPath));
            }
            boolean autoEnabled = prefs.getBoolean(BypassCharging.Spec.PREF_AUTO_ENABLED, false);
            if (swBypassAuto != null) swBypassAuto.setChecked(autoEnabled);
            int support = BypassCharging.supportState(this);
            if (bypassSupportView != null) {
                bypassSupportView.setText(BypassCharging.Spec.formatSupportLine(
                    support, prefs.getString(BypassCharging.Spec.PREF_ACTIVE_PATH, "")));
                bypassSupportView.setTextColor(
                    support == BypassCharging.Spec.SUPPORT_YES ? C_GOLD_GLOW : C_TEXT);
            }
            if (bypassStateView != null) {
                int st = BypassCharging.currentState(this);
                bypassStateView.setText(BypassCharging.Spec.formatStateLine(
                    st, autoEnabled, support, limit));
                bypassStateView.setTextColor(
                    st == BypassCharging.Spec.STATE_PENDING_RESTORE ? C_RED : C_MUTED);
            }
            updateBypassChargingLive(SysStats.readBattery(this));
        } finally {
            updatingBypassUi = false;
        }
    }

    private void updateBypassChargingLive(SysStats.BatteryInfo bat) {
        if (bat == null) return;
        boolean enabled = prefs.getBoolean(BypassCharging.Spec.PREF_ENABLED, false);
        int limit = BypassCharging.Spec.clampLimitPct(
            prefs.getInt(BypassCharging.Spec.PREF_LIMIT_PCT, BypassCharging.Spec.DEFAULT_LIMIT_PCT));
        boolean gmActive = prefs.getBoolean("gm_active", false);

        if (bypassLiveStatus != null) {
            bypassLiveStatus.setText(
                BypassCharging.Spec.formatLiveLine(gmActive, bat.charging, bat.levelPct, bat.tempC, limit));
            bypassLiveStatus.setTextColor((gmActive && bat.charging) ? C_GOLD_GLOW : C_TEXT);
        }
        if (!bat.charging || (bat.levelPct >= 0 && bat.levelPct < limit - 2)) {
            chargeAlertSentInCycle = false;
        }
        boolean hit = BypassCharging.Spec.shouldAlert(enabled, gmActive, bat.charging, bat.levelPct, limit);
        if (bypassAlertBanner != null) {
            if (hit) {
                bypassAlertBanner.setText(BypassCharging.Spec.formatLimitAlert(limit));
                bypassAlertBanner.setVisibility(View.VISIBLE);
            } else {
                bypassAlertBanner.setVisibility(View.GONE);
            }
        }
        if (hit && !chargeAlertSentInCycle) {
            chargeAlertSentInCycle = true;
            String msg = BypassCharging.Spec.formatLimitAlert(limit);
            BypassCharging.postLimitNotification(this, limit, bat.tempC);
            log("[INFO] Bypass Charging: " + msg);
            toast(msg);
        }

        // v2.13.0 (No. 99): pengingat cabut charger saat baterai 100% (sekali per sesi pengisian).
        boolean fcEnabled = prefs.getBoolean(Automation.FullChargeReminder.PREF_ENABLED, true);
        if (Automation.FullChargeReminder.checkAndMarkOnce(fcEnabled, gmActive, bat.charging, bat.levelPct)) {
            Automation.postFullChargeNotification(this);
            log("[INFO] " + Automation.FullChargeReminder.MESSAGE);
            toast(Automation.FullChargeReminder.MESSAGE);
        }
        if (fullChargeStatusView != null) {
            fullChargeStatusView.setText(Automation.FullChargeReminder.formatStatus(
                fcEnabled, gmActive, bat.charging, bat.levelPct));
        }
        // v2.19.0: kontrol pengisian best-effort (evaluasi latar, pemulihan tertunda dicoba lagi)
        evaluateBypassControlAsync(bat);
        if (bypassStateView != null) {
            bypassStateView.setText(BypassCharging.Spec.formatStateLine(
                BypassCharging.currentState(this),
                prefs.getBoolean(BypassCharging.Spec.PREF_AUTO_ENABLED, false),
                BypassCharging.supportState(this), limit));
        }
    }

    /** Uji Dukungan HP Ini di latar: tulis-uji jalur kontrol lalu pulihkan segera. */
    private void runBypassSupportTest() {
        if (bypassBusy) return;
        bypassBusy = true;
        if (bypassTestBtn != null) bypassTestBtn.setEnabled(false);
        log("[INFO] Uji Dukungan Bypass Charging dimulai (charger harus tercolok, Shizuku aktif)...");
        new Thread(new Runnable() {
            @Override public void run() {
                final java.util.List<String> lines = BypassCharging.testSupportSync(MainActivity.this);
                uiHandler.post(new Runnable() {
                    @Override public void run() {
                        bypassBusy = false;
                        if (bypassTestBtn != null) bypassTestBtn.setEnabled(true);
                        for (String l : lines) log(l);
                        if (!lines.isEmpty()) toast(lines.get(lines.size() - 1));
                        refreshBypassChargingUi();
                    }
                });
            }
        }).start();
    }

    /** Evaluasi kontrol pengisian otomatis di latar (tidak memblokir UI/game). */
    private void evaluateBypassControlAsync(final SysStats.BatteryInfo bat) {
        if (bypassBusy || bat == null) return;
        boolean auto = prefs.getBoolean(BypassCharging.Spec.PREF_AUTO_ENABLED, false);
        int st = BypassCharging.currentState(this);
        if (!auto && st == BypassCharging.Spec.STATE_IDLE) return;
        bypassBusy = true;
        final boolean gmActive = prefs.getBoolean("gm_active", false);
        new Thread(new Runnable() {
            @Override public void run() {
                final java.util.List<String> lines =
                    BypassCharging.evaluateSync(MainActivity.this, bat, gmActive);
                uiHandler.post(new Runnable() {
                    @Override public void run() {
                        bypassBusy = false;
                        for (String l : lines) log(l);
                        if (!lines.isEmpty()) refreshBypassChargingUi();
                    }
                });
            }
        }).start();
    }

    private void runBypassRestoreAsync(final String reason) {
        if (BypassCharging.currentState(this) == BypassCharging.Spec.STATE_IDLE) return;
        new Thread(new Runnable() {
            @Override public void run() {
                final java.util.List<String> lines =
                    BypassCharging.restoreSync(MainActivity.this, reason);
                uiHandler.post(new Runnable() {
                    @Override public void run() {
                        for (String l : lines) log(l);
                        refreshBypassChargingUi();
                    }
                });
            }
        }).start();
    }

    private void runSecuritySelfCheck() {
        // 1. Cek tidak ada angka palsu: fungsi skor nyata & metrik sistem tanpa fallback palsu
        boolean scoreEmptyIsNeg = SysStats.computePerformanceScore(0, 0, -1, -1f) == -1;
        boolean flashClamped = Games.clampFpsForGame(Games.LIST[1], 120) == 60;
        boolean noFakeOk = scoreEmptyIsNeg && flashClamped;

        // 2. Cek tidak ada tombol mati pada kontrol utama
        View[] controls = new View[] {
            homeBoostBtn, homeAssistantBtn, boostBtn, overlayBtn, assistantBtn,
            crosshairBtn, ipadApplyBtn, ipadRestoreBtn, viewModeToggleBtn, soundRadarBtn, voiceRecBtn, voicePlayBtn, securityCheckBtn
        };
        int total = 0, wired = 0;
        for (View v : controls) {
            if (v != null) {
                total++;
                if (v.hasOnClickListeners()) wired++;
            }
        }

        // 3. Cek izin manifest cocok dengan daftar resmi
        List<String> unexpected;
        try {
            PackageManager pm = getPackageManager();
            PackageInfo pi = pm != null ? pm.getPackageInfo(
                getPackageName(), PackageManager.GET_PERMISSIONS) : null;
            unexpected = SecurityCenter.Spec.findUnexpectedPermissions(pi != null ? pi.requestedPermissions : null);
        } catch (Exception e) {
            unexpected = Collections.singletonList("error: " + e.getMessage());
        }

        // 4. Bypass Charging jujur: best-effort, bukan bypass perangkat keras
        boolean bypassReadOnlyOk = BypassCharging.Spec.HONEST_NOTE.contains("bukan bypass hardware");

        String report = SecurityCenter.Spec.buildReport(noFakeOk, wired, total, unexpected, bypassReadOnlyOk);
        if (securityCheckResultView != null) {
            securityCheckResultView.setText(report);
            securityCheckResultView.setTextColor(
                (noFakeOk && wired == total && unexpected.isEmpty() && bypassReadOnlyOk) ? C_GREEN : C_RED);
        }
        log("[Pusat Keamanan]\n" + report);
    }

    // ==================== 2. BOOST & CACHE ====================

    private Set<String> getSelectedHeavyApps() {
        return new HashSet<String>(prefs.getStringSet("force_stop_pkgs", new HashSet<String>()));
    }

    private void pickHeavyAppsDialog() {
        PackageManager pm = getPackageManager();
        List<ApplicationInfo> all = pm != null ? pm.getInstalledApplications(0) : null;
        final List<ApplicationInfo> candidates = new ArrayList<ApplicationInfo>();
        if (all != null) {
            for (ApplicationInfo ai : all) {
                if (ai == null || ai.packageName == null) continue;
                if ((ai.flags & ApplicationInfo.FLAG_SYSTEM) != 0) continue;
                if (ai.packageName.equals(getPackageName())) continue;
                if (ai.packageName.equals(ShizukuHelper.MANAGER_PKG)) continue;
                if (GameStats.CustomGames.isKnownOrCustomGame(prefs, ai.packageName)) continue;
                candidates.add(ai);
            }
        }
        Collections.sort(candidates, new Comparator<ApplicationInfo>() {
            @Override public int compare(ApplicationInfo a, ApplicationInfo b) {
                return a.packageName.compareTo(b.packageName);
            }
        });
        if (candidates.isEmpty()) {
            log("Tidak ada app user lain yang terdeteksi untuk force-stop.");
            return;
        }
        final Set<String> saved = getSelectedHeavyApps();
        final String[] labels = new String[candidates.size()];
        final boolean[] checked = new boolean[candidates.size()];
        for (int i = 0; i < candidates.size(); i++) {
            ApplicationInfo ai = candidates.get(i);
            CharSequence l = pm.getApplicationLabel(ai);
            labels[i] = l + " (" + ai.packageName + ")";
            checked[i] = saved.contains(ai.packageName);
        }
        showAnimatedDialog(new AlertDialog.Builder(this)
            .setTitle("App Berat untuk Force-Stop (Shizuku)")
            .setMultiChoiceItems(labels, checked, new DialogInterface.OnMultiChoiceClickListener() {
                @Override public void onClick(DialogInterface d, int which, boolean isChecked) {
                    checked[which] = isChecked;
                }
            })
            .setPositiveButton("Simpan", new DialogInterface.OnClickListener() {
                @Override public void onClick(DialogInterface d, int which) {
                    Set<String> next = new HashSet<String>();
                    for (int i = 0; i < candidates.size(); i++) {
                        if (checked[i]) next.add(candidates.get(i).packageName);
                    }
                    prefs.edit().putStringSet("force_stop_pkgs", next).apply();
                    log("Daftar force-stop Shizuku disimpan: " + next.size() + " app." +
                        (ShizukuHelper.isGranted() ? "" : " (Aktifkan Shizuku agar am force-stop berjalan.)"));
                }
            })
            .setNegativeButton("Batal", null)
            .create());
    }

    private void triggerBoostBurstFrom(View sourceBtn) {
        if (bgView == null || sourceBtn == null) return;
        int[] btnLoc = new int[2];
        int[] bgLoc = new int[2];
        sourceBtn.getLocationInWindow(btnLoc);
        bgView.getLocationInWindow(bgLoc);
        float cx = (btnLoc[0] - bgLoc[0]) + sourceBtn.getWidth() / 2f;
        float cy = (btnLoc[1] - bgLoc[1]) + sourceBtn.getHeight() / 2f;
        bgView.triggerGoldBurst(cx, cy);
    }

    private void runBoost(final String targetGamePkg, final Runnable afterBoost) {
        boostBusy = true;
        if (boostStatus != null) boostStatus.setText("Menjalankan BOOST");
        if (boostBtn != null) {
            boostBtn.setEnabled(false);
            boostBtn.setText("Memproses...");
        }
        if (homeBoostBtn != null) {
            homeBoostBtn.setEnabled(false);
            homeBoostBtn.setText("Memproses...");
        }
        styleBoostButton(true, false);
        startBoostBtnPulse();
        if (ringView != null) ringView.setBoosting(true);
        new Thread(new Runnable() {
            @Override public void run() {
                final String summary = OverlayService.runQuickBoostSync(MainActivity.this, targetGamePkg);
                uiHandler.post(new Runnable() {
                    @Override public void run() {
                        if (activityDestroyed) return;
                        boostBusy = false;
                        boostDoneOnce = true;
                        if (boostStatus != null) boostStatus.setText(summary);
                        drainOverlayLogs();
                        log(summary);
                        if (ringView != null) ringView.playBoostSuccess();
                        if (optimizedPill != null) {
                            optimizedPill.setVisibility(View.VISIBLE);
                        }
                        if (boostBtn != null) boostBtn.setText("Boost selesai");
                        if (homeBoostBtn != null) homeBoostBtn.setText("Selesai");
                        stopBoostBtnPulse();
                        styleBoostButton(false, true);
                        refreshHomeStateUi();
                        refreshSystemBoostUi();
                        uiHandler.postDelayed(new Runnable() {
                            @Override public void run() {
                                if (activityDestroyed) return;
                                if (!boostBusy) {
                                    if (boostBtn != null) {
                                        boostBtn.setEnabled(true);
                                        boostBtn.setText("Boost sekarang");
                                    }
                                    if (homeBoostBtn != null) {
                                        homeBoostBtn.setEnabled(true);
                                        homeBoostBtn.setText("Boost Now");
                                    }
                                    styleBoostButton(false, false);
                                }
                            }
                        }, 1600L);
                        if (afterBoost != null) afterBoost.run();
                    }
                });
            }
        }).start();
    }

    private void cleanCache() {
        if (!ShizukuHelper.isGranted()) {
            String msg = "[BATASAN NON-ROOT] Android tidak mengizinkan app biasa menghapus cache app lain. Aktifkan Shizuku agar 'pm trim-caches' bisa dijalankan.";
            log(msg);
            toast("Butuh Shizuku untuk pm trim-caches");
            return;
        }
        final long freeBefore = SysStats.readFreeStorageMb();
        log("Menjalankan pm trim-caches via Shizuku...");
        new Thread(new Runnable() {
            @Override public void run() {
                ShizukuHelper.Result r = ShizukuHelper.exec("pm trim-caches 999999999999", 10000);
                long freeAfter = SysStats.readFreeStorageMb();
                long delta = (freeBefore >= 0 && freeAfter >= 0) ? (freeAfter - freeBefore) : 0;
                if (r.ok) {
                    log("[OK] pm trim-caches selesai. Storage bebas: " + freeBefore + " MB -> " +
                        freeAfter + " MB (" + (delta >= 0 ? "+" : "") + delta + " MB). Output: " + r.summary());
                } else {
                    log("[GAGAL] pm trim-caches: " + r.summary());
                }
            }
        }).start();
    }

    // ==================== 2b. OPTIMASI RAM ====================

    private void refreshRamAppList() {
        if (ramOptStatus != null) ramOptStatus.setText("Memindai app latar (PSS nyata)...");
        final String selectedGamePkg = selectedFpsGame().pkg;
        new Thread(new Runnable() {
            @Override public void run() {
                final SysStats.RamScanResult res = SysStats.scanRunningRamApps(MainActivity.this, selectedGamePkg, 10);
                uiHandler.post(new Runnable() {
                    @Override public void run() {
                        scannedRamApps.clear();
                        scannedRamApps.addAll(res.apps);
                        // Hapus pilihan yang sudah tidak ada di daftar berjalan
                        Set<String> present = new HashSet<String>();
                        for (SysStats.RamApp a : scannedRamApps) present.add(a.pkg);
                        selectedRamPkgs.retainAll(present);
                        rebuildRamAppRows(res.source);
                    }
                });
            }
        }).start();
    }

    private void rebuildRamAppRows(String sourceNote) {
        if (ramAppsBox == null || ramOptStatus == null || prefs == null) return;
        ramAppsBox.removeAllViews();
        Set<String> rawRestr = prefs.getStringSet("ram_restricted_pkgs", null);
        Set<String> restricted = rawRestr != null ? rawRestr : new HashSet<String>();
        if (scannedRamApps.isEmpty()) {
            ramOptStatus.setText("App latar terdeteksi: 0.");
            addText(ramAppsBox,
                "Belum ada app latar terbaca. Aktifkan Shizuku untuk daftar lengkap.",
                C_MUTED, ThemeSpec.TEXT_SMALL_SP, false);
            return;
        }
        ramOptStatus.setText("Terdeteksi " + scannedRamApps.size() + " app latar (dipilih: " +
            selectedRamPkgs.size() + ", dicegah: " + restricted.size() + ")");

        for (int i = 0; i < scannedRamApps.size(); i++) {
            final SysStats.RamApp app = scannedRamApps.get(i);
            final boolean isSel = selectedRamPkgs.contains(app.pkg);
            final boolean isRestr = restricted.contains(app.pkg);

            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setMinimumHeight(dp(ThemeSpec.TOUCH_TARGET_MIN_DP));
            row.setPadding(dp(12), dp(8), dp(8), dp(8));
            GradientDrawable bg = new GradientDrawable();
            bg.setColor(isSel ? ThemeSpec.SURFACE_RAISED : ThemeSpec.SUB_ROW);
            bg.setCornerRadius(dp(ThemeSpec.CORNER_BTN_DP));
            bg.setStroke(Math.max(1, dp(1)), isSel ? C_GOLD : ThemeSpec.HAIRLINE);
            row.setBackground(bg);
            LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            rlp.setMargins(0, 0, 0, dp(ThemeSpec.SPACE_ITEM_DP));
            row.setLayoutParams(rlp);

            TextView info = new TextView(this);
            info.setText(String.format(Locale.US, "%s — %.1f MB%s",
                app.pkg, app.pssMb(), isRestr ? " [dibatasi]" : ""));
            info.setTextColor(isSel ? C_GOLD_GLOW : C_TEXT);
            info.setTextSize(ThemeSpec.TEXT_SMALL_SP);
            info.setTypeface(Typeface.MONOSPACE);
            LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            ilp.setMargins(0, 0, dp(ThemeSpec.SPACE_ITEM_DP), 0);
            info.setLayoutParams(ilp);
            row.addView(info);

            final Button pickBtn = new Button(this);
            pickBtn.setText(isSel ? "Dipilih" : "Pilih");
            pickBtn.setAllCaps(false);
            pickBtn.setTextSize(ThemeSpec.TEXT_SMALL_SP);
            pickBtn.setMinHeight(dp(ThemeSpec.TOUCH_TARGET_MIN_DP));
            pickBtn.setMinimumHeight(dp(ThemeSpec.TOUCH_TARGET_MIN_DP));
            pickBtn.setPadding(dp(12), dp(8), dp(12), dp(8));
            styleBtn(pickBtn, isSel ? BTN_GOLD : BTN_CHARCOAL);
            pickBtn.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    if (selectedRamPkgs.contains(app.pkg)) selectedRamPkgs.remove(app.pkg);
                    else selectedRamPkgs.add(app.pkg);
                    rebuildRamAppRows("daftar saat ini");
                }
            });
            row.addView(pickBtn);
            ramAppsBox.addView(row);
        }
    }

    private void stopSelectedRamApps() {
        if (selectedRamPkgs.isEmpty()) {
            toast("Pilih minimal 1 app dari daftar dulu");
            log("[GAGAL] Stop app: belum ada app yang dipilih.");
            return;
        }
        final List<String> targets = new ArrayList<String>(selectedRamPkgs);
        final SysStats.RamInfo before = SysStats.readRam(this);
        ramOptStatus.setText("Menghentikan " + targets.size() + " app...");
        new Thread(new Runnable() {
            @Override public void run() {
                ActivityManager am = (ActivityManager) getSystemService(ACTIVITY_SERVICE);
                boolean hasShizuku = ShizukuHelper.isGranted();
                final List<String> lines = new ArrayList<String>();
                int okCnt = 0, failCnt = 0;

                for (String pkg : targets) {
                    if (!SysStats.isSafePackageName(pkg)) {
                        failCnt++;
                        lines.add("[GAGAL] " + pkg + ": nama paket tidak valid");
                        continue;
                    }
                    if (hasShizuku) {
                        ShizukuHelper.Result r = ShizukuHelper.exec("am force-stop " + pkg, 4000);
                        if (r.ok) {
                            okCnt++;
                            lines.add("[OK] am force-stop " + pkg + " (" + r.summary() + ")");
                        } else {
                            failCnt++;
                            lines.add("[GAGAL] am force-stop " + pkg + ": " + r.summary());
                        }
                    } else {
                        try {
                            if (am != null) {
                                am.killBackgroundProcesses(pkg);
                                okCnt++;
                                lines.add("[OK] killBackgroundProcesses " + pkg + " (fallback tanpa Shizuku — sistem yang menentukan)");
                            } else {
                                failCnt++;
                                lines.add("[GAGAL] " + pkg + ": ActivityManager tidak tersedia");
                            }
                        } catch (Exception e) {
                            failCnt++;
                            lines.add("[GAGAL] killBackgroundProcesses " + pkg + ": " + e.getMessage());
                        }
                    }
                }

                try { Thread.sleep(300); } catch (InterruptedException ignored) {}
                final SysStats.RamInfo after = SysStats.readRam(MainActivity.this);
                final long deltaMb = after.availMb - before.availMb;
                final String summary = "Stop selesai (" + okCnt + " OK, " + failCnt + " gagal). " +
                    "availMem: " + before.availMb + " MB -> " + after.availMb + " MB (" +
                    (deltaMb >= 0 ? "+" : "") + deltaMb + " MB)";
                uiHandler.post(new Runnable() {
                    @Override public void run() {
                        for (String l : lines) log(l);
                        log(summary);
                        ramOptStatus.setText(summary);
                        refreshRamAppList();
                    }
                });
            }
        }).start();
    }

    private void restrictSelectedRamApps(final boolean ignore) {
        if (!ShizukuHelper.isGranted()) {
            String msg = "[GAGAL] " + (ignore ? "Cegah hidup lagi" : "Pulihkan") +
                " butuh Shizuku (cmd appops set <pkg> RUN_IN_BACKGROUND / RUN_ANY_IN_BACKGROUND).";
            log(msg);
            toast("Butuh Shizuku untuk cmd appops");
            return;
        }
        Set<String> targetSet = new HashSet<String>(selectedRamPkgs);
        if (!ignore && targetSet.isEmpty()) {
            targetSet.addAll(prefs.getStringSet("ram_restricted_pkgs", new HashSet<String>()));
        }
        if (targetSet.isEmpty()) {
            toast(ignore ? "Pilih minimal 1 app dulu" : "Tidak ada app dipilih / yang pernah dibatasi");
            log("[GAGAL] " + (ignore ? "Cegah hidup lagi" : "Pulihkan") + ": 0 app target.");
            return;
        }
        final List<String> targets = new ArrayList<String>(targetSet);
        final String mode = ignore ? "ignore" : "allow";
        new Thread(new Runnable() {
            @Override public void run() {
                final List<String> lines = new ArrayList<String>();
                Set<String> saved = new HashSet<String>(prefs.getStringSet("ram_restricted_pkgs", new HashSet<String>()));
                for (String pkg : targets) {
                    if (!SysStats.isSafePackageName(pkg)) {
                        lines.add("[GAGAL] " + pkg + ": nama paket tidak valid");
                        continue;
                    }
                    ShizukuHelper.Result r1 = ShizukuHelper.exec(
                        "cmd appops set " + pkg + " RUN_IN_BACKGROUND " + mode, 4000);
                    ShizukuHelper.Result r2 = ShizukuHelper.exec(
                        "cmd appops set " + pkg + " RUN_ANY_IN_BACKGROUND " + mode, 4000);
                    if (r1.ok && r2.ok) {
                        if (ignore) saved.add(pkg); else saved.remove(pkg);
                        lines.add("[OK] appops " + pkg + " -> " + mode + " (RUN_IN_BACKGROUND & RUN_ANY_IN_BACKGROUND)");
                    } else {
                        lines.add("[GAGAL] appops " + pkg + " -> " + mode + ": bg=" + r1.summary() + " | any=" + r2.summary());
                    }
                }
                prefs.edit().putStringSet("ram_restricted_pkgs", saved).apply();
                uiHandler.post(new Runnable() {
                    @Override public void run() {
                        for (String l : lines) log(l);
                        rebuildRamAppRows("daftar saat ini");
                    }
                });
            }
        }).start();
    }

    private void trimCaches2G() {
        if (!ShizukuHelper.isGranted()) {
            String msg = "[GAGAL] Trim Cache butuh Shizuku (pm trim-caches 2G).";
            log(msg);
            toast("Butuh Shizuku untuk pm trim-caches 2G");
            return;
        }
        final long freeBefore = SysStats.readFreeStorageMb();
        log("Menjalankan via Shizuku: pm trim-caches 2G ...");
        new Thread(new Runnable() {
            @Override public void run() {
                final ShizukuHelper.Result r = ShizukuHelper.exec("pm trim-caches 2G", 10000);
                final long freeAfter = SysStats.readFreeStorageMb();
                final long delta = (freeBefore >= 0 && freeAfter >= 0) ? (freeAfter - freeBefore) : 0;
                final String rawOut = (r.out != null && !r.out.trim().isEmpty()) ? r.out.trim() : "(stdout kosong)";
                final String rawErr = (r.err != null && !r.err.trim().isEmpty()) ? (" | stderr: " + r.err.trim()) : "";
                final String msg = (r.ok ? "[OK]" : "[GAGAL]") + " pm trim-caches 2G (exit " + r.code + ") | " +
                    "Output: " + rawOut + rawErr + " | Storage bebas: " + freeBefore + " MB -> " +
                    freeAfter + " MB (" + (delta >= 0 ? "+" : "") + delta + " MB)";
                uiHandler.post(new Runnable() {
                    @Override public void run() {
                        lastJunkStatus = r.ok
                            ? ("OK (" + (delta >= 0 ? "+" : "") + delta + " MB)")
                            : "Gagal (exit " + r.code + ")";
                        log(msg);
                        ramOptStatus.setText(msg);
                        refreshHomeStateUi();
                    }
                });
            }
        }).start();
    }

    // ==================== 3. PROFIL PERFORMA ====================

    private Games.Profile resolveProfile(String id) {
        return CustomProfiles.profileById(prefs, id);
    }

    private void refreshProfileUi() {
        String activeId = prefs.getString("active_profile", "seimbang");
        Games.Profile active = resolveProfile(activeId);
        for (int i = 0; i < Games.PROFILES.length; i++) {
            if (profileBtns[i] == null) continue;
            boolean sel = Games.PROFILES[i].id.equals(active.id);
            styleBtn(profileBtns[i], sel ? BTN_GOLD : BTN_CHARCOAL);
        }
        rebuildCustomProfilesUi(active.id);
        if (profileStatus != null) {
            profileStatus.setText("Aktif: " + active.label + " (" + active.desc +
                ", peak=" + active.peakHz + "Hz, min=" + active.minHz + "Hz, bright=" + active.brightness + "/255, anim=" + active.animScale + ")");
        }
        refreshHomeStateUi();
    }

    private void rebuildCustomProfilesUi(String activeId) {
        if (customProfilesBox == null) return;
        customProfilesBox.removeAllViews();
        addText(customProfilesBox, "Profil Kustom (maks 2):", C_MUTED, ThemeSpec.TEXT_SMALL_SP, false);
        for (int s = 1; s <= CustomProfiles.Spec.MAX_SLOTS; s++) {
            final int slot = s;
            final Games.Profile cp = CustomProfiles.loadSlot(prefs, slot);
            if (cp == null) {
                Button createBtn = addBtn(customProfilesBox, "Buat Profil Kustom " + slot, BTN_GOLD_OUTLINE);
                createBtn.setOnClickListener(new View.OnClickListener() {
                    @Override public void onClick(View v) {
                        if (isTournamentActive()) {
                            toast("Mode Turnamen aktif, profil terkunci sampai turnamen selesai");
                            log("[INFO] Buat profil kustom ditolak: Mode Turnamen aktif.");
                            return;
                        }
                        showCustomProfileDialog(slot, null);
                    }
                });
            } else {
                LinearLayout row = new LinearLayout(this);
                row.setOrientation(LinearLayout.HORIZONTAL);
                LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                rlp.setMargins(0, dp(4), 0, dp(4));
                row.setLayoutParams(rlp);
                customProfilesBox.addView(row);

                Button selBtn = makeRowBtn(row, cp.label + " (" + cp.peakHz + "Hz)", 2f);
                selBtn.setTextSize(ThemeSpec.TEXT_SMALL_SP);
                styleBtn(selBtn, cp.id.equals(activeId) ? BTN_GOLD : BTN_CHARCOAL);
                selBtn.setOnClickListener(new View.OnClickListener() {
                    @Override public void onClick(View v) {
                        if (isTournamentActive()) {
                            toast("Mode Turnamen aktif, profil terkunci sampai turnamen selesai");
                            log("[INFO] Ganti profil kustom ditolak: Mode Turnamen aktif.");
                            return;
                        }
                        animateToggleTransition(v);
                        int effBright = OverlayService.PanelSpec.resolveEffectiveBrightness(
                            OverlayService.isBrightFullLocked(MainActivity.this), cp.brightness);
                        prefs.edit()
                            .putString("active_profile", cp.id)
                            .putInt("gm_target_bright", effBright)
                            .apply();
                        refreshProfileUi();
                        refreshGameModeUi();
                        rebuildGameLauncher();
                        applyProfile(cp, Games.LIST[selectedFpsGameIdx].pkg, true, null);
                    }
                });

                Button editBtn = makeRowBtn(row, "Ubah", 0.9f);
                editBtn.setTextSize(ThemeSpec.TEXT_SMALL_SP);
                styleBtn(editBtn, BTN_GOLD_OUTLINE);
                editBtn.setOnClickListener(new View.OnClickListener() {
                    @Override public void onClick(View v) {
                        if (isTournamentActive()) {
                            toast("Mode Turnamen aktif, profil terkunci sampai turnamen selesai");
                            log("[INFO] Ubah profil kustom ditolak: Mode Turnamen aktif.");
                            return;
                        }
                        showCustomProfileDialog(slot, cp);
                    }
                });

                Button delBtn = makeRowBtn(row, "Hapus", 0.9f);
                delBtn.setTextSize(ThemeSpec.TEXT_SMALL_SP);
                styleBtn(delBtn, BTN_DANGER);
                delBtn.setOnClickListener(new View.OnClickListener() {
                    @Override public void onClick(View v) {
                        if (isTournamentActive()) {
                            toast("Mode Turnamen aktif, profil terkunci sampai turnamen selesai");
                            log("[INFO] Hapus profil kustom ditolak: Mode Turnamen aktif.");
                            return;
                        }
                        confirmDeleteCustomProfile(slot, cp);
                    }
                });
            }
        }
    }

    private void showCustomProfileDialog(final int slot, final Games.Profile existing) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(16), dp(12), dp(16), dp(8));

        final EditText nameIn = new EditText(this);
        nameIn.setHint("Nama profil (maks " + CustomProfiles.Spec.MAX_NAME_LEN + " karakter)");
        nameIn.setHintTextColor(C_MUTED);
        nameIn.setTextColor(C_TEXT);
        nameIn.setTextSize(ThemeSpec.TEXT_BODY_SP);
        nameIn.setSingleLine(true);
        nameIn.setFilters(new InputFilter[] { new InputFilter.LengthFilter(CustomProfiles.Spec.MAX_NAME_LEN) });
        if (existing != null) nameIn.setText(existing.label);
        nameIn.setPadding(dp(12), dp(12), dp(12), dp(12));
        GradientDrawable nBg = new GradientDrawable();
        nBg.setColor(ThemeSpec.SUB_ROW);
        nBg.setCornerRadius(dp(ThemeSpec.CORNER_BTN_DP));
        nBg.setStroke(Math.max(1, dp(1)), C_BORDER);
        nameIn.setBackground(nBg);
        box.addView(nameIn);

        final int[] chosenHz = new int[] { existing != null ? existing.peakHz : CustomProfiles.Spec.DEFAULT_HZ };
        final int[] chosenBright = new int[] { existing != null ? existing.brightness : CustomProfiles.Spec.DEFAULT_BRIGHTNESS };

        TextView hzLbl = new TextView(this);
        hzLbl.setText("Refresh rate:");
        hzLbl.setTextColor(C_MUTED);
        hzLbl.setTextSize(ThemeSpec.TEXT_SMALL_SP);
        hzLbl.setPadding(0, dp(12), 0, dp(4));
        box.addView(hzLbl);

        LinearLayout hzRow = new LinearLayout(this);
        hzRow.setOrientation(LinearLayout.HORIZONTAL);
        box.addView(hzRow);
        final Button[] hzBtns = new Button[CustomProfiles.Spec.HZ_OPTIONS.length];
        for (int i = 0; i < CustomProfiles.Spec.HZ_OPTIONS.length; i++) {
            final int hz = CustomProfiles.Spec.HZ_OPTIONS[i];
            Button hb = makeRowBtn(hzRow, hz + " Hz", 1f);
            styleBtn(hb, hz == chosenHz[0] ? BTN_GOLD : BTN_CHARCOAL);
            hb.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    chosenHz[0] = hz;
                    for (int k = 0; k < hzBtns.length; k++) {
                        styleBtn(hzBtns[k], CustomProfiles.Spec.HZ_OPTIONS[k] == chosenHz[0] ? BTN_GOLD : BTN_CHARCOAL);
                    }
                }
            });
            hzBtns[i] = hb;
        }

        final TextView brLbl = new TextView(this);
        brLbl.setText("Kecerahan: " + chosenBright[0] + "/255");
        brLbl.setTextColor(C_TEXT);
        brLbl.setTextSize(ThemeSpec.TEXT_BODY_SP);
        brLbl.setPadding(0, dp(12), 0, dp(4));
        box.addView(brLbl);

        SeekBar brSeek = new SeekBar(this);
        brSeek.setMax(CustomProfiles.Spec.MAX_BRIGHTNESS);
        brSeek.setProgress(chosenBright[0]);
        brSeek.setMinimumHeight(dp(ThemeSpec.TOUCH_TARGET_MIN_DP));
        brSeek.setPadding(dp(8), dp(8), dp(8), dp(8));
        tintSeekBar(brSeek);
        brSeek.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                chosenBright[0] = CustomProfiles.Spec.clampBrightness(progress);
                brLbl.setText("Kecerahan: " + chosenBright[0] + "/255");
            }
            @Override public void onStartTrackingTouch(SeekBar seekBar) {}
            @Override public void onStopTrackingTouch(SeekBar seekBar) {}
        });
        box.addView(brSeek);

        showAnimatedDialog(new AlertDialog.Builder(this)
            .setTitle(existing == null ? ("Buat Profil Kustom " + slot) : ("Ubah Profil Kustom " + slot))
            .setView(box)
            .setPositiveButton("Simpan", new DialogInterface.OnClickListener() {
                @Override public void onClick(DialogInterface dialog, int which) {
                    String raw = nameIn.getText().toString();
                    if (!CustomProfiles.saveSlot(prefs, slot, raw, chosenHz[0], chosenBright[0])) {
                        toast("Nama profil tidak boleh kosong");
                        log("[GAGAL] Simpan profil kustom " + slot + ": nama kosong.");
                        return;
                    }
                    Games.Profile saved = CustomProfiles.loadSlot(prefs, slot);
                    if (saved != null && saved.id.equals(prefs.getString("active_profile", "seimbang"))) {
                        prefs.edit().putInt("gm_target_bright", saved.brightness).apply();
                    }
                    log("[OK] Profil kustom " + slot + " disimpan: " + (saved != null ? saved.label : raw)
                        + " (" + chosenHz[0] + "Hz, kecerahan " + chosenBright[0] + "/255).");
                    refreshProfileUi();
                    syncMotionGate();
                    refreshPermissionAndMotionUi();
                    refreshGameModeUi();
                    rebuildGameLauncher();
                }
            })
            .setNegativeButton("Batal", null)
            .create());
    }

    private void confirmDeleteCustomProfile(final int slot, final Games.Profile cp) {
        showAnimatedDialog(new AlertDialog.Builder(this)
            .setTitle("Hapus Profil Kustom")
            .setMessage("Hapus profil \"" + cp.label + "\"? Bila sedang aktif, profil kembali ke Seimbang.")
            .setPositiveButton("Hapus", new DialogInterface.OnClickListener() {
                @Override public void onClick(DialogInterface dialog, int which) {
                    CustomProfiles.deleteSlot(prefs, slot);
                    if (cp.id.equals(prefs.getString("active_profile", "seimbang"))) {
                        prefs.edit()
                            .putString("active_profile", Games.PROFILES[1].id)
                            .putInt("gm_target_bright", Games.PROFILES[1].brightness)
                            .apply();
                    }
                    log("[OK] Profil kustom \"" + cp.label + "\" dihapus.");
                    refreshProfileUi();
                    syncMotionGate();
                    refreshPermissionAndMotionUi();
                    refreshGameModeUi();
                    rebuildGameLauncher();
                }
            })
            .setNegativeButton("Batal", null)
            .create());
    }

    private void openWriteSettings() {
        try {
            Intent i = new Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS,
                Uri.parse("package:" + getPackageName()));
            startActivity(i);
            log("Buka Pengaturan > izinkan LingXuan mengubah pengaturan sistem.");
        } catch (Exception e) {
            log("[GAGAL] Tidak bisa buka pengaturan WRITE_SETTINGS: " + e.getMessage());
        }
    }

    private void applyProfile(final Games.Profile p, final String gamePkg, final boolean openSettingsIfMissing, final Runnable onDone) {
        log("Menerapkan profil " + p.label + " (game: " + gamePkg + ")...");
        new Thread(new Runnable() {
            @Override public void run() {
                final List<String> lines = OverlayService.applyProfileSync(MainActivity.this, p, gamePkg);
                uiHandler.post(new Runnable() {
                    @Override public void run() {
                        if (p.blockUpdate) {
                            getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
                        }
                        for (String l : lines) log(l);
                        syncMotionGate();
                        refreshPermissionAndMotionUi();
                        refreshGameModeUi();
                        if (onDone != null) onDone.run();
                    }
                });
            }
        }).start();
    }

    // ==================== 4. GAME MODE ====================

    // ==================== OTOMATISASI v2.4.0 (No. 13, 20, 38, 33, 16, 31) ====================

    private void refreshAutoBatteryUi() {
        if (swAutoBatSaver == null) return;
        boolean enabled = prefs.getBoolean(Automation.BatteryAuto.PREF_ENABLED, false);
        boolean triggered = prefs.getBoolean(Automation.BatteryAuto.PREF_TRIGGERED, false);
        String prevId = prefs.getString(Automation.BatteryAuto.PREF_PREV_PROFILE, "seimbang");
        SysStats.BatteryInfo bat = SysStats.readBattery(this);
        if (!updatingAutoBatUi) {
            updatingAutoBatUi = true;
            swAutoBatSaver.setChecked(enabled);
            updatingAutoBatUi = false;
        }
        if (autoBatLiveStatus != null) {
            autoBatLiveStatus.setText(Automation.BatteryAuto.formatStatusLine(
                enabled, triggered, prevId, bat.levelPct, bat.charging));
        }
        if (autoBatBanner != null) {
            autoBatBanner.setVisibility(triggered ? View.VISIBLE : View.GONE);
            if (triggered) autoBatBanner.setText(Automation.BatteryAuto.BANNER_TEXT);
        }
    }

    private void refreshAutoBoostUi() {
        if (swAutoBoostExt == null) return;
        boolean enabled = prefs.getBoolean(Automation.AutoBoost.PREF_ENABLED, false);
        boolean permGranted = SysStats.hasUsageStatsPermission(this);
        boolean overlayAlive = OverlayService.hudRunning || OverlayService.assistantRunning;
        if (!updatingAutoBoostUi) {
            updatingAutoBoostUi = true;
            swAutoBoostExt.setChecked(enabled);
            updatingAutoBoostUi = false;
        }
        if (autoBoostStatusView != null) {
            autoBoostStatusView.setText(Automation.AutoBoost.formatStatus(enabled, permGranted, overlayAlive));
        }
        if (autoBoostPermBtn != null) {
            autoBoostPermBtn.setText(permGranted
                ? "Akses Penggunaan Aktif (Ubah)"
                : "Buka Pengaturan Akses Penggunaan");
        }
    }

    private void openUsageAccessSettings() {
        try {
            startActivity(new Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS));
            log("Membuka pengaturan Akses Penggunaan.");
        } catch (Exception e) {
            log("[GAGAL] Buka pengaturan Akses Penggunaan: " + e.getMessage());
            toast("Tidak bisa membuka pengaturan Akses Penggunaan");
        }
    }

    private void refreshChargingPerfUi() {
        if (swChargingPerf == null) return;
        boolean enabled = prefs.getBoolean(Automation.ChargingPerf.PREF_ENABLED, false);
        boolean active = prefs.getBoolean(Automation.ChargingPerf.PREF_TRIGGERED, false);
        boolean gmActive = prefs.getBoolean("gm_active", false);
        SysStats.BatteryInfo bat = SysStats.readBattery(this);
        String baseId = prefs.getString(Automation.ChargingPerf.PREF_PREV_PROFILE, "seimbang");
        String baseLabel = resolveProfile(baseId).label;
        if (!updatingChargingPerfUi) {
            updatingChargingPerfUi = true;
            swChargingPerf.setChecked(enabled);
            updatingChargingPerfUi = false;
        }
        if (chargingPerfStatusView != null) {
            chargingPerfStatusView.setText(Automation.ChargingPerf.formatStatus(
                enabled, active, bat.charging, gmActive, baseLabel));
        }
    }

    private void refreshSystemPowerSaveUi() {
        if (swSysPowerSave == null) return;
        boolean enabled = prefs.getBoolean(Automation.SystemPowerSave.PREF_ENABLED, false);
        boolean active = prefs.getBoolean(Automation.SystemPowerSave.PREF_TRIGGERED, false);
        boolean sysPsOn = SysStats.isPowerSaveMode(this);
        String baseId = prefs.getString(Automation.SystemPowerSave.PREF_PREV_PROFILE, "seimbang");
        String baseLabel = resolveProfile(baseId).label;
        if (!updatingSysPowerSaveUi) {
            updatingSysPowerSaveUi = true;
            swSysPowerSave.setChecked(enabled);
            updatingSysPowerSaveUi = false;
        }
        if (sysPowerSaveStatusView != null) {
            sysPowerSaveStatusView.setText(Automation.SystemPowerSave.formatStatus(
                enabled, sysPsOn, active, baseLabel));
        }
    }

    private void updateAutoBatterySaverLive(final SysStats.BatteryInfo bat) {
        if (bat == null || autoBatBusy) return;
        autoBatBusy = true;
        new Thread(new Runnable() {
            @Override public void run() {
                try {
                    boolean sysPsOn = SysStats.isPowerSaveMode(MainActivity.this);
                    final OverlayService.AutoProfileEval ev =
                        OverlayService.evaluateAutoProfilesSync(MainActivity.this, bat, sysPsOn);
                    uiHandler.post(new Runnable() {
                        @Override public void run() {
                            if (ev.changed && ev.lines != null) {
                                for (String l : ev.lines) log(l);
                            }
                            refreshAutoBatteryUi();
                            refreshChargingPerfUi();
                            refreshSystemPowerSaveUi();
                            if (ev.changed) {
                                refreshProfileUi();
                                refreshGameModeUi();
                            }
                        }
                    });
                } finally {
                    autoBatBusy = false;
                }
            }
        }).start();
    }

    // Pindai app kategori GAME yang baru terpasang di thread latar saat onResume (No. 49).
    private void scanForNewInstalledGames() {
        if (gameDetectScanBusy || gameDetectDialogShowing) return;
        gameDetectScanBusy = true;
        new Thread(new Runnable() {
            @Override public void run() {
                try {
                    List<GameStats.CustomGames.Entry> installed = SysStats.scanInstalledGameApps(MainActivity.this);
                    Set<String> customPkgs = GameStats.CustomGames.loadPkgSet(prefs);
                    Set<String> dismissed = GameStats.CustomGames.loadDismissed(prefs);
                    dismissed.addAll(sessionSkippedDetectedPkgs);
                    final List<GameStats.CustomGames.Entry> candidates =
                        GameStats.CustomGames.findNewCandidates(installed, customPkgs, dismissed);
                    if (!candidates.isEmpty()) {
                        uiHandler.post(new Runnable() {
                            @Override public void run() {
                                if (!isFinishing() && !isDestroyed() && !gameDetectDialogShowing) {
                                    showDetectedGameOfferDialog(candidates, 0);
                                }
                            }
                        });
                    }
                } finally {
                    gameDetectScanBusy = false;
                }
            }
        }).start();
    }

    private void showDetectedGameOfferDialog(final List<GameStats.CustomGames.Entry> candidates, final int idx) {
        if (candidates == null || idx >= candidates.size() || isFinishing() || isDestroyed()) {
            gameDetectDialogShowing = false;
            return;
        }
        final GameStats.CustomGames.Entry cand = candidates.get(idx);
        gameDetectDialogShowing = true;
        try {
            showAnimatedDialog(new AlertDialog.Builder(this)
                .setTitle("Game baru terdeteksi")
                .setMessage("Game baru terdeteksi: " + cand.label + ", tambahkan ke launcher?\n\n"
                    + GameStats.CustomGames.HONEST_NOTE)
                .setPositiveButton("Ya", new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface d, int w) {
                        List<GameStats.CustomGames.Entry> cur = GameStats.CustomGames.load(prefs);
                        GameStats.CustomGames.save(prefs, GameStats.CustomGames.addEntry(cur, cand.pkg, cand.label));
                        GameStats.CustomGames.markDismissed(prefs, cand.pkg);
                        log("[OK] Game kustom ditambahkan ke launcher: " + cand.label + " (" + cand.pkg + ").");
                        rebuildGameLauncher();
                        gameDetectDialogShowing = false;
                        showDetectedGameOfferDialog(candidates, idx + 1);
                    }
                })
                .setNegativeButton("Tidak", new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface d, int w) {
                        GameStats.CustomGames.markDismissed(prefs, cand.pkg);
                        log("[INFO] Game terdeteksi dilewati: " + cand.label + " (" + cand.pkg + ").");
                        gameDetectDialogShowing = false;
                        showDetectedGameOfferDialog(candidates, idx + 1);
                    }
                })
                .setOnCancelListener(new DialogInterface.OnCancelListener() {
                    @Override public void onCancel(DialogInterface d) {
                        sessionSkippedDetectedPkgs.add(cand.pkg);
                        gameDetectDialogShowing = false;
                    }
                })
                .create());
        } catch (Throwable ignored) {
            gameDetectDialogShowing = false;
        }
    }

    private void refreshScheduleUi() {
        if (swGmSchedule == null) return;
        boolean enabled = prefs.getBoolean(Automation.Schedule.PREF_ENABLED, false);
        int startMin = Automation.Schedule.clampMinuteOfDay(
            prefs.getInt(Automation.Schedule.PREF_START_MIN, Automation.Schedule.DEFAULT_START_MIN));
        int endMin = Automation.Schedule.clampMinuteOfDay(
            prefs.getInt(Automation.Schedule.PREF_END_MIN, Automation.Schedule.DEFAULT_END_MIN));
        int daysMask = prefs.getInt(Automation.Schedule.PREF_DAYS_MASK, Automation.Schedule.DEFAULT_DAYS_MASK);
        boolean triggered = prefs.getBoolean(Automation.Schedule.PREF_TRIGGERED, false);
        if (!updatingSchedUi) {
            updatingSchedUi = true;
            swGmSchedule.setChecked(enabled);
            updatingSchedUi = false;
        }
        if (schedStartBtn != null) schedStartBtn.setText("Mulai " + Automation.Schedule.formatTime(startMin));
        if (schedEndBtn != null) schedEndBtn.setText("Selesai " + Automation.Schedule.formatTime(endMin));
        for (int i = 0; i < 7; i++) {
            if (schedDayBtns[i] != null) {
                styleBtn(schedDayBtns[i],
                    Automation.Schedule.isDayEnabled(daysMask, i) ? BTN_GOLD : BTN_CHARCOAL);
            }
        }
        if (schedStatusView != null) {
            schedStatusView.setText("Jadwal: " + (enabled ? "Aktif" : "Nonaktif") + " • "
                + Automation.Schedule.formatTime(startMin) + "–" + Automation.Schedule.formatTime(endMin)
                + " • " + Automation.Schedule.formatDays(daysMask)
                + (triggered ? " • Game Mode otomatis AKTIF sekarang" : ""));
        }
    }

    private void showScheduleTimePicker(final boolean isStart) {
        final String key = isStart ? Automation.Schedule.PREF_START_MIN : Automation.Schedule.PREF_END_MIN;
        final int def = isStart ? Automation.Schedule.DEFAULT_START_MIN : Automation.Schedule.DEFAULT_END_MIN;
        int cur = Automation.Schedule.clampMinuteOfDay(prefs.getInt(key, def));
        showAnimatedDialog(new TimePickerDialog(this, new TimePickerDialog.OnTimeSetListener() {
            @Override public void onTimeSet(TimePicker view, int hourOfDay, int minute) {
                int picked = Automation.Schedule.clampMinuteOfDay(hourOfDay * 60 + minute);
                prefs.edit().putInt(key, picked).apply();
                log("Jadwal Game Mode " + (isStart ? "mulai" : "selesai") + " diubah ke "
                    + Automation.Schedule.formatTime(picked) + ".");
                refreshScheduleUi();
            }
        }, cur / 60, cur % 60, true));
    }

    private void evaluateGameModeScheduleLive() {
        if (schedBusy) return;
        boolean enabled = prefs.getBoolean(Automation.Schedule.PREF_ENABLED, false);
        if (!enabled) return;
        int startMin = prefs.getInt(Automation.Schedule.PREF_START_MIN, Automation.Schedule.DEFAULT_START_MIN);
        int endMin = prefs.getInt(Automation.Schedule.PREF_END_MIN, Automation.Schedule.DEFAULT_END_MIN);
        int daysMask = prefs.getInt(Automation.Schedule.PREF_DAYS_MASK, Automation.Schedule.DEFAULT_DAYS_MASK);
        Calendar cal = Calendar.getInstance();
        int day0Sun = cal.get(Calendar.DAY_OF_WEEK) - 1;
        int nowMin = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE);
        boolean inWindow = Automation.Schedule.isWithinSchedule(true, startMin, endMin, daysMask, day0Sun, nowMin);
        boolean wasTriggered = prefs.getBoolean(Automation.Schedule.PREF_TRIGGERED, false);
        boolean gmActive = prefs.getBoolean("gm_active", false);
        int action = Automation.Schedule.evaluate(enabled, inWindow, wasTriggered, gmActive);
        if (action == Automation.Schedule.ACTION_AUTO_ENABLE) {
            schedBusy = true;
            prefs.edit().putBoolean(Automation.Schedule.PREF_TRIGGERED, true).apply();
            log("[INFO] Jadwal Game Mode: jam main tiba — Game Mode menyala otomatis.");
            enableGameMode();
            schedBusy = false;
            refreshScheduleUi();
        } else if (action == Automation.Schedule.ACTION_AUTO_DISABLE) {
            schedBusy = true;
            log("[INFO] Jadwal Game Mode: jam main selesai — Game Mode dimatikan otomatis.");
            disableGameMode();
            schedBusy = false;
            refreshScheduleUi();
        }
    }

    // ==================== v2.9.0 JARINGAN & ALAT (No. 56, 63, 64, 67, 78, 89) ====================

    private void refreshLangUi() {
        String lang = Strings.loadLang(prefs);
        boolean isEn = Strings.LANG_EN.equals(lang);
        if (langIdBtn != null) styleBtn(langIdBtn, isEn ? BTN_CHARCOAL : BTN_GOLD);
        if (langEnBtn != null) styleBtn(langEnBtn, isEn ? BTN_GOLD : BTN_CHARCOAL);
        if (langStatusView != null) {
            langStatusView.setText(isEn ? "Active language: English" : "Bahasa aktif: Indonesia");
        }
    }

    private void setAppLanguage(String lang) {
        String norm = Strings.normalizeLang(lang);
        if (norm.equals(Strings.loadLang(prefs))) {
            refreshLangUi();
            return;
        }
        Strings.saveLang(prefs, norm);
        log("[OK] Bahasa diubah ke " + (Strings.LANG_EN.equals(norm) ? "English" : "Indonesia") + ".");
        recreate();
    }

    private void refreshAutoJunkScheduleUi() {
        if (swAutoJunkSched == null) return;
        boolean enabled = prefs.getBoolean(Automation.AutoJunkSchedule.PREF_ENABLED, false);
        int timeMin = Automation.Schedule.clampMinuteOfDay(
            prefs.getInt(Automation.AutoJunkSchedule.PREF_TIME_MIN, Automation.AutoJunkSchedule.DEFAULT_TIME_MIN));
        int daysMask = prefs.getInt(Automation.AutoJunkSchedule.PREF_DAYS_MASK,
            Automation.AutoJunkSchedule.DEFAULT_DAYS_MASK);
        String lastDate = prefs.getString(Automation.AutoJunkSchedule.PREF_LAST_RUN_DATE, "");
        String lastRes = prefs.getString(Automation.AutoJunkSchedule.PREF_LAST_RESULT, "");
        if (!updatingAutoJunkUi) {
            updatingAutoJunkUi = true;
            swAutoJunkSched.setChecked(enabled);
            updatingAutoJunkUi = false;
        }
        if (autoJunkTimeBtn != null) {
            autoJunkTimeBtn.setText("Jam " + Automation.Schedule.formatTime(timeMin));
        }
        for (int i = 0; i < 7; i++) {
            if (autoJunkDayBtns[i] != null) {
                styleBtn(autoJunkDayBtns[i],
                    Automation.Schedule.isDayEnabled(daysMask, i) ? BTN_GOLD : BTN_CHARCOAL);
            }
        }
        if (autoJunkStatusView != null) {
            autoJunkStatusView.setText(Automation.AutoJunkSchedule.formatStatus(
                enabled, timeMin, daysMask, lastDate, lastRes));
        }
    }

    private void showAutoJunkTimePicker() {
        int cur = Automation.Schedule.clampMinuteOfDay(
            prefs.getInt(Automation.AutoJunkSchedule.PREF_TIME_MIN, Automation.AutoJunkSchedule.DEFAULT_TIME_MIN));
        showAnimatedDialog(new TimePickerDialog(this, new TimePickerDialog.OnTimeSetListener() {
            @Override public void onTimeSet(TimePicker view, int hourOfDay, int minute) {
                int picked = Automation.Schedule.clampMinuteOfDay(hourOfDay * 60 + minute);
                prefs.edit().putInt(Automation.AutoJunkSchedule.PREF_TIME_MIN, picked).apply();
                log("Jadwal bersihkan sampah otomatis diubah ke " + Automation.Schedule.formatTime(picked) + ".");
                refreshAutoJunkScheduleUi();
            }
        }, cur / 60, cur % 60, true));
    }

    private void evaluateAutoJunkScheduleLive() {
        if (autoJunkEvalBusy || prefs == null) return;
        if (!prefs.getBoolean(Automation.AutoJunkSchedule.PREF_ENABLED, false)) return;
        autoJunkEvalBusy = true;
        new Thread(new Runnable() {
            @Override public void run() {
                try {
                    final String line = OverlayService.evaluateAutoJunkScheduleSync(MainActivity.this);
                    if (line != null && !activityDestroyed) {
                        uiHandler.post(new Runnable() {
                            @Override public void run() {
                                if (activityDestroyed) return;
                                drainOverlayLogs();
                                refreshAutoJunkScheduleUi();
                            }
                        });
                    }
                } finally {
                    autoJunkEvalBusy = false;
                }
            }
        }).start();
    }

    private void runGamePingTest() {
        if (gamePingBusy) return;
        gamePingBusy = true;
        if (gamePingBtn != null) {
            gamePingBtn.setEnabled(false);
            gamePingBtn.setText(Strings.t("Menguji ping..."));
            styleBtn(gamePingBtn, BTN_DISABLED);
        }
        if (gamePingResultView != null) {
            gamePingResultView.setText("Menguji latensi ke endpoint publik...");
        }
        new Thread(new Runnable() {
            @Override public void run() {
                final StringBuilder sb = new StringBuilder();
                try {
                    NetworkTools.GamePing.Target[] targets = NetworkTools.GamePing.TARGETS;
                    for (int i = 0; i < targets.length; i++) {
                        NetworkTools.GamePing.Target t = targets[i];
                        int ms = t.isReference
                            ? SysStats.pingDnsMs(NetworkTools.GamePing.DEFAULT_TIMEOUT_MS)
                            : SysStats.pingHostMs(t.host, t.port, NetworkTools.GamePing.DEFAULT_TIMEOUT_MS);
                        if (i > 0) sb.append('\n');
                        sb.append(NetworkTools.GamePing.formatRow(t, ms));
                    }
                    sb.append("\nWaktu tes: ").append(NetworkTools.GamePing.formatTestTime(System.currentTimeMillis()));
                } finally {
                    final String output = sb.toString();
                    uiHandler.post(new Runnable() {
                        @Override public void run() {
                            gamePingBusy = false;
                            if (activityDestroyed) return;
                            if (gamePingResultView != null) gamePingResultView.setText(output);
                            if (gamePingBtn != null) {
                                gamePingBtn.setEnabled(true);
                                gamePingBtn.setText(Strings.t(NetworkTools.GamePing.BTN_START));
                                styleBtn(gamePingBtn, BTN_GOLD_OUTLINE);
                            }
                            log("[OK] Tes ping server game selesai:\n" + output);
                        }
                    });
                }
            }
        }).start();
    }

    private void runInternetSpeedTest() {
        if (speedTestBusy) return;
        speedTestBusy = true;
        if (speedTestBtn != null) {
            speedTestBtn.setEnabled(false);
            speedTestBtn.setText(Strings.t("Mengukur unduh..."));
            styleBtn(speedTestBtn, BTN_DISABLED);
        }
        if (speedTestResultView != null) {
            speedTestResultView.setText("Mengunduh sampel dari Cloudflare (timeout 15 dtk)...");
        }
        new Thread(new Runnable() {
            @Override public void run() {
                final NetworkTools.SpeedTest.Result res = NetworkTools.SpeedTest.runDownloadTest(
                    NetworkTools.SpeedTest.DOWNLOAD_URL, NetworkTools.SpeedTest.TIMEOUT_MS);
                final String summary = NetworkTools.SpeedTest.formatResult(res);
                uiHandler.post(new Runnable() {
                    @Override public void run() {
                        speedTestBusy = false;
                        if (activityDestroyed) return;
                        if (speedTestResultView != null) {
                            speedTestResultView.setText(summary);
                            speedTestResultView.setTextColor(res.ok ? C_GOLD_GLOW : C_RED);
                        }
                        if (speedTestBtn != null) {
                            speedTestBtn.setEnabled(true);
                            speedTestBtn.setText(Strings.t(NetworkTools.SpeedTest.BTN_START));
                            styleBtn(speedTestBtn, BTN_GOLD_OUTLINE);
                        }
                        log((res.ok ? "[OK] " : "[GAGAL] ") + "Tes kecepatan internet: " + summary);
                    }
                });
            }
        }).start();
    }

    private void checkLingXuanUpdate(final boolean userInitiated) {
        if (updateCheckBusy) return;
        updateCheckBusy = true;
        if (aboutUpdateCheckBtn != null) {
            aboutUpdateCheckBtn.setEnabled(false);
            styleBtn(aboutUpdateCheckBtn, BTN_DISABLED);
        }
        if (aboutUpdateStatusVal != null && userInitiated) {
            aboutUpdateStatusVal.setText("Memeriksa versi terbaru...");
        }
        new Thread(new Runnable() {
            @Override public void run() {
                final NetworkTools.UpdateCheck.Result res = NetworkTools.UpdateCheck.checkSync(
                    NetworkTools.UpdateCheck.VERSION_CHECK_URL,
                    NetworkTools.UpdateCheck.INSTALLED_VERSION,
                    NetworkTools.UpdateCheck.TIMEOUT_MS);
                uiHandler.post(new Runnable() {
                    @Override public void run() {
                        updateCheckBusy = false;
                        if (activityDestroyed) return;
                        if (aboutUpdateStatusVal != null) {
                            aboutUpdateStatusVal.setText(NetworkTools.UpdateCheck.formatDisplay(res));
                            aboutUpdateStatusVal.setTextColor(res.updateAvailable ? C_GOLD_GLOW : C_TEXT);
                        }
                        // v2.15.0 (No. 114): simpan versi terbaru yang diketahui untuk banner About.
                        if (res.updateAvailable && res.latestVersion != null) {
                            prefs.edit().putString(Automation.AutoUpdateCheck.PREF_LATEST_KNOWN, res.latestVersion).apply();
                        }
                        refreshUpdateBanner();
                        if (aboutUpdateCheckBtn != null) {
                            aboutUpdateCheckBtn.setEnabled(true);
                            styleBtn(aboutUpdateCheckBtn, BTN_GOLD_OUTLINE);
                        }
                        if (userInitiated) {
                            log("[INFO] Cek update LingXuan: " + res.statusText + ".");
                        }
                    }
                });
            }
        }).start();
    }

    private void refreshHeavyUsageList() {
        if (heavyUsageStatusView == null || heavyUsageListBox == null) return;
        boolean permGranted = SysStats.hasUsageStatsPermission(this);
        if (heavyUsagePermBtn != null) {
            heavyUsagePermBtn.setVisibility(permGranted ? View.GONE : View.VISIBLE);
        }
        if (!permGranted) {
            heavyUsageLoaded = false;
            heavyUsageStatusView.setText("Izin Akses Penggunaan belum diberikan. Berikan izin untuk melihat data UsageStats 7 hari terakhir.");
            heavyUsageListBox.removeAllViews();
            return;
        }
        if (heavyUsageBusy) return;
        heavyUsageBusy = true;
        heavyUsageStatusView.setText("Memuat daftar pemakaian 7 hari terakhir...");
        final String activeGamePkg = prefs != null
            ? prefs.getString(OverlayService.PanelSpec.PREF_LAST_PKG, "") : "";
        new Thread(new Runnable() {
            @Override public void run() {
                final List<NetworkTools.HeavyUsage.UsageApp> apps = SysStats.queryTopUsageApps(
                    MainActivity.this,
                    NetworkTools.HeavyUsage.WINDOW_DAYS,
                    NetworkTools.HeavyUsage.MAX_APPS,
                    activeGamePkg);
                uiHandler.post(new Runnable() {
                    @Override public void run() {
                        heavyUsageBusy = false;
                        if (activityDestroyed || heavyUsageListBox == null || heavyUsageStatusView == null) return;
                        heavyUsageLoaded = true;
                        heavyUsageListBox.removeAllViews();
                        if (apps.isEmpty()) {
                            heavyUsageStatusView.setText("Belum ada data pemakaian aplikasi latar 7 hari terakhir.");
                            return;
                        }
                        heavyUsageStatusView.setText("Top " + apps.size() + " aplikasi berdasarkan waktu foreground (7 hari terakhir):");
                        for (int i = 0; i < apps.size(); i++) {
                            final NetworkTools.HeavyUsage.UsageApp app = apps.get(i);
                            LinearLayout row = new LinearLayout(MainActivity.this);
                            row.setOrientation(LinearLayout.HORIZONTAL);
                            row.setGravity(Gravity.CENTER_VERTICAL);
                            row.setMinimumHeight(dp(ThemeSpec.TOUCH_TARGET_MIN_DP));
                            row.setPadding(dp(12), dp(8), dp(8), dp(8));
                            GradientDrawable bg = new GradientDrawable();
                            bg.setColor(ThemeSpec.SUB_ROW);
                            bg.setCornerRadius(dp(ThemeSpec.CORNER_BTN_DP));
                            bg.setStroke(Math.max(1, dp(1)), ThemeSpec.HAIRLINE);
                            row.setBackground(bg);
                            LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                            rlp.setMargins(0, 0, 0, dp(ThemeSpec.SPACE_ITEM_DP));
                            row.setLayoutParams(rlp);

                            TextView tv = new TextView(MainActivity.this);
                            tv.setText((i + 1) + ". " + NetworkTools.HeavyUsage.formatUsageLine(app));
                            tv.setTextSize(ThemeSpec.TEXT_SMALL_SP);
                            tv.setTextColor(C_TEXT);
                            applyTabularNums(tv);
                            LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(
                                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
                            tlp.setMargins(0, 0, dp(ThemeSpec.SPACE_ITEM_DP), 0);
                            tv.setLayoutParams(tlp);
                            row.addView(tv);

                            final Button stopBtn = new Button(MainActivity.this);
                            stopBtn.setText(Strings.t("Tutup"));
                            stopBtn.setAllCaps(false);
                            stopBtn.setTextSize(ThemeSpec.TEXT_SMALL_SP);
                            stopBtn.setMinHeight(dp(ThemeSpec.TOUCH_TARGET_MIN_DP));
                            stopBtn.setMinimumHeight(dp(ThemeSpec.TOUCH_TARGET_MIN_DP));
                            stopBtn.setPadding(dp(12), dp(8), dp(12), dp(8));
                            styleBtn(stopBtn, BTN_DANGER);
                            stopBtn.setOnClickListener(new View.OnClickListener() {
                                @Override public void onClick(View v) {
                                    stopHeavyUsageApp(app.pkg, app.label, stopBtn);
                                }
                            });
                            row.addView(stopBtn);
                            heavyUsageListBox.addView(row);
                        }
                    }
                });
            }
        }).start();
    }

    private void stopHeavyUsageApp(final String pkg, final String label, final Button btn) {
        final String activeGamePkg = prefs != null
            ? prefs.getString(OverlayService.PanelSpec.PREF_LAST_PKG, "") : "";
        Set<String> protectedPkgs = Automation.AppPolicy.loadProtected(prefs);
        if (!Automation.AppPolicy.canStopApp(pkg, getPackageName(), activeGamePkg, protectedPkgs)) {
            toast("Aplikasi ini dikecualikan atau dilindungi");
            return;
        }
        if (btn != null) {
            btn.setEnabled(false);
            styleBtn(btn, BTN_DISABLED);
        }
        new Thread(new Runnable() {
            @Override public void run() {
                String msg;
                if (ShizukuHelper.isGranted()) {
                    ShizukuHelper.Result r = ShizukuHelper.exec("am force-stop " + pkg, 4000);
                    msg = r.ok
                        ? ("[OK] Menutup " + label + " via Shizuku (am force-stop " + pkg + ")")
                        : ("[GAGAL] Menutup " + label + " via Shizuku: " + r.summary());
                } else {
                    ActivityManager am = (ActivityManager) getSystemService(ACTIVITY_SERVICE);
                    if (am != null) {
                        try {
                            am.killBackgroundProcesses(pkg);
                            msg = "[OK] Menghentikan proses latar " + label + " (" + pkg + ", tanpa Shizuku)";
                        } catch (Exception e) {
                            msg = "[GAGAL] Menghentikan " + label + ": " + e.getMessage();
                        }
                    } else {
                        msg = "[GAGAL] ActivityManager tidak tersedia";
                    }
                }
                final String finalMsg = msg;
                uiHandler.post(new Runnable() {
                    @Override public void run() {
                        if (activityDestroyed) return;
                        log(finalMsg);
                        toast(finalMsg.startsWith("[OK]") ? ("Menutup " + label) : finalMsg);
                        if (btn != null) {
                            btn.setEnabled(true);
                            styleBtn(btn, BTN_DANGER);
                        }
                    }
                });
            }
        }).start();
    }

    private void refreshDataSaverUi() {
        if (swGmDataSaver == null) return;
        boolean enabled = prefs.getBoolean(Automation.DataSaver.PREF_ENABLED, true);
        if (!updatingDataSaverUi) {
            updatingDataSaverUi = true;
            swGmDataSaver.setChecked(enabled);
            updatingDataSaverUi = false;
        }
        if (gmDataSaverStatus != null) {
            boolean syncOff;
            try {
                syncOff = !ContentResolver.getMasterSyncAutomatically();
            } catch (Exception e) {
                syncOff = false;
            }
            boolean vendingBlocked = prefs.getBoolean("gm_saved_vending_op", false);
            gmDataSaverStatus.setText(Automation.DataSaver.formatStatus(
                enabled, syncOff, vendingBlocked, ShizukuHelper.isGranted()));
        }
    }

    private void refreshFpsDropUi() {
        if (swFpsDropAlert == null) return;
        boolean enabled = prefs.getBoolean(Automation.FpsDropMonitor.PREF_ENABLED, true);
        int thr = Automation.FpsDropMonitor.clampThreshold(
            prefs.getInt(Automation.FpsDropMonitor.PREF_THRESHOLD, Automation.FpsDropMonitor.DEFAULT_THRESHOLD));
        if (!updatingFpsDropUi) {
            updatingFpsDropUi = true;
            swFpsDropAlert.setChecked(enabled);
            updatingFpsDropUi = false;
        }
        for (int i = 0; i < Automation.FpsDropMonitor.THRESHOLD_OPTIONS.length; i++) {
            if (fpsDropThrBtns[i] != null) {
                styleBtn(fpsDropThrBtns[i],
                    Automation.FpsDropMonitor.THRESHOLD_OPTIONS[i] == thr ? BTN_GOLD : BTN_CHARCOAL);
            }
        }
        if (fpsDropStatusView != null) {
            fpsDropStatusView.setText("Peringatan: " + (enabled ? "Aktif" : "Nonaktif")
                + " • Ambang " + thr + " FPS (rata-rata 5 dtk) • jeda 30 dtk");
        }
    }

    private void refreshBoostAppPolicySummary() {
        Set<String> protectedPkgs = Automation.AppPolicy.loadProtected(prefs);
        Set<String> alwaysCloseRaw = Automation.AppPolicy.loadAlwaysClose(prefs);
        Set<String> effective = Automation.AppPolicy.resolveEffectiveAlwaysClose(alwaysCloseRaw, protectedPkgs);
        Set<String> conflicts = Automation.AppPolicy.findConflicts(alwaysCloseRaw, protectedPkgs);
        String summary = Automation.AppPolicy.formatBoostCardSummary(
            effective.size(), protectedPkgs.size(), conflicts.size());
        if (boostAppPolicySummary != null) boostAppPolicySummary.setText(summary);
        if (appPolicySummaryView != null) appPolicySummaryView.setText(summary);
        if (appPolicyConflictBanner != null) {
            String notice = Automation.AppPolicy.formatConflictNotice(conflicts);
            appPolicyConflictBanner.setVisibility(notice.isEmpty() ? View.GONE : View.VISIBLE);
            if (!notice.isEmpty()) appPolicyConflictBanner.setText(notice);
        }
    }

    private void loadInstalledAppsForPolicy() {
        if (appPolicyLoaded || appPolicyLoading) return;
        appPolicyLoading = true;
        if (appPolicyLoadBtn != null) appPolicyLoadBtn.setText("Memuat daftar app...");
        new Thread(new Runnable() {
            @Override public void run() {
                final List<AppPolicyEntry> entries = new ArrayList<AppPolicyEntry>();
                try {
                    PackageManager pm = getPackageManager();
                    List<ApplicationInfo> all = pm != null ? pm.getInstalledApplications(0) : null;
                    if (all != null) {
                        for (ApplicationInfo ai : all) {
                            if (ai == null || ai.packageName == null) continue;
                            if ((ai.flags & ApplicationInfo.FLAG_SYSTEM) != 0) continue;
                            if (ai.packageName.equals(getPackageName())) continue;
                            if (ai.packageName.equals(ShizukuHelper.MANAGER_PKG)) continue;
                            if (GameStats.CustomGames.isKnownOrCustomGame(prefs, ai.packageName)) continue;
                            CharSequence label = pm.getApplicationLabel(ai);
                            Drawable icon = null;
                            try { icon = pm.getApplicationIcon(ai); } catch (Exception ignored) {}
                            entries.add(new AppPolicyEntry(ai.packageName,
                                label != null ? label.toString() : ai.packageName, icon));
                        }
                    }
                    Collections.sort(entries, new Comparator<AppPolicyEntry>() {
                        @Override public int compare(AppPolicyEntry a, AppPolicyEntry b) {
                            return a.label.compareToIgnoreCase(b.label);
                        }
                    });
                } catch (Exception e) {
                    log("[GAGAL] Muat daftar app: " + e.getMessage());
                }
                final List<AppPolicyEntry> result = entries;
                uiHandler.post(new Runnable() {
                    @Override public void run() {
                        if (activityDestroyed) return;
                        installedAppEntries.clear();
                        installedAppEntries.addAll(result);
                        appPolicyLoaded = true;
                        appPolicyLoading = false;
                        if (appPolicyLoadBtn != null) appPolicyLoadBtn.setText("Muat Ulang Daftar App");
                        rebuildAppPolicyList();
                        // v2.15.0 (No. 101): daftar yang sama dipakai Filter Notifikasi.
                        rebuildNotifFilterList();
                    }
                });
            }
        }).start();
    }

    private void rebuildAppPolicyList() {
        if (appPolicyListBox == null) return;
        appPolicyListBox.removeAllViews();
        String filter = "";
        if (appPolicyFilterInput != null) {
            Editable ed = appPolicyFilterInput.getText();
            if (ed != null) filter = ed.toString().trim().toLowerCase(Locale.US);
        }
        final Set<String> alwaysClose = Automation.AppPolicy.loadAlwaysClose(prefs);
        final Set<String> protectedPkgs = Automation.AppPolicy.loadProtected(prefs);
        int shown = 0;
        for (final AppPolicyEntry e : installedAppEntries) {
            if (!filter.isEmpty()
                && !e.label.toLowerCase(Locale.US).contains(filter)
                && !e.pkg.toLowerCase(Locale.US).contains(filter)) continue;
            if (shown >= 150) break;
            shown++;
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setMinimumHeight(dp(ThemeSpec.TOUCH_TARGET_MIN_DP));
            row.setPadding(dp(8), dp(8), dp(8), dp(8));
            GradientDrawable rowBg = new GradientDrawable();
            rowBg.setColor(ThemeSpec.SUB_ROW);
            rowBg.setCornerRadius(dp(ThemeSpec.CORNER_BTN_DP));
            rowBg.setStroke(Math.max(1, dp(1)), ThemeSpec.HAIRLINE);
            row.setBackground(rowBg);
            LinearLayout.LayoutParams rowLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            rowLp.setMargins(0, 0, 0, dp(4));
            row.setLayoutParams(rowLp);
            if (e.icon != null) {
                ImageView iv = new ImageView(this);
                iv.setImageDrawable(e.icon);
                LinearLayout.LayoutParams ivLp = new LinearLayout.LayoutParams(dp(36), dp(36));
                ivLp.setMargins(0, 0, dp(8), 0);
                iv.setLayoutParams(ivLp);
                row.addView(iv);
            }
            LinearLayout textCol = new LinearLayout(this);
            textCol.setOrientation(LinearLayout.VERTICAL);
            textCol.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            TextView labelView = new TextView(this);
            labelView.setText(e.label);
            labelView.setTextSize(ThemeSpec.TEXT_BODY_SP);
            labelView.setTextColor(C_TEXT);
            textCol.addView(labelView);
            TextView pkgView = new TextView(this);
            pkgView.setText(e.pkg);
            pkgView.setTextSize(ThemeSpec.TEXT_SMALL_SP);
            pkgView.setTextColor(C_MUTED);
            textCol.addView(pkgView);
            row.addView(textCol);
            final Button tutupBtn = new Button(this);
            tutupBtn.setText("Tutup");
            tutupBtn.setTextSize(ThemeSpec.TEXT_SMALL_SP);
            styleBtn(tutupBtn, alwaysClose.contains(e.pkg) ? BTN_GOLD : BTN_CHARCOAL);
            tutupBtn.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    Set<String> next = Automation.AppPolicy.loadAlwaysClose(prefs);
                    if (next.contains(e.pkg)) next.remove(e.pkg); else next.add(e.pkg);
                    prefs.edit().putStringSet(Automation.AppPolicy.PREF_ALWAYS_CLOSE, next).apply();
                    log((next.contains(e.pkg) ? "Ditambah ke daftar selalu ditutup: " : "Dihapus dari daftar selalu ditutup: ") + e.pkg);
                    rebuildAppPolicyList();
                }
            });
            row.addView(tutupBtn);
            final Button lindungiBtn = new Button(this);
            lindungiBtn.setText("Lindungi");
            lindungiBtn.setTextSize(ThemeSpec.TEXT_SMALL_SP);
            styleBtn(lindungiBtn, protectedPkgs.contains(e.pkg) ? BTN_GOLD : BTN_CHARCOAL);
            lindungiBtn.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    Set<String> next = Automation.AppPolicy.loadProtected(prefs);
                    if (next.contains(e.pkg)) next.remove(e.pkg); else next.add(e.pkg);
                    prefs.edit().putStringSet(Automation.AppPolicy.PREF_PROTECTED, next).apply();
                    log((next.contains(e.pkg) ? "Ditambah ke daftar dilindungi: " : "Dihapus dari daftar dilindungi: ") + e.pkg);
                    rebuildAppPolicyList();
                }
            });
            row.addView(lindungiBtn);
            appPolicyListBox.addView(row);
        }
        if (shown == 0) {
            addText(appPolicyListBox,
                installedAppEntries.isEmpty() ? "Belum ada daftar — ketuk 'Muat Daftar App'." : "Tidak ada app yang cocok dengan filter.",
                C_MUTED, ThemeSpec.TEXT_SMALL_SP, false);
        }
        refreshBoostAppPolicySummary();
    }

    // ==================== STATISTIK & LANJUTAN v2.5.0 (No. 17, 26, 27, 30, 21, 40) ====================

    private void refreshPingUi() {
        if (pingStatusView != null) {
            pingStatusView.setText(GameStats.PingHistory.formatStatus(
                pingHistory.last(), pingHistory.avg(), pingHistory.max(), pingHistory.size()));
        }
    }

    private void refreshJunkCleanUi() {
        if (swJunkClean == null) return;
        if (!updatingJunkCleanUi) {
            updatingJunkCleanUi = true;
            swJunkClean.setChecked(prefs.getBoolean(GameStats.JunkClean.PREF_ENABLED, false));
            updatingJunkCleanUi = false;
        }
    }

    private void refreshStatsUi() {
        if (statsStatusView == null) return;
        String last = prefs.getString(GameStats.PREF_LAST_SESSION_SUMMARY, "");
        List<Games.Game> allGames = GameStats.CustomGames.allLauncherGames(prefs);
        List<long[]> ranked = new ArrayList<long[]>();
        long totalMin = 0;
        int totalSessions = 0;
        for (int i = 0; i < allGames.size(); i++) {
            Games.Game g = allGames.get(i);
            long m = prefs.getLong(GameStats.statsMinutesKey(g.pkg), 0);
            int s = prefs.getInt(GameStats.statsSessionsKey(g.pkg), 0);
            if (m > 0 || s > 0) ranked.add(new long[] { m, i });
        }
        Collections.sort(ranked, new Comparator<long[]>() {
            @Override public int compare(long[] a, long[] b) { return Long.compare(b[0], a[0]); }
        });
        StringBuilder sb = new StringBuilder();
        sb.append("Sesi terakhir: ").append(last.isEmpty() ? "Belum ada sesi tercatat." : last);
        for (long[] r : ranked) {
            Games.Game g = allGames.get((int) r[1]);
            long m = r[0];
            int s = prefs.getInt(GameStats.statsSessionsKey(g.pkg), 0);
            totalMin += m;
            totalSessions += s;
            sb.append("\n").append(GameStats.formatTotalsLine(g.name, m, s));
        }
        sb.append("\nTotal: ").append(GameStats.formatDuration(totalMin * 60_000L))
            .append(" • ").append(totalSessions).append(" sesi");
        statsStatusView.setText(sb.toString());
    }

    // v2.14.0 — Pencapaian Pribadi / milestone (No. 111): hitung dari statistik tercatat.
    private void refreshMilestonesUi() {
        if (milestonesStatusView == null) return;
        long totalMin = 0;
        int totalSessions = 0;
        int distinctGames = 0;
        for (Games.Game g : GameStats.CustomGames.allLauncherGames(prefs)) {
            long m = prefs.getLong(GameStats.statsMinutesKey(g.pkg), 0);
            int s = prefs.getInt(GameStats.statsSessionsKey(g.pkg), 0);
            if (m > 0 || s > 0) {
                totalMin += m;
                totalSessions += s;
                distinctGames++;
            }
        }
        int bestAvgFps = prefs.getInt(GameStats.PREF_BEST_AVG_FPS, -1);
        long longestMs = prefs.getLong(GameStats.PREF_LONGEST_SESSION_MS, 0L);
        StringBuilder sb = new StringBuilder();
        SharedPreferences.Editor ed = null;
        for (GameStats.Milestones.Def d : GameStats.Milestones.ALL) {
            boolean unlocked = GameStats.Milestones.isUnlocked(
                d.id, totalMin, totalSessions, bestAvgFps, longestMs, distinctGames);
            String status;
            if (unlocked) {
                String date = prefs.getString(GameStats.Milestones.unlockKey(d.id), "");
                if (date.isEmpty()) {
                    date = GameStats.formatDateId(System.currentTimeMillis());
                    if (ed == null) ed = prefs.edit();
                    ed.putString(GameStats.Milestones.unlockKey(d.id), date);
                }
                status = "[Terbuka] " + d.title + " · " + d.target + " · " + date;
            } else {
                status = "[Terkunci] " + d.title + " · "
                    + GameStats.Milestones.formatProgress(
                        d.id, totalMin, totalSessions, bestAvgFps, longestMs, distinctGames);
            }
            if (sb.length() > 0) sb.append("\n");
            sb.append(status);
        }
        if (ed != null) ed.apply();
        milestonesStatusView.setText(sb.toString());
    }

    // v2.14.0 — Game lama tidak dimainkan (No. 108): daftar + Buka / Hapus Instalasi.
    private void refreshStaleGamesUi() {
        if (staleGamesBox == null) return;
        staleGamesBox.removeAllViews();
        final long nowMs = System.currentTimeMillis();
        List<Games.Game> stale = new ArrayList<Games.Game>();
        for (Games.Game g : GameStats.CustomGames.allLauncherGames(prefs)) {
            if (GameStats.StaleGames.isStale(prefs.getLong(GameStats.lastPlayedKey(g.pkg), 0L), nowMs)) {
                stale.add(g);
            }
        }
        if (stale.isEmpty()) {
            addText(staleGamesBox, "Tidak ada game yang sudah 30 hari tidak dimainkan.", C_MUTED, ThemeSpec.TEXT_SMALL_SP, false);
            return;
        }
        Collections.sort(stale, new Comparator<Games.Game>() {
            @Override public int compare(Games.Game a, Games.Game b) {
                long da = GameStats.StaleGames.daysSince(prefs.getLong(GameStats.lastPlayedKey(a.pkg), 0L), nowMs);
                long db = GameStats.StaleGames.daysSince(prefs.getLong(GameStats.lastPlayedKey(b.pkg), 0L), nowMs);
                long ra = da < 0L ? Long.MAX_VALUE : da;
                long rb = db < 0L ? Long.MAX_VALUE : db;
                int c = Long.compare(rb, ra);
                if (c != 0) return c;
                return a.name.compareToIgnoreCase(b.name);
            }
        });
        for (final Games.Game g : stale) {
            final boolean inst = isInstalled(g.pkg);
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.VERTICAL);
            row.setPadding(dp(12), dp(12), dp(12), dp(12));
            GradientDrawable bg = new GradientDrawable();
            bg.setColor(ThemeSpec.SUB_ROW);
            bg.setCornerRadius(dp(ThemeSpec.CORNER_BTN_DP));
            bg.setStroke(Math.max(1, dp(1)), ThemeSpec.HAIRLINE);
            row.setBackground(bg);
            LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            rlp.setMargins(0, 0, 0, dp(ThemeSpec.SPACE_ITEM_DP));
            row.setLayoutParams(rlp);
            staleGamesBox.addView(row);
            addText(row, g.name + (g.isCustom() ? " (Kustom)" : ""), C_TEXT, ThemeSpec.TEXT_BODY_SP, false);
            long lastPlayedMs = prefs.getLong(GameStats.lastPlayedKey(g.pkg), 0L);
            addText(row, GameStats.StaleGames.formatStaleLine(lastPlayedMs, nowMs),
                C_MUTED, ThemeSpec.TEXT_SMALL_SP, false);
            Long sizeBytes = launcherSizeBytesByPkg.get(g.pkg);
            Boolean sizeTotal = launcherSizeTotalByPkg.get(g.pkg);
            long sb = sizeBytes != null ? sizeBytes : -1L;
            boolean tot = sizeTotal != null && sizeTotal;
            addText(row, "Ukuran: " + SysStats.GameSize.formatSizeLine(sb, tot),
                C_MUTED, ThemeSpec.TEXT_SMALL_SP, false);
            if (inst) {
                LinearLayout btns = new LinearLayout(this);
                btns.setOrientation(LinearLayout.HORIZONTAL);
                row.addView(btns);
                Button openBtn = makeRowBtn(btns, "Buka", 1f);
                openBtn.setTextSize(ThemeSpec.TEXT_SMALL_SP);
                styleBtn(openBtn, BTN_GOLD_OUTLINE);
                openBtn.setOnClickListener(new View.OnClickListener() {
                    @Override public void onClick(View v) { launchGamePlain(g); }
                });
                Button uninstallBtn = makeRowBtn(btns, "Hapus Instalasi", 1f);
                uninstallBtn.setTextSize(ThemeSpec.TEXT_SMALL_SP);
                styleBtn(uninstallBtn, BTN_DANGER);
                uninstallBtn.setOnClickListener(new View.OnClickListener() {
                    @Override public void onClick(View v) {
                        try {
                            Intent del = new Intent(Intent.ACTION_DELETE,
                                Uri.parse("package:" + g.pkg));
                            del.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                            startActivity(del);
                            log("Membuka halaman hapus instalasi: " + g.name + " (sistem yang menghapus).");
                        } catch (Exception e) {
                            log("[GAGAL] Buka halaman hapus instalasi " + g.name + ": " + e.getMessage());
                            toast("Gagal membuka halaman hapus instalasi");
                        }
                    }
                });
            } else {
                addText(row, "Belum terpasang", C_MUTED, ThemeSpec.TEXT_SMALL_SP, false);
            }
        }
    }

    private boolean isTournamentActive() {
        long endMs = prefs.getLong(GameStats.Tournament.PREF_END_MS, 0);
        return prefs.getBoolean(GameStats.Tournament.PREF_ACTIVE, false)
            && GameStats.Tournament.isActive(endMs, System.currentTimeMillis());
    }

    private void startTournament() {
        if (tournamentBusy || isTournamentActive()) return;
        tournamentBusy = true;
        final String prevProfile = prefs.getString("active_profile", "seimbang");
        final Games.Profile kompetisi = Games.profileById("kompetisi");
        long endMs = System.currentTimeMillis() + selectedTournamentDurMin * 60_000L;
        prefs.edit()
            .putBoolean(GameStats.Tournament.PREF_ACTIVE, true)
            .putLong(GameStats.Tournament.PREF_END_MS, endMs)
            .putString(GameStats.Tournament.PREF_PREV_PROFILE, prevProfile)
            .putString("active_profile", kompetisi.id)
            .putInt("gm_target_bright", kompetisi.brightness)
            .apply();
        log("Mode Turnamen dimulai (" + selectedTournamentDurMin + " mnt): profil Kompetisi + Game Mode, pengaturan terkunci.");
        applyProfile(kompetisi, Games.LIST[selectedFpsGameIdx].pkg, false, new Runnable() {
            @Override public void run() {
                enableGameMode();
                tournamentBusy = false;
                refreshTournamentUi();
                refreshProfileUi();
                toast("Mode Turnamen aktif sampai " + GameStats.Tournament.formatRemaining(
                    prefs.getLong(GameStats.Tournament.PREF_END_MS, 0), System.currentTimeMillis()) + " lagi");
            }
        });
    }

    private void endTournament(boolean auto) {
        endTournament(auto, true, null);
    }

    private void endTournament(boolean auto, final boolean chainDisableGm, final Runnable onDone) {
        if (!prefs.getBoolean(GameStats.Tournament.PREF_ACTIVE, false)) {
            if (onDone != null) onDone.run();
            return;
        }
        final Games.Profile prev = resolveProfile(
            prefs.getString(GameStats.Tournament.PREF_PREV_PROFILE, "seimbang"));
        prefs.edit()
            .putBoolean(GameStats.Tournament.PREF_ACTIVE, false)
            .putLong(GameStats.Tournament.PREF_END_MS, 0)
            .putString("active_profile", prev.id)
            .putInt("gm_target_bright", prev.brightness)
            .apply();
        log((auto ? "[OK] Mode Turnamen selesai (waktu habis)" : "[OK] Mode Turnamen diakhiri manual")
            + ", profil dikembalikan ke " + prev.label + ".");
        applyProfile(prev, Games.LIST[selectedFpsGameIdx].pkg, false, new Runnable() {
            @Override public void run() {
                if (chainDisableGm) disableGameMode();
                refreshTournamentUi();
                refreshProfileUi();
                if (onDone != null) onDone.run();
            }
        });
    }

    private void checkTournamentLive() {
        if (tournamentBusy) return;
        if (!prefs.getBoolean(GameStats.Tournament.PREF_ACTIVE, false)) return;
        long endMs = prefs.getLong(GameStats.Tournament.PREF_END_MS, 0);
        if (endMs > 0 && System.currentTimeMillis() >= endMs) {
            endTournament(true);
        } else {
            refreshTournamentUi();
        }
    }

    private void refreshTournamentUi() {
        boolean active = isTournamentActive();
        long endMs = prefs.getLong(GameStats.Tournament.PREF_END_MS, 0);
        for (int i = 0; i < GameStats.Tournament.DURATION_OPTIONS_MIN.length; i++) {
            if (tournamentDurBtns[i] != null) {
                styleBtn(tournamentDurBtns[i],
                    GameStats.Tournament.DURATION_OPTIONS_MIN[i] == selectedTournamentDurMin ? BTN_GOLD : BTN_CHARCOAL);
            }
        }
        if (tournamentBtn != null) {
            tournamentBtn.setText(active ? "Akhiri Mode Turnamen" : "Mulai Mode Turnamen");
        }
        if (tournamentStatusView != null) {
            tournamentStatusView.setText("Mode Turnamen: " + (active ? "AKTIF" : "Nonaktif")
                + " • Durasi dipilih: " + selectedTournamentDurMin + " mnt");
        }
        if (tournamentCountdownView != null) {
            tournamentCountdownView.setText(active
                ? ("Sisa waktu: " + GameStats.Tournament.formatRemaining(endMs, System.currentTimeMillis()))
                : "");
        }
    }

    private void refreshDpiUi() {
        Games.Game g = Games.LIST[selectedDpiGameIdx];
        int dpi = GameStats.DpiPerGame.loadDpi(prefs, g.pkg);
        for (int i = 0; i < GameStats.DpiPerGame.DPI_OPTIONS.length; i++) {
            if (dpiOptionBtns[i] != null) {
                styleBtn(dpiOptionBtns[i],
                    GameStats.DpiPerGame.DPI_OPTIONS[i] == dpi ? BTN_GOLD : BTN_CHARCOAL);
            }
        }
        if (dpiStatusView != null) {
            dpiStatusView.setText(g.name + ": " + GameStats.DpiPerGame.formatDpiLabel(dpi)
                + (dpi > 0 ? " (berlaku saat dibuka lewat Main + Boost; pulih otomatis saat Stop Booster / game keluar)"
                    : " (pakai DPI asli HP)"));
        }
    }

    private void refreshMediaVolUi() {
        if (mediaVolStatusView == null || mediaVolSeek == null) return;
        Games.Game g = Games.LIST[selectedMediaVolGameIdx];
        int pct = GameStats.MediaVolume.loadPct(prefs, g.pkg);
        updatingMediaVolUi = true;
        mediaVolSeek.setProgress(pct == GameStats.MediaVolume.UNSET ? 50 : pct);
        updatingMediaVolUi = false;
        if (pct == GameStats.MediaVolume.UNSET) {
            mediaVolStatusView.setText(g.name + ": Tidak diatur (pakai volume HP saat ini)");
        } else {
            mediaVolStatusView.setText(g.name + ": " + pct + "% (berlaku saat dibuka lewat Main + Boost)");
        }
    }

    // Pemulihan darurat 5 langkah (No. 44) + Boost Sistem + Thermal + Pendingin tanpa menyentuh Sound Radar.
    private void runRestoreAll() {
        if (restoreAllBusy) return;
        restoreAllBusy = true;
        if (restoreAllBtn != null) {
            restoreAllBtn.setEnabled(false);
            restoreAllBtn.setText("Memulihkan...");
            styleBtn(restoreAllBtn, BTN_DISABLED);
        }
        log("Memulai Pulihkan Semua (5 langkah)...");
        final Runnable steps2to5 = new Runnable() {
            @Override public void run() {
                if (OverlayService.ipadWatchRunning) {
                    try { sendOverlayService(OverlayService.ACTION_IPAD_WATCH_STOP, false, null); }
                    catch (Exception ignored) {}
                }
                new Thread(new Runnable() {
                    @Override public void run() {
                        final List<String> lines = new ArrayList<String>();
                        try {
                            String dpiMsg = OverlayService.restoreDpiOverrideSync(MainActivity.this, "Pulihkan Semua");
                            lines.add(dpiMsg != null && !dpiMsg.isEmpty()
                                ? dpiMsg : "[OK] Pulihkan Semua (2/5): DPI sudah asli.");
                            IpadView.RestoreResult ipadRes = IpadView.restoreSync(MainActivity.this, "Pulihkan Semua", false);
                            lines.add(ipadRes.message != null && !ipadRes.message.isEmpty()
                                ? ipadRes.message : "[OK] Pulihkan Semua (3/5): Mode iPad View tidak aktif.");
                            lines.addAll(OverlayService.restoreGameModeSync(MainActivity.this));
                            String volMsg = OverlayService.restoreMediaVolumeSync(MainActivity.this, "Pulihkan Semua");
                            lines.add(volMsg != null && !volMsg.isEmpty()
                                ? volMsg : "[OK] Pulihkan Semua (5/5): volume media sudah dipulihkan.");
                        } finally {
                            uiHandler.post(new Runnable() {
                                @Override public void run() {
                                    if (activityDestroyed) return;
                                    getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
                                    for (String l : lines) log(l);
                                    log("[OK] Pulihkan Semua selesai.");
                                    restoreAllBusy = false;
                                    if (restoreAllBtn != null) {
                                        restoreAllBtn.setEnabled(true);
                                        restoreAllBtn.setText("Pulihkan Semua");
                                        styleBtn(restoreAllBtn, BTN_GOLD_OUTLINE);
                                    }
                                    refreshProfileUi();
                                    refreshGameModeUi();
                                    refreshTournamentUi();
                                    refreshDpiUi();
                                    refreshIpadViewUi();
                                    refreshMediaVolUi();
                                    refreshSystemBoostUi();
                                    refreshThermalOverrideUi();
                                    refreshAutoCoolerUi();
                                    refreshLastPlayedUi();
                                    toast("Semua pengaturan dipulihkan");
                                }
                            });
                        }
                    }
                }).start();
            }
        };
        if (prefs.getBoolean(GameStats.Tournament.PREF_ACTIVE, false)) {
            endTournament(false, false, steps2to5);
        } else {
            log("[OK] Pulihkan Semua (1/5): Mode Turnamen tidak aktif.");
            steps2to5.run();
        }
    }

    // v2.14.0 — Bagikan / impor profil kustom sebagai file teks (No. 107).
    private void exportCustomProfiles() {
        List<Games.Profile> customs = CustomProfiles.loadAll(prefs);
        if (customs.isEmpty()) {
            log("[INFO] Bagikan profil kustom: belum ada profil kustom untuk dibagikan.");
            toast("Belum ada profil kustom untuk dibagikan");
            return;
        }
        final String text = CustomProfiles.Share.formatExport(customs);
        new Thread(new Runnable() {
            @Override public void run() {
                java.io.OutputStream os = null;
                try {
                    String fileName = "lingxuan_profil_"
                        + new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(new Date())
                        + ".txt";
                    ContentValues values = new ContentValues();
                    values.put(MediaStore.MediaColumns.DISPLAY_NAME, fileName);
                    values.put(MediaStore.MediaColumns.MIME_TYPE, "text/plain");
                    values.put(MediaStore.MediaColumns.RELATIVE_PATH, "Download/GameBooster/Profiles");
                    final Uri uri = getContentResolver().insert(
                        MediaStore.Downloads.EXTERNAL_CONTENT_URI, values);
                    if (uri == null) throw new Exception("MediaStore insert gagal");
                    os = getContentResolver().openOutputStream(uri);
                    if (os == null) throw new Exception("Tidak bisa menulis file");
                    os.write(text.getBytes("UTF-8"));
                    os.close();
                    os = null;
                    uiHandler.post(new Runnable() {
                        @Override public void run() {
                            Intent share = new Intent(Intent.ACTION_SEND);
                            share.setType("text/plain");
                            share.putExtra(Intent.EXTRA_STREAM, uri);
                            share.putExtra(Intent.EXTRA_TEXT, text);
                            share.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                            startActivity(Intent.createChooser(share, "Bagikan Profil Kustom"));
                            log("[OK] Profil kustom dibagikan sebagai file teks (Download/GameBooster/Profiles).");
                        }
                    });
                } catch (final Exception e) {
                    uiHandler.post(new Runnable() {
                        @Override public void run() {
                            log("[GAGAL] Bagikan profil kustom: " + e.getMessage());
                            toast("Gagal membuat file profil");
                        }
                    });
                } finally {
                    if (os != null) {
                        try { os.close(); } catch (Exception ignored) {}
                    }
                }
            }
        }).start();
    }

    private void importCustomProfiles() {
        Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        i.addCategory(Intent.CATEGORY_OPENABLE);
        i.setType("text/*");
        try {
            startActivityForResult(i, REQ_IMPORT_PROFILE);
        } catch (Exception e) {
            log("[GAGAL] Buka pemilih file impor profil: " + e.getMessage());
            toast("Tidak bisa membuka pemilih file");
        }
    }

    private void importProfilesFromUri(Uri uri) {
        if (uri == null) return;
        InputStream is = null;
        try {
            is = getContentResolver().openInputStream(uri);
            if (is == null) {
                log("[GAGAL] Impor profil: tidak bisa membaca file yang dipilih.");
                toast("Tidak bisa membaca file");
                return;
            }
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            byte[] buf = new byte[4096];
            int read;
            int total = 0;
            while ((read = is.read(buf)) > 0) {
                total += read;
                if (total > CustomProfiles.Share.MAX_IMPORT_CHARS) break;
                baos.write(buf, 0, read);
            }
            String text = new String(baos.toByteArray(), "UTF-8");
            CustomProfiles.Share.ImportResult res = CustomProfiles.Share.parseImport(text);
            if (res.profiles.isEmpty()) {
                String why = res.errors.isEmpty() ? "tidak ada profil di dalam file" : res.errors.get(0);
                log("[GAGAL] Impor profil ditolak: " + why);
                toast("Impor ditolak: " + why);
                return;
            }
            int imported = 0;
            int skippedFull = 0;
            for (CustomProfiles.Share.ProfileData pd : res.profiles) {
                int freeSlot = -1;
                for (int s = 1; s <= CustomProfiles.Spec.MAX_SLOTS; s++) {
                    if (CustomProfiles.loadSlot(prefs, s) == null) { freeSlot = s; break; }
                }
                if (freeSlot < 0) {
                    skippedFull++;
                    continue;
                }
                if (CustomProfiles.saveSlot(prefs, freeSlot, pd.name, pd.hz, pd.brightness)) {
                    imported++;
                    log("[OK] Profil kustom diimpor ke slot " + freeSlot + ": " + pd.name
                        + " (" + pd.hz + "Hz, kecerahan " + pd.brightness + ").");
                }
            }
            if (skippedFull > 0) {
                log("[INFO] Impor profil: " + skippedFull + " profil dilewati karena kedua slot penuh — hapus satu profil dulu.");
                toast("Slot profil penuh — hapus satu profil dulu");
            }
            for (String err : res.errors) {
                log("[INFO] Impor profil: " + err);
            }
            rebuildCustomProfilesUi(prefs.getString("active_profile", "seimbang"));
            refreshProfileUi();
            if (imported > 0) {
                toast(imported + " profil kustom diimpor");
            }
        } catch (Exception e) {
            log("[GAGAL] Impor profil: " + e.getMessage());
            toast("Gagal mengimpor profil");
        } finally {
            if (is != null) {
                try { is.close(); } catch (Exception ignored) {}
            }
        }
    }

    private void shareSessionStats() {
        String last = prefs.getString(GameStats.PREF_LAST_SESSION_SUMMARY, "");
        List<String> totals = new ArrayList<String>();
        long totalMin = 0;
        int totalSessions = 0;
        List<long[]> ranked = new ArrayList<long[]>();
        for (int i = 0; i < Games.LIST.length; i++) {
            Games.Game g = Games.LIST[i];
            long m = prefs.getLong(GameStats.statsMinutesKey(g.pkg), 0);
            int s = prefs.getInt(GameStats.statsSessionsKey(g.pkg), 0);
            if (m > 0 || s > 0) ranked.add(new long[] { m, i });
        }
        Collections.sort(ranked, new Comparator<long[]>() {
            @Override public int compare(long[] a, long[] b) { return Long.compare(b[0], a[0]); }
        });
        for (long[] r : ranked) {
            Games.Game g = Games.LIST[(int) r[1]];
            long m = r[0];
            int s = prefs.getInt(GameStats.statsSessionsKey(g.pkg), 0);
            totals.add(GameStats.formatTotalsLine(g.name, m, s));
            totalMin += m;
            totalSessions += s;
        }
        final List<String> lines = GameStats.buildShareLines(last, totals, totalMin, totalSessions);
        // Gambar kartu statistik (Bitmap Canvas) — simpan via MediaStore lalu bagikan
        new Thread(new Runnable() {
            @Override public void run() {
                Bitmap bmp = null;
                java.io.OutputStream os = null;
                try {
                    final int W = 1080;
                    final int H = 1350;
                    bmp = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888);
                    Canvas cv = new Canvas(bmp);
                    cv.drawColor(0xFF111111);
                    Paint gold = new Paint();
                    gold.setColor(0xFFC6A46A);
                    gold.setAntiAlias(true);
                    gold.setTextSize(64f);
                    gold.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD));
                    Paint body = new Paint();
                    body.setColor(0xFFD6D3CE);
                    body.setAntiAlias(true);
                    body.setTextSize(40f);
                    Paint muted = new Paint();
                    muted.setColor(0xFF777777);
                    muted.setAntiAlias(true);
                    muted.setTextSize(36f);
                    int y = 140;
                    cv.drawText("LingXuan", 72, y, gold);
                    y += 90;
                    cv.drawText("Statistik Sesi", 72, y, gold);
                    y += 110;
                    for (String ln : lines) {
                        if (ln.isEmpty()) { y += 40; continue; }
                        if (ln.equals("LingXuan — Statistik Sesi")) continue;
                        Paint use = ln.endsWith(":") ? muted : body;
                        String draw = ln.length() > 52 ? ln.substring(0, 52) + "…" : ln;
                        cv.drawText(draw, 72, y, use);
                        y += 64;
                        if (y > H - 100) break;
                    }
                    cv.drawText("created by Tiiezhu", 72, H - 72, muted);
                    ContentValues values = new ContentValues();
                    values.put(MediaStore.MediaColumns.DISPLAY_NAME,
                        "lingxuan_stats_" + System.currentTimeMillis() + ".png");
                    values.put(MediaStore.MediaColumns.MIME_TYPE, "image/png");
                    values.put(MediaStore.MediaColumns.RELATIVE_PATH, "Pictures/GameBooster");
                    Uri uri = getContentResolver().insert(
                        MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values);
                    if (uri == null) throw new Exception("MediaStore insert gagal");
                    os = getContentResolver().openOutputStream(uri);
                    if (os == null) throw new Exception("Tidak bisa menulis gambar");
                    bmp.compress(Bitmap.CompressFormat.PNG, 100, os);
                    os.close();
                    os = null;
                    final Uri shareUri = uri;
                    uiHandler.post(new Runnable() {
                        @Override public void run() {
                            StringBuilder text = new StringBuilder();
                            for (String ln : lines) text.append(ln).append("\n");
                            Intent share = new Intent(Intent.ACTION_SEND);
                            share.setType("image/png");
                            share.putExtra(Intent.EXTRA_STREAM, shareUri);
                            share.putExtra(Intent.EXTRA_TEXT, text.toString());
                            share.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                            startActivity(Intent.createChooser(share, "Bagikan Statistik Sesi"));
                            log("[OK] Statistik sesi dibagikan sebagai gambar (Pictures/GameBooster).");
                        }
                    });
                } catch (final Exception e) {
                    uiHandler.post(new Runnable() {
                        @Override public void run() {
                            log("[GAGAL] Bagikan statistik sesi: " + e.getMessage());
                            toast("Gagal membuat gambar statistik");
                        }
                    });
                } finally {
                    if (os != null) {
                        try { os.close(); } catch (Exception ignored) {}
                    }
                    if (bmp != null) bmp.recycle();
                }
            }
        }).start();
    }

    private void refreshGameModeUi() {
        boolean active = prefs.getBoolean("gm_active", false);
        String syncStr;
        try {
            syncStr = ContentResolver.getMasterSyncAutomatically() ? "Aktif" : "Nonaktif";
        } catch (Exception e) {
            syncStr = "-";
        }
        boolean vendingBlocked = prefs.getBoolean("gm_saved_vending_op", false);
        int targetBright = CrosshairView.clamp(prefs.getInt("gm_target_bright", 255), MIN_BRIGHT, MAX_BRIGHT);

        if (gameModeStatus != null) {
            gameModeStatus.setText(
                "Game Mode: " + (active ? "Aktif" : "Nonaktif") + "\n" +
                "Sinkronisasi: " + syncStr + " | Play Store latar: " + (vendingBlocked ? "Dibatasi" : "Normal"));
            gameModeStatus.setTextColor(active ? C_GREEN : C_MUTED);
        }
        if (gmBrightLabel != null) gmBrightLabel.setText("Kecerahan Layar: " + targetBright + "/255");
        if (gmBrightSeek != null) gmBrightSeek.setProgress(targetBright - MIN_BRIGHT);
        updateBypassChargingLive(SysStats.readBattery(this));
        refreshChargingPerfUi();
        refreshSystemPowerSaveUi();
        refreshThermalOverrideUi();
        refreshAutoCoolerUi();
        refreshHomeStateUi();
    }

    /** Reuse simpan/kembalikan brightness & mode di OverlayService (dipakai slider, Game Mode, profil, dan panel samping). */
    private String applyBrightnessManual(int targetBright, boolean alsoDisableRotate) {
        return OverlayService.applyBrightnessManualSync(this, targetBright, alsoDisableRotate);
    }

    private void applyBlockUpdates(boolean block, List<String> lines) {
        if (block && !prefs.getBoolean(Automation.DataSaver.PREF_ENABLED, true)) {
            lines.add("[INFO] Penghemat Data nonaktif — sinkronisasi & data latar tidak diblokir saat Game Mode.");
            return;
        }
        if (block) {
            try {
                if (!prefs.getBoolean("gm_saved_sync", false)) {
                    boolean prevSync = ContentResolver.getMasterSyncAutomatically();
                    prefs.edit().putBoolean("gm_prev_sync", prevSync).putBoolean("gm_saved_sync", true).apply();
                }
                ContentResolver.setMasterSyncAutomatically(false);
                lines.add("[OK] Auto-sync dimatikan (setMasterSyncAutomatically(false)).");
            } catch (Exception e) {
                lines.add("[GAGAL] Matikan auto-sync: " + e.getMessage());
            }
            if (ShizukuHelper.isGranted()) {
                ShizukuHelper.Result rv = ShizukuHelper.exec(
                    "cmd appops set " + PLAY_STORE_PKG + " RUN_IN_BACKGROUND ignore", 4000);
                if (rv.ok) {
                    prefs.edit().putBoolean("gm_saved_vending_op", true).apply();
                    lines.add("[OK] Blokir update: appops " + PLAY_STORE_PKG + " RUN_IN_BACKGROUND ignore (" + rv.summary() + ")");
                } else {
                    lines.add("[GAGAL] appops Play Store via Shizuku: " + rv.summary());
                }
            } else {
                lines.add("[INFO] Blokir background Play Store (appops) butuh Shizuku; pakai tombol 'Buka Pengaturan Play Store' untuk matikan auto-update manual.");
            }
        } else {
            if (prefs.getBoolean("gm_saved_sync", false)) {
                try {
                    ContentResolver.setMasterSyncAutomatically(true);
                    lines.add("[OK] Auto-sync dikembalikan ke ON (true).");
                } catch (Exception e) {
                    lines.add("[GAGAL] Kembalikan auto-sync: " + e.getMessage());
                }
                prefs.edit().putBoolean("gm_saved_sync", false).apply();
            }
            if (prefs.getBoolean("gm_saved_vending_op", false)) {
                if (ShizukuHelper.isGranted()) {
                    ShizukuHelper.Result rv = ShizukuHelper.exec(
                        "cmd appops set " + PLAY_STORE_PKG + " RUN_IN_BACKGROUND allow", 4000);
                    if (rv.ok) {
                        lines.add("[OK] appops " + PLAY_STORE_PKG + " RUN_IN_BACKGROUND dikembalikan ke allow.");
                        prefs.edit().putBoolean("gm_saved_vending_op", false).apply();
                    } else {
                        lines.add("[GAGAL] Kembalikan appops Play Store: " + rv.summary());
                    }
                } else {
                    lines.add("[GAGAL] Tidak bisa kembalikan appops Play Store (Shizuku tidak aktif).");
                }
            }
        }
    }

    private void openPlayStoreSettings() {
        try {
            Intent launch = getPackageManager().getLaunchIntentForPackage(PLAY_STORE_PKG);
            if (launch != null) {
                launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                startActivity(launch);
                log("[OK] Membuka Play Store — ketuk foto profil > Setelan > Preferensi jaringan > Update otomatis aplikasi > Jangan update otomatis.");
                return;
            }
        } catch (Exception ignored) {}
        try {
            Intent details = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                Uri.parse("package:" + PLAY_STORE_PKG));
            startActivity(details);
            log("[OK] Membuka info aplikasi Play Store.");
        } catch (Exception e) {
            log("[GAGAL] Tidak bisa buka Play Store: " + e.getMessage());
        }
    }

    private void enableGameMode() {
        final int targetBright = OverlayService.PanelSpec.resolveEffectiveBrightness(
            OverlayService.isBrightFullLocked(this), prefs.getInt("gm_target_bright", 255));
        String bRes = applyBrightnessManual(targetBright, true);
        log(bRes);
        if (!Settings.System.canWrite(this)) openWriteSettings();

        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        log("[OK] Game Mode: FLAG_KEEP_SCREEN_ON aktif.");
        prefs.edit().putBoolean("gm_active", true).apply();
        BoostTileService.requestListeningState(this);
        refreshGameModeUi();

        new Thread(new Runnable() {
            @Override public void run() {
                final List<String> lines = new ArrayList<String>();
                applyBlockUpdates(true, lines);
                lines.addAll(Automation.ThermalOverride.applyIfEnabledSync(MainActivity.this));
                uiHandler.post(new Runnable() {
                    @Override public void run() {
                        for (String l : lines) log(l);
                        refreshGameModeUi();
                    }
                });
            }
        }).start();
    }

    private void enableGameModeForBoost(final Games.Profile prof, final Runnable onDone) {
        log("Langkah 3/5 (Game Mode): brightness 255/255 + auto-rotate OFF + keep screen on...");
        OverlayService.setBrightFullLock(this, true);
        log(applyBrightnessManual(255, true));
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        log("[OK] Game Mode: FLAG_KEEP_SCREEN_ON aktif.");
        prefs.edit().putBoolean("gm_active", true).apply();
        BoostTileService.requestListeningState(this);
        refreshGameModeUi();
        if (Automation.ThermalOverride.isEnabled(this)) {
            new Thread(new Runnable() {
                @Override public void run() {
                    final List<String> lines = Automation.ThermalOverride.applyIfEnabledSync(MainActivity.this);
                    uiHandler.post(new Runnable() {
                        @Override public void run() {
                            for (String l : lines) log(l);
                            refreshThermalOverrideUi();
                        }
                    });
                }
            }).start();
        }
        if (onDone != null) onDone.run();
    }

    private void disableGameMode() {
        OverlayService.setBrightFullLock(this, false);
        getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        new Thread(new Runnable() {
            @Override public void run() {
                final List<String> lines = OverlayService.restoreGameModeSync(MainActivity.this);
                uiHandler.post(new Runnable() {
                    @Override public void run() {
                        for (String l : lines) log(l);
                        log("[OK] FLAG_KEEP_SCREEN_ON dilepas.");
                        refreshGameModeUi();
                        refreshLastPlayedUi();
                    }
                });
            }
        }).start();
    }

    // ==================== 5. FLOATING OVERLAY & 6. CROSSHAIR ====================

    private boolean ensureOverlayPermission(String featureName) {
        if (Build.VERSION.SDK_INT >= 23 && !Settings.canDrawOverlays(this)) {
            log("[GAGAL] " + featureName + " butuh izin 'Tampilkan di atas aplikasi lain' — membuka pengaturan...");
            try {
                Intent i = new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:" + getPackageName()));
                startActivity(i);
            } catch (Exception e) {
                log("[GAGAL] Buka pengaturan overlay: " + e.getMessage());
            }
            return false;
        }
        if (Build.VERSION.SDK_INT >= 33
            && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[] { Manifest.permission.POST_NOTIFICATIONS }, REQ_NOTIF);
        }
        return true;
    }

    private void sendOverlayService(String action, boolean startForegroundIfNeeded, Boolean editModeExtra) {
        Intent svc = new Intent(this, OverlayService.class);
        svc.setAction(action);
        if (editModeExtra != null) svc.putExtra(OverlayService.EXTRA_EDIT_MODE, editModeExtra.booleanValue());
        if (startForegroundIfNeeded && Build.VERSION.SDK_INT >= 26) {
            startForegroundService(svc);
        } else {
            startService(svc);
        }
    }

    private void refreshOverlayUi() {
        boolean hudOn = OverlayService.hudRunning;
        boolean asstOn = OverlayService.assistantRunning;
        if (overlayStatus != null) {
            overlayStatus.setText(
                "Asisten Game (Tab Tepi): " + (asstOn ? "Aktif (tab GB di tepi kanan)" : "Nonaktif") + "\n" +
                "HUD FPS Bubble: " + (hudOn ? "Aktif (geser bubble di layar)" : "Nonaktif"));
            overlayStatus.setTextColor((hudOn || asstOn) ? C_GREEN : C_MUTED);
        }
        if (overlayBtn != null) {
            overlayBtn.setText(hudOn ? "Tutup HUD FPS Bubble" : "Buka Floating Overlay");
            styleBtn(overlayBtn, hudOn ? BTN_DANGER : BTN_GOLD_OUTLINE);
        }
        String asstLabel = asstOn
            ? OverlayService.PanelSpec.BTN_HOME_ASSISTANT_OFF
            : OverlayService.PanelSpec.BTN_HOME_ASSISTANT_ON;
        if (homeAssistantBtn != null) {
            homeAssistantBtn.setText(asstLabel);
            styleBtn(homeAssistantBtn, asstOn ? BTN_DANGER : BTN_GOLD_OUTLINE);
        }
        if (assistantBtn != null) {
            assistantBtn.setText(asstLabel);
            styleBtn(assistantBtn, asstOn ? BTN_DANGER : BTN_GOLD);
        }
        refreshAutoBoostUi();
    }

    // ==================== MODE VIEW + SOUND RADAR ====================

    private void setViewModePreset(String presetId) {
        String norm = ViewModeOverlayView.Spec.normalizePreset(presetId);
        prefs.edit().putString(ViewModeOverlayView.Spec.PREF_PRESET, norm).apply();
        if (OverlayService.viewModeRunning) {
            try { sendOverlayService(OverlayService.ACTION_VIEW_MODE_UPDATE, false, null); }
            catch (Exception ignored) {}
        }
        log("[OK] Preset Mode View diset ke " + ViewModeOverlayView.Spec.presetLabel(norm) + ".");
        refreshViewModeUi();
    }

    private void toggleViewMode() {
        if (OverlayService.viewModeRunning) {
            prefs.edit().putBoolean(ViewModeOverlayView.Spec.PREF_ENABLED, false).apply();
            try { sendOverlayService(OverlayService.ACTION_VIEW_MODE_OFF, false, null); }
            catch (Exception e) { log("[GAGAL] Hentikan Mode View: " + e.getMessage()); }
            log("[OK] Mode View dimatikan.");
            uiHandler.postDelayed(new Runnable() {
                @Override public void run() {
                    if (!activityDestroyed) refreshViewModeUi();
                }
            }, 150);
            return;
        }
        if (!ensureOverlayPermission("Mode View")) return;
        prefs.edit().putBoolean(ViewModeOverlayView.Spec.PREF_ENABLED, true).apply();
        try {
            sendOverlayService(OverlayService.ACTION_VIEW_MODE_ON, true, null);
            String preset = ViewModeOverlayView.Spec.normalizePreset(
                prefs.getString(ViewModeOverlayView.Spec.PREF_PRESET, ViewModeOverlayView.Spec.PRESET_JELAS));
            int intensity = ViewModeOverlayView.Spec.clampIntensity(
                prefs.getInt(ViewModeOverlayView.Spec.PREF_INTENSITY, ViewModeOverlayView.Spec.DEFAULT_INTENSITY));
            log("[OK] Mode View dinyalakan (" + ViewModeOverlayView.Spec.presetLabel(preset) + ", " + intensity + "%).");
        } catch (Exception e) {
            log("[GAGAL] Mulai Mode View: " + e.getMessage());
            toast("Gagal mulai Mode View");
        }
        uiHandler.postDelayed(new Runnable() {
            @Override public void run() {
                if (!activityDestroyed) refreshViewModeUi();
            }
        }, 150);
    }

    private void refreshViewModeUi() {
        if (prefs == null) return;
        boolean active = OverlayService.viewModeRunning;
        String preset = ViewModeOverlayView.Spec.normalizePreset(
            prefs.getString(ViewModeOverlayView.Spec.PREF_PRESET, ViewModeOverlayView.Spec.PRESET_JELAS));
        int intensity = ViewModeOverlayView.Spec.clampIntensity(
            prefs.getInt(ViewModeOverlayView.Spec.PREF_INTENSITY, ViewModeOverlayView.Spec.DEFAULT_INTENSITY));
        for (int i = 0; i < viewModePresetBtns.length; i++) {
            if (viewModePresetBtns[i] == null) continue;
            boolean sel = ViewModeOverlayView.Spec.PRESET_IDS[i].equals(preset);
            styleBtn(viewModePresetBtns[i], sel ? BTN_GOLD : BTN_CHARCOAL);
        }
        if (viewModeIntensityLabel != null) {
            viewModeIntensityLabel.setText("Intensitas filter: " + intensity + "%");
        }
        if (viewModeIntensitySeek != null && !viewModeIntensitySeek.isPressed()) {
            if (viewModeIntensitySeek.getProgress() != intensity) {
                viewModeIntensitySeek.setProgress(intensity);
            }
        }
        if (viewModeToggleBtn != null) {
            viewModeToggleBtn.setText(active ? ViewModeOverlayView.Spec.BTN_STOP : ViewModeOverlayView.Spec.BTN_START);
            styleBtn(viewModeToggleBtn, active ? BTN_DANGER : BTN_GOLD);
        }
        if (viewModeStatus != null) {
            viewModeStatus.setText(ViewModeOverlayView.Spec.formatStatus(active, preset, intensity));
            viewModeStatus.setTextColor(active ? C_GREEN : C_MUTED);
        }
    }

    private void refreshThermalOverrideUi() {
        if (prefs == null) return;
        boolean enabled = prefs.getBoolean(Automation.ThermalOverride.PREF_ENABLED, false);
        boolean active = Automation.ThermalOverride.isActive(this);
        boolean shOk = ShizukuHelper.isGranted();
        String lastSum = prefs.getString(Automation.ThermalOverride.PREF_LAST_SUMMARY, "");
        if (swThermalOverride != null) {
            updatingThermalOverrideUi = true;
            swThermalOverride.setChecked(enabled);
            updatingThermalOverrideUi = false;
        }
        if (thermalOverrideStatusView != null) {
            thermalOverrideStatusView.setText(
                Automation.ThermalOverride.formatStatus(enabled, shOk, active, lastSum));
            thermalOverrideStatusView.setTextColor(active ? C_GOLD_GLOW : (shOk ? C_TEXT : C_MUTED));
        }
    }

    private void refreshAutoCoolerUi() {
        if (prefs == null) return;
        boolean enabled = prefs.getBoolean(Automation.AutoCooler.PREF_ENABLED, true);
        int thr = Automation.AutoCooler.clampThreshold(
            prefs.getInt(Automation.AutoCooler.PREF_THRESHOLD_C, Automation.AutoCooler.DEFAULT_THRESHOLD_C));
        int stage = prefs.getInt(Automation.AutoCooler.PREF_ACTIVE_STAGE, Automation.AutoCooler.STAGE_OFF);
        SysStats.BatteryInfo bat = SysStats.readBattery(this);
        float temp = (prefs.getBoolean("gm_active", false) && bat != null) ? bat.tempC : frozenTempC;
        if (swAutoCooler != null) {
            updatingAutoCoolerUi = true;
            swAutoCooler.setChecked(enabled);
            updatingAutoCoolerUi = false;
        }
        for (int i = 0; i < autoCoolerThrBtns.length; i++) {
            if (autoCoolerThrBtns[i] == null) continue;
            boolean sel = Automation.AutoCooler.THRESHOLD_OPTIONS[i] == thr;
            styleBtn(autoCoolerThrBtns[i], sel ? BTN_GOLD : BTN_CHARCOAL);
        }
        if (autoCoolerStatusView != null) {
            autoCoolerStatusView.setText(Automation.AutoCooler.formatStatus(enabled, thr, stage, temp));
            autoCoolerStatusView.setTextColor(stage >= Automation.AutoCooler.STAGE_3 ? C_RED
                : (stage > 0 ? C_GOLD_GLOW : C_TEXT));
        }
    }

    private void refreshBloatFreezeUi() {
        if (prefs == null || bloatFreezeListBox == null) return;
        boolean shOk = ShizukuHelper.isGranted();
        Set<String> frozen = Automation.BloatwareFreeze.loadFrozen(prefs);
        List<Automation.BloatwareFreeze.Item> installed = Automation.BloatwareFreeze.scanInstalledCurated(this);
        if (bloatFreezeStatusView != null) {
            if (!shOk) {
                bloatFreezeStatusView.setText(
                    "Shizuku belum aktif (tombol dinonaktifkan). Terdeteksi " + installed.size()
                    + " aplikasi bawaan kurasi, " + frozen.size() + " tercatat dibekukan.");
                bloatFreezeStatusView.setTextColor(C_MUTED);
            } else {
                bloatFreezeStatusView.setText(
                    "Shizuku siap. Terdeteksi " + installed.size() + " aplikasi bawaan kurasi, "
                    + frozen.size() + " dibekukan.");
                bloatFreezeStatusView.setTextColor(C_GREEN);
            }
        }
        if (bloatUnfreezeAllBtn != null) {
            boolean canUnfreeze = shOk && !frozen.isEmpty() && !bloatFreezeBusy;
            bloatUnfreezeAllBtn.setEnabled(canUnfreeze);
            styleBtn(bloatUnfreezeAllBtn, canUnfreeze ? BTN_GOLD_OUTLINE : BTN_DISABLED);
        }
        bloatFreezeListBox.removeAllViews();
        if (installed.isEmpty()) {
            addText(bloatFreezeListBox,
                "Tidak ada aplikasi bawaan dari daftar kurasi aman yang terpasang di HP ini.",
                C_MUTED, ThemeSpec.TEXT_SMALL_SP, false);
            return;
        }
        for (final Automation.BloatwareFreeze.Item item : installed) {
            final boolean isFrozen = frozen.contains(item.pkg);
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setMinimumHeight(dp(ThemeSpec.TOUCH_TARGET_MIN_DP));
            row.setPadding(dp(10), dp(8), dp(8), dp(8));
            GradientDrawable rBg = new GradientDrawable();
            rBg.setColor(ThemeSpec.SUB_ROW);
            rBg.setCornerRadius(dp(ThemeSpec.CORNER_BTN_DP));
            rBg.setStroke(Math.max(1, dp(1)), isFrozen ? C_GOLD : ThemeSpec.HAIRLINE);
            row.setBackground(rBg);
            LinearLayout.LayoutParams rLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            rLp.setMargins(0, 0, 0, dp(ThemeSpec.SPACE_ITEM_DP));
            row.setLayoutParams(rLp);

            LinearLayout txtCol = new LinearLayout(this);
            txtCol.setOrientation(LinearLayout.VERTICAL);
            txtCol.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            TextView tvTitle = new TextView(this);
            tvTitle.setText(item.label + (isFrozen ? " [Dibekukan]" : ""));
            tvTitle.setTextSize(ThemeSpec.TEXT_BODY_SP);
            tvTitle.setTextColor(isFrozen ? C_GOLD_GLOW : C_TEXT);
            txtCol.addView(tvTitle);
            TextView tvPkg = new TextView(this);
            tvPkg.setText(item.pkg + " · " + item.category);
            tvPkg.setTextSize(ThemeSpec.TEXT_SMALL_SP);
            tvPkg.setTextColor(C_MUTED);
            txtCol.addView(tvPkg);
            row.addView(txtCol);

            Button actBtn = new Button(this);
            actBtn.setText(isFrozen ? "Cairkan" : "Bekukan");
            actBtn.setAllCaps(false);
            actBtn.setTextSize(ThemeSpec.TEXT_SMALL_SP);
            actBtn.setMinHeight(dp(ThemeSpec.TOUCH_TARGET_MIN_DP));
            actBtn.setMinimumHeight(dp(ThemeSpec.TOUCH_TARGET_MIN_DP));
            actBtn.setPadding(dp(12), dp(8), dp(12), dp(8));
            actBtn.setEnabled(shOk && !bloatFreezeBusy);
            styleBtn(actBtn, !shOk || bloatFreezeBusy ? BTN_DISABLED : (isFrozen ? BTN_GOLD_OUTLINE : BTN_CHARCOAL));
            attachPressFeedback(actBtn);
            actBtn.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    toggleBloatFreezePkg(item.pkg, !isFrozen);
                }
            });
            row.addView(actBtn);
            bloatFreezeListBox.addView(row);
        }
    }

    private void toggleBloatFreezePkg(final String pkg, final boolean freeze) {
        if (bloatFreezeBusy) return;
        bloatFreezeBusy = true;
        refreshBloatFreezeUi();
        new Thread(new Runnable() {
            @Override public void run() {
                try {
                    final String res = freeze
                        ? Automation.BloatwareFreeze.suspendSync(MainActivity.this, pkg)
                        : Automation.BloatwareFreeze.unsuspendSync(MainActivity.this, pkg);
                    uiHandler.post(new Runnable() {
                        @Override public void run() {
                            if (activityDestroyed) return;
                            log(res);
                            toast(res.startsWith("[OK]")
                                ? (freeze ? "Aplikasi dibekukan" : "Aplikasi dicairkan")
                                : res);
                        }
                    });
                } finally {
                    bloatFreezeBusy = false;
                    uiHandler.post(new Runnable() {
                        @Override public void run() {
                            if (!activityDestroyed) refreshBloatFreezeUi();
                        }
                    });
                }
            }
        }).start();
    }

    private void runBloatUnfreezeAll() {
        if (bloatFreezeBusy) return;
        bloatFreezeBusy = true;
        refreshBloatFreezeUi();
        new Thread(new Runnable() {
            @Override public void run() {
                try {
                    final List<String> lines = Automation.BloatwareFreeze.unsuspendAllSync(MainActivity.this);
                    uiHandler.post(new Runnable() {
                        @Override public void run() {
                            if (activityDestroyed) return;
                            for (String l : lines) log(l);
                            toast("Proses cairkan semua selesai");
                        }
                    });
                } finally {
                    bloatFreezeBusy = false;
                    uiHandler.post(new Runnable() {
                        @Override public void run() {
                            if (!activityDestroyed) refreshBloatFreezeUi();
                        }
                    });
                }
            }
        }).start();
    }

    private void refreshSoundRadarUi() {
        boolean active = OverlayService.soundRadarRunning;
        String calStatus = prefs.getString(SoundRadarEngine.Calibration.PREF_LAST_STATUS, "");
        float calRec = prefs.getFloat(SoundRadarEngine.Calibration.PREF_LAST_REC_SENS, -1f);
        long calTime = prefs.getLong(SoundRadarEngine.Calibration.PREF_LAST_TIME_MS, 0L);
        float sens = SoundRadarEngine.Calibration.resolveEffectiveSensitivity(
            prefs.contains(SoundRadarEngine.Spec.PREF_SENSITIVITY),
            prefs.getFloat(SoundRadarEngine.Spec.PREF_SENSITIVITY, SoundRadarEngine.Spec.DEFAULT_SENSITIVITY),
            calStatus, calRec);
        if (soundRadarSensLabel != null) {
            soundRadarSensLabel.setText(String.format(Locale.US, "Sensitivitas Langkah: %d%%", Math.round(sens * 100f)));
        }
        if (soundRadarSensSeek != null && !soundRadarSensSeek.isPressed()) {
            int wantProg = SoundRadarEngine.Spec.sensitivityToProgress(sens);
            if (soundRadarSensSeek.getProgress() != wantProg) {
                soundRadarSensSeek.setProgress(wantProg);
            }
        }
        if (soundRadarCalibRecView != null) {
            soundRadarCalibRecView.setText(
                SoundRadarEngine.Calibration.formatCardRecommendation(calStatus, calRec, calTime));
            soundRadarCalibRecView.setTextColor(
                SoundRadarEngine.Calibration.STATUS_SILENT.equals(calStatus) ? C_RED : C_MUTED);
        }
        if (soundRadarBtn != null) {
            soundRadarBtn.setText(active ? SoundRadarEngine.Spec.BTN_STOP : SoundRadarEngine.Spec.BTN_START);
            styleBtn(soundRadarBtn, active ? BTN_DANGER : BTN_GOLD);
        }
        if (toolsRadarView != null) {
            toolsRadarView.updateState(active, OverlayService.soundRadarDir, OverlayService.soundRadarDistance,
                OverlayService.soundRadarIntensity,
                OverlayService.soundRadarLeft, OverlayService.soundRadarCenter, OverlayService.soundRadarRight);
        }
        int livePct = active ? Math.max(0, Math.min(100, Math.round(OverlayService.soundRadarLiveLevel * 100f))) : 0;
        if (soundRadarMeterBar != null) {
            soundRadarMeterBar.setProgress(livePct);
        }
        if (soundRadarMeterLabel != null) {
            String suffix = !active ? " (nonaktif)"
                : (OverlayService.soundRadarBroadbandRejected ? " (tembakan/ledakan ditolak)"
                : (OverlayService.soundRadarSustainedSuppressed ? " (suara stabil ditahan)" : ""));
            soundRadarMeterLabel.setText("Level audio live: " + livePct + "%" + suffix);
            soundRadarMeterLabel.setTextColor(active ? C_TEXT : C_MUTED);
        }
        if (soundRadarStepLogView != null) {
            List<String> evs = OverlayService.soundRadarStepLog.snapshot();
            if (evs.isEmpty()) {
                soundRadarStepLogView.setText("Belum ada langkah terdeteksi di sesi ini");
                soundRadarStepLogView.setTextColor(C_MUTED);
            } else {
                StringBuilder sb = new StringBuilder();
                for (int i = 0; i < evs.size(); i++) {
                    if (i > 0) sb.append('\n');
                    sb.append(evs.get(i));
                }
                soundRadarStepLogView.setText(sb.toString());
                soundRadarStepLogView.setTextColor(C_GOLD_GLOW);
            }
        }
        if (soundRadarStatus != null) {
            if (active) {
                int pct = Math.round(OverlayService.soundRadarIntensity * 100f);
                String dirStr = SoundRadarEngine.Spec.directionLabel(OverlayService.soundRadarDir);
                String distStr = SoundRadarEngine.Spec.distanceLabel(OverlayService.soundRadarDistance);
                String srStr = OverlayService.soundRadarSampleRate > 0
                    ? (OverlayService.soundRadarSampleRate + " Hz stereo") : "stereo";
                String srcStr = OverlayService.soundRadarReusedProjection
                    ? "reuse sesi MediaProjection" : "sesi MediaProjection mandiri";
                soundRadarStatus.setText(
                    "Status: Aktif (" + srStr + " · " + srcStr + ")\n" +
                    "Arah Live: " + dirStr + " (" + pct + "%) | Perkiraan jarak: " + distStr);
                soundRadarStatus.setTextColor(C_GREEN);
            } else {
                String errLine = (OverlayService.soundRadarLastError != null && !OverlayService.soundRadarLastError.isEmpty())
                    ? ("\nTerakhir gagal: " + OverlayService.soundRadarLastError) : "";
                soundRadarStatus.setText(
                    "Status: Nonaktif\n" +
                    "Overlay radar berhenti otomatis saat app ditutup." + errLine);
                soundRadarStatus.setTextColor(errLine.isEmpty() ? C_MUTED : C_RED);
            }
        }
    }

    private void startSoundRadarService(int resCode, Intent mpData) {
        if (AppGuard.isLockedFeatureBlocked()) {
            log("[DITOLAK] Sound Radar: " + AppGuard.Spec.MSG_BLOCKED);
            toast(AppGuard.Spec.MSG_BLOCKED);
            return;
        }
        float sens = SoundRadarEngine.Calibration.resolveEffectiveSensitivity(
            prefs.contains(SoundRadarEngine.Spec.PREF_SENSITIVITY),
            prefs.getFloat(SoundRadarEngine.Spec.PREF_SENSITIVITY, SoundRadarEngine.Spec.DEFAULT_SENSITIVITY),
            prefs.getString(SoundRadarEngine.Calibration.PREF_LAST_STATUS, ""),
            prefs.getFloat(SoundRadarEngine.Calibration.PREF_LAST_REC_SENS, -1f));
        Intent svc = new Intent(this, OverlayService.class);
        svc.setAction(OverlayService.ACTION_SOUND_RADAR_ON);
        if (mpData != null) {
            svc.putExtra(OverlayService.EXTRA_PROJECTION_CODE, resCode);
            svc.putExtra(OverlayService.EXTRA_PROJECTION_DATA, mpData);
        }
        svc.putExtra(OverlayService.EXTRA_RADAR_SENSITIVITY, sens);
        try {
            if (Build.VERSION.SDK_INT >= 26) startForegroundService(svc);
            else startService(svc);
            log(mpData == null
                ? "[OK] Reuse sesi MediaProjection aktif, menyalakan Sound Radar..."
                : "[OK] Izin MediaProjection diberikan, menyalakan Sound Radar...");
        } catch (Exception e) {
            log("[GAGAL] Mulai layanan Sound Radar: " + e.getMessage());
            toast("Gagal mulai Sound Radar");
        }
        uiHandler.postDelayed(new Runnable() {
            @Override public void run() {
                if (activityDestroyed) return;
                drainOverlayLogs();
                refreshSoundRadarUi();
            }
        }, 400);
    }

    private void toggleSoundRadar() {
        if (OverlayService.soundRadarRunning) {
            try { sendOverlayService(OverlayService.ACTION_SOUND_RADAR_OFF, false, null); }
            catch (Exception e) { log("[GAGAL] Hentikan Sound Radar: " + e.getMessage()); }
            log("[OK] Sound Radar dimatikan.");
            uiHandler.postDelayed(new Runnable() {
                @Override public void run() {
                    if (!activityDestroyed) refreshSoundRadarUi();
                }
            }, 150);
            return;
        }
        if (AppGuard.isLockedFeatureBlocked()) {
            log("[DITOLAK] Sound Radar: " + AppGuard.Spec.MSG_BLOCKED);
            toast(AppGuard.Spec.MSG_BLOCKED);
            return;
        }
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
            log("[GAGAL] Sound Radar membutuhkan Android 10 (API 29) ke atas untuk AudioPlaybackCapture.");
            toast("Sound Radar butuh Android 10 ke atas");
            return;
        }
        if (!ensureOverlayPermission("Sound Radar")) return;
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            log("Meminta izin RECORD_AUDIO (diwajibkan Android untuk AudioPlaybackCapture internal, tanpa mikrofon)...");
            requestPermissions(new String[] { Manifest.permission.RECORD_AUDIO }, REQ_AUDIO_RADAR);
            return;
        }
        launchSoundRadarAfterAudioPerm();
    }

    private void launchSoundRadarAfterAudioPerm() {
        if (AppGuard.isLockedFeatureBlocked()) {
            log("[DITOLAK] Sound Radar: " + AppGuard.Spec.MSG_BLOCKED);
            toast(AppGuard.Spec.MSG_BLOCKED);
            return;
        }
        if (OverlayService.hasActiveMediaProjection) {
            startSoundRadarService(0, null);
            return;
        }
        MediaProjectionManager mpm = (MediaProjectionManager) getSystemService(Context.MEDIA_PROJECTION_SERVICE);
        if (mpm == null) {
            log("[GAGAL] MediaProjectionManager tidak tersedia di perangkat ini.");
            toast("MediaProjection tidak tersedia");
            return;
        }
        try {
            pendingProjectionTarget = PROJ_TARGET_RADAR;
            log("Meminta izin MediaProjection untuk Sound Radar (AudioPlaybackCapture)...");
            startActivityForResult(mpm.createScreenCaptureIntent(), REQ_MEDIA_PROJECTION);
        } catch (Exception e) {
            pendingProjectionTarget = PROJ_TARGET_NONE;
            log("[GAGAL] Buka dialog izin MediaProjection: " + e.getMessage());
            toast("Gagal buka dialog izin layar");
        }
    }

    private void toggleAssistant() {
        if (OverlayService.assistantRunning) {
            try { sendOverlayService(OverlayService.ACTION_ASSISTANT_OFF, false, null); }
            catch (Exception e) { log("[GAGAL] Matikan Asisten Game: " + e.getMessage()); }
            log("[OK] Asisten Game (tab tepi & panel samping) dimatikan.");
            uiHandler.postDelayed(new Runnable() {
                @Override public void run() { refreshOverlayUi(); }
            }, 150);
            return;
        }
        if (!ensureOverlayPermission("Asisten Game")) return;
        try {
            OverlayService.setBrightFullLock(this, true);
            log(applyBrightnessManual(255, false));
            if (Build.VERSION.SDK_INT >= 23 && !Settings.System.canWrite(this)) {
                openWriteSettings();
            }
            refreshGameModeUi();
            sendOverlayService(OverlayService.ACTION_ASSISTANT_ON, true, null);
            log("[OK] Asisten Game diaktifkan — tab tepi 'GB' muncul di tepi kanan layar (ketuk/geser kiri untuk buka panel).");
            toast("Tab tepi Asisten Game aktif di tepi kanan");
            uiHandler.postDelayed(new Runnable() {
                @Override public void run() { refreshOverlayUi(); }
            }, 250);
        } catch (Exception e) {
            log("[GAGAL] Aktifkan Asisten Game: " + e.getMessage());
        }
    }

    private void toggleOverlay() {
        if (OverlayService.hudRunning) {
            try { sendOverlayService(OverlayService.ACTION_HUD_OFF, false, null); }
            catch (Exception e) { log("[GAGAL] Tutup Overlay: " + e.getMessage()); }
            log("[OK] Floating Overlay ditutup.");
            uiHandler.postDelayed(new Runnable() {
                @Override public void run() { refreshOverlayUi(); }
            }, 150);
            return;
        }
        if (!ensureOverlayPermission("Floating Overlay")) return;
        try {
            sendOverlayService(OverlayService.ACTION_HUD_ON, true, null);
            log("[OK] Floating Overlay dijalankan.");
            uiHandler.postDelayed(new Runnable() {
                @Override public void run() { refreshOverlayUi(); }
            }, 250);
        } catch (Exception e) {
            log("[GAGAL] Jalankan OverlayService: " + e.getMessage());
        }
    }

    private Button makeRowBtn(LinearLayout row, String label, float weight) {
        Button b = new Button(this);
        b.setText(Strings.t(label));
        b.setAllCaps(false);
        b.setTextSize(ThemeSpec.TEXT_SMALL_SP);
        b.setMinHeight(dp(ThemeSpec.TOUCH_TARGET_MIN_DP));
        b.setMinimumHeight(dp(ThemeSpec.TOUCH_TARGET_MIN_DP));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, weight);
        lp.setMargins(dp(4), 0, dp(4), dp(ThemeSpec.SPACE_ITEM_DP));
        b.setLayoutParams(lp);
        b.setPadding(dp(8), dp(8), dp(8), dp(8));
        attachPressFeedback(b);
        row.addView(b);
        return b;
    }

    private void addPresetBtn(LinearLayout row, final String label, final String presetId, int btnStyle) {
        Button b = makeRowBtn(row, label, 1f);
        styleBtn(b, btnStyle);
        b.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                animateToggleTransition(v);
                int[] p = CrosshairView.preset(presetId);
                prefs.edit()
                    .putInt(CrosshairView.KEY_SHAPE, p[0])
                    .putInt(CrosshairView.KEY_COLOR, p[1])
                    .putInt(CrosshairView.KEY_SIZE, p[2])
                    .putInt(CrosshairView.KEY_THICK, p[3])
                    .putInt(CrosshairView.KEY_ALPHA, p[4])
                    .apply();
                notifyCrosshairUpdate(OverlayService.crosshairEditMode);
                refreshCrosshairUi();
                log("[OK] Preset Crosshair diterapkan: " + label.replace('\n', ' '));
            }
        });
    }

    private SeekBar addSeekBar(LinearLayout parent, int max, final String prefKey, final int minVal) {
        SeekBar sb = new SeekBar(this);
        sb.setMax(max);
        sb.setMinimumHeight(dp(ThemeSpec.TOUCH_TARGET_MIN_DP));
        sb.setPadding(dp(8), dp(8), dp(8), dp(8));
        tintSeekBar(sb);
        sb.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                if (!fromUser) return;
                prefs.edit().putInt(prefKey, progress + minVal).apply();
                updateCrosshairSliderLabels();
                notifyCrosshairUpdate(OverlayService.crosshairEditMode);
            }
            @Override public void onStartTrackingTouch(SeekBar seekBar) {}
            @Override public void onStopTrackingTouch(SeekBar seekBar) {}
        });
        parent.addView(sb);
        return sb;
    }

    private void updateCrosshairSliderLabels() {
        int size = CrosshairView.clamp(prefs.getInt(CrosshairView.KEY_SIZE, CrosshairView.DEFAULT_SIZE_DP),
            CrosshairView.MIN_SIZE_DP, CrosshairView.MAX_SIZE_DP);
        int thick = CrosshairView.clamp(prefs.getInt(CrosshairView.KEY_THICK, CrosshairView.DEFAULT_THICK_DP),
            CrosshairView.MIN_THICK_DP, CrosshairView.MAX_THICK_DP);
        int alpha = CrosshairView.clamp(prefs.getInt(CrosshairView.KEY_ALPHA, CrosshairView.DEFAULT_ALPHA_PCT),
            CrosshairView.MIN_ALPHA_PCT, CrosshairView.MAX_ALPHA_PCT);
        chSizeLabel.setText("Ukuran: " + size + " dp (10–80 dp)");
        chThickLabel.setText("Ketebalan: " + thick + " dp (2–10 dp)");
        chAlphaLabel.setText("Transparansi: " + alpha + "% (30–100%)");
    }

    private void refreshCrosshairUi() {
        boolean on = OverlayService.crosshairRunning;
        boolean edit = on && OverlayService.crosshairEditMode;
        int ox = prefs.getInt(CrosshairView.KEY_OFFSET_X, 0);
        int oy = prefs.getInt(CrosshairView.KEY_OFFSET_Y, 0);
        crosshairStatus.setText("Status Crosshair: " +
            (on ? (edit ? "Aktif — mode atur posisi (geser di layar)" : "Aktif — terkunci (tembus sentuhan)")
                : "Nonaktif") +
            " | Offset: (" + ox + ", " + oy + ") px");
        crosshairStatus.setTextColor(on ? (edit ? C_GOLD : C_GREEN) : C_MUTED);
        crosshairBtn.setText(on ? "Sembunyikan Crosshair" : "Tampilkan Crosshair");
        styleBtn(crosshairBtn, on ? BTN_DANGER : BTN_GOLD_OUTLINE);

        crosshairEditBtn.setEnabled(on);
        crosshairEditBtn.setText(edit ? "Kunci Posisi" : "Atur Posisi (Geser)");
        styleBtn(crosshairEditBtn, !on ? BTN_DISABLED : (edit ? BTN_GOLD : BTN_GOLD_OUTLINE));

        int shape = CrosshairView.clampShape(prefs.getInt(CrosshairView.KEY_SHAPE, CrosshairView.SHAPE_CROSS));
        for (int i = 0; i < chShapeBtns.length; i++) {
            boolean sel = (i == shape);
            styleBtn(chShapeBtns[i], sel ? BTN_GOLD : BTN_CHARCOAL);
        }

        int colorIdx = CrosshairView.clampColorIdx(prefs.getInt(CrosshairView.KEY_COLOR, 1));
        for (int i = 0; i < chColorBtns.length; i++) {
            boolean sel = (i == colorIdx);
            styleBtn(chColorBtns[i], sel ? BTN_GOLD : BTN_CHARCOAL);
        }

        int size = CrosshairView.clamp(prefs.getInt(CrosshairView.KEY_SIZE, CrosshairView.DEFAULT_SIZE_DP),
            CrosshairView.MIN_SIZE_DP, CrosshairView.MAX_SIZE_DP);
        int thick = CrosshairView.clamp(prefs.getInt(CrosshairView.KEY_THICK, CrosshairView.DEFAULT_THICK_DP),
            CrosshairView.MIN_THICK_DP, CrosshairView.MAX_THICK_DP);
        int alpha = CrosshairView.clamp(prefs.getInt(CrosshairView.KEY_ALPHA, CrosshairView.DEFAULT_ALPHA_PCT),
            CrosshairView.MIN_ALPHA_PCT, CrosshairView.MAX_ALPHA_PCT);
        chSizeSeek.setProgress(size - CrosshairView.MIN_SIZE_DP);
        chThickSeek.setProgress(thick - CrosshairView.MIN_THICK_DP);
        chAlphaSeek.setProgress(alpha - CrosshairView.MIN_ALPHA_PCT);
        updateCrosshairSliderLabels();
    }

    private void notifyCrosshairUpdate(boolean editMode) {
        if (!OverlayService.crosshairRunning) return;
        try {
            sendOverlayService(OverlayService.ACTION_CROSSHAIR_UPDATE, false, Boolean.valueOf(editMode));
        } catch (Exception e) {
            log("[GAGAL] Update Crosshair: " + e.getMessage());
        }
    }

    private void toggleCrosshair() {
        if (OverlayService.crosshairRunning) {
            try { sendOverlayService(OverlayService.ACTION_CROSSHAIR_OFF, false, null); }
            catch (Exception e) { log("[GAGAL] Sembunyikan Crosshair: " + e.getMessage()); }
            log("[OK] Crosshair disembunyikan.");
            uiHandler.postDelayed(new Runnable() {
                @Override public void run() { refreshCrosshairUi(); }
            }, 150);
            return;
        }
        if (!ensureOverlayPermission("Crosshair Overlay")) return;
        try {
            sendOverlayService(OverlayService.ACTION_CROSSHAIR_ON, true, null);
            log("[OK] Crosshair overlay ditampilkan (mode terkunci, tembus sentuhan).");
            uiHandler.postDelayed(new Runnable() {
                @Override public void run() { refreshCrosshairUi(); }
            }, 250);
        } catch (Exception e) {
            log("[GAGAL] Tampilkan Crosshair: " + e.getMessage());
        }
    }

    private void toggleCrosshairEditMode() {
        if (!OverlayService.crosshairRunning) {
            toast("Tampilkan Crosshair dulu");
            return;
        }
        boolean nextEdit = !OverlayService.crosshairEditMode;
        notifyCrosshairUpdate(nextEdit);
        log(nextEdit
            ? "[OK] Crosshair: mode ATUR POSISI aktif — geser crosshair lalu ketuk Kunci Posisi."
            : "[OK] Crosshair: posisi DIKUNCI (tembus sentuhan).");
        uiHandler.postDelayed(new Runnable() {
            @Override public void run() { refreshCrosshairUi(); }
        }, 150);
    }

    // ==================== 7. VOICE CHANGER (OFFLINE) ====================

    private void refreshVoiceUi() {
        boolean rec = voiceChanger.isRecording();
        boolean play = voiceChanger.isPlaying();
        boolean hasPcm = recordedPcm != null && recordedPcm.length > 0;
        String effLabel = VoiceChanger.Dsp.EFFECT_LABELS[selectedVoiceEffect];

        StringBuilder sb = new StringBuilder();
        if (rec) {
            sb.append("Status: MEREKAM...");
        } else if (play) {
            sb.append("Status: MEMUTAR efek ").append(effLabel).append("...");
        } else if (hasPcm) {
            double dur = VoiceChanger.Dsp.durationSec(recordedPcm.length, recordedSampleRate);
            sb.append(String.format(Locale.US, "Rekaman siap: %.2f dtk (%d Hz)  •  Efek: %s",
                dur, recordedSampleRate, effLabel));
        } else {
            sb.append("Belum ada rekaman. Ketuk Rekam Suara lalu Berhenti. Efek dipilih: ").append(effLabel);
        }
        if (lastSavedVoiceInfo != null && !lastSavedVoiceInfo.isEmpty()) {
            sb.append("\nTerakhir disimpan: ").append(lastSavedVoiceInfo);
        }
        voiceStatus.setText(sb.toString());
        voiceStatus.setTextColor(rec ? C_RED : (hasPcm ? C_GREEN : C_MUTED));

        voiceRecBtn.setText(rec ? "Berhenti Rekam" : "Rekam Suara");
        styleBtn(voiceRecBtn, rec ? BTN_GOLD : BTN_DANGER);

        voicePlayBtn.setText(play ? "Hentikan Putar" : "Putar Hasil");
        styleBtn(voicePlayBtn, play ? BTN_GOLD : BTN_GOLD_OUTLINE);

        for (int i = 0; i < voiceEffectBtns.length; i++) {
            boolean sel = (i == selectedVoiceEffect);
            styleBtn(voiceEffectBtns[i], sel ? BTN_GOLD : BTN_CHARCOAL);
        }
    }

    private void toggleVoiceRecord() {
        if (voiceChanger.isRecording()) {
            voiceChanger.stopRecording();
            log("Menghentikan rekaman suara...");
            return;
        }
        if (Build.VERSION.SDK_INT >= 23
            && checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            log("Meminta izin mikrofon (RECORD_AUDIO)...");
            requestPermissions(new String[] { Manifest.permission.RECORD_AUDIO }, REQ_AUDIO);
            return;
        }
        startVoiceRecordingNow();
    }

    private void startVoiceRecordingNow() {
        log("Mulai merekam suara (AudioRecord PCM 16-bit mono)...");
        voiceChanger.startRecording(new VoiceChanger.RecordListener() {
            @Override public void onProgress(final double seconds) {
                uiHandler.post(new Runnable() {
                    @Override public void run() {
                        if (voiceChanger.isRecording()) {
                            voiceStatus.setText(String.format(Locale.US, "Status: MEREKAM (%.1f dtk)...", seconds));
                        }
                    }
                });
            }
            @Override public void onStopped(final short[] pcm, final int sampleRate, final String err) {
                uiHandler.post(new Runnable() {
                    @Override public void run() {
                        if (err != null) {
                            log("[GAGAL] Rekam suara: " + err);
                            toast("Gagal rekam: " + err);
                        } else {
                            recordedPcm = pcm;
                            recordedSampleRate = sampleRate;
                            double dur = VoiceChanger.Dsp.durationSec(pcm.length, sampleRate);
                            log(String.format(Locale.US, "[OK] Rekaman selesai: %.2f dtk (%d sampel @ %d Hz).",
                                dur, pcm.length, sampleRate));
                        }
                        refreshVoiceUi();
                    }
                });
            }
        });
        refreshVoiceUi();
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQ_AUDIO) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                log("[OK] Izin RECORD_AUDIO diberikan.");
                startVoiceRecordingNow();
            } else {
                log("[GAGAL] Izin RECORD_AUDIO ditolak — tidak bisa merekam suara.");
                toast("Izin mikrofon ditolak");
            }
        } else if (requestCode == REQ_AUDIO_RADAR) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                log("[OK] Izin RECORD_AUDIO untuk AudioPlaybackCapture diberikan.");
                launchSoundRadarAfterAudioPerm();
            } else {
                log("[GAGAL] Izin RECORD_AUDIO ditolak — AudioPlaybackCapture tidak dapat dimulai.");
                toast("Izin audio ditolak");
            }
        } else if (requestCode == REQ_AUDIO_CALIB) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                log("[OK] Izin RECORD_AUDIO untuk Kalibrasi Sound Radar diberikan.");
                launchCalibrationAfterAudioPerm();
            } else {
                log("[GAGAL] Izin RECORD_AUDIO ditolak, kalibrasi audio tidak dapat dimulai.");
                toast("Izin audio ditolak");
                refreshRadarCalibrationUi();
            }
        } else if (requestCode == REQ_AUDIO_LIVE_TEST) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                log("[OK] Izin RECORD_AUDIO untuk Tes Live Terpadu diberikan.");
                runLiveTestAll();
            } else {
                log("[GAGAL] Izin RECORD_AUDIO ditolak — pemeriksaan Tangkap Audio tidak dapat berjalan.");
                toast("Izin audio ditolak");
            }
        }
    }

    private void toggleVoicePlay() {
        if (voiceChanger.isPlaying()) {
            voiceChanger.stopPlayback();
            log("Pemutaran suara dihentikan.");
            refreshVoiceUi();
            return;
        }
        if (recordedPcm == null || recordedPcm.length == 0) {
            toast("Rekam suara dulu sebelum memutar");
            log("[GAGAL] Putar Hasil: belum ada rekaman suara.");
            return;
        }
        final int eff = selectedVoiceEffect;
        final short[] src = recordedPcm;
        final int rate = recordedSampleRate;
        final String effLabel = VoiceChanger.Dsp.EFFECT_LABELS[eff];
        log("Memproses efek " + effLabel + " dan memutar via AudioTrack...");
        new Thread(new Runnable() {
            @Override public void run() {
                final short[] processed = VoiceChanger.Dsp.applyEffect(src, rate, eff);
                final double dur = VoiceChanger.Dsp.durationSec(processed.length, rate);
                uiHandler.post(new Runnable() {
                    @Override public void run() {
                        log(String.format(Locale.US, "[OK] Memutar efek %s (durasi hasil: %.2f dtk).", effLabel, dur));
                        voiceChanger.play(processed, rate, new VoiceChanger.PlayListener() {
                            @Override public void onDone(final String err) {
                                uiHandler.post(new Runnable() {
                                    @Override public void run() {
                                        if (err != null) log("[GAGAL] AudioTrack: " + err);
                                        refreshVoiceUi();
                                    }
                                });
                            }
                        });
                        refreshVoiceUi();
                    }
                });
            }
        }).start();
    }

    private void saveVoiceWav() {
        if (recordedPcm == null || recordedPcm.length == 0) {
            toast("Rekam suara dulu sebelum menyimpan");
            log("[GAGAL] Simpan WAV: belum ada rekaman suara.");
            return;
        }
        final int eff = selectedVoiceEffect;
        final short[] src = recordedPcm;
        final int rate = recordedSampleRate;
        final String effLabel = VoiceChanger.Dsp.EFFECT_LABELS[eff];
        new Thread(new Runnable() {
            @Override public void run() {
                try {
                    short[] processed = VoiceChanger.Dsp.applyEffect(src, rate, eff);
                    final double dur = VoiceChanger.Dsp.durationSec(processed.length, rate);
                    final String path = VoiceChanger.saveWav(MainActivity.this, processed, rate, eff);
                    uiHandler.post(new Runnable() {
                        @Override public void run() {
                            lastSavedVoiceInfo = path + String.format(Locale.US, " (%.2f dtk, %s)", dur, effLabel);
                            log("[OK] WAV tersimpan: " + lastSavedVoiceInfo);
                            toast("Tersimpan: " + path);
                            refreshVoiceUi();
                        }
                    });
                } catch (final Exception e) {
                    uiHandler.post(new Runnable() {
                        @Override public void run() {
                            log("[GAGAL] Simpan WAV: " + e.getMessage() + " — izinkan 'All Files Access' jika perlu.");
                            toast("Gagal simpan WAV");
                        }
                    });
                }
            }
        }).start();
    }

    // ==================== 7e. MODE IPAD VIEW (SHIZUKU wm size + wm density) ====================

    private void openShizukuPanelWithGuide() {
        log(ShizukuHelper.pairingGuide());
        switchPanel(PANEL_SETTINGS, true);
        toast("Aktifkan Shizuku dulu (panduan pairing ditampilkan di Log)");
    }

    private void refreshIpadViewUi() {
        if (ipadViewStatus == null) return;
        boolean granted = ShizukuHelper.isGranted();
        boolean active = prefs.getBoolean(IpadView.Spec.PREF_ACTIVE, false);
        String activeModeId = prefs.getString(IpadView.Spec.PREF_ACTIVE_MODE, "");
        int actW = prefs.getInt(IpadView.Spec.PREF_ACTIVE_W, 0);
        int actH = prefs.getInt(IpadView.Spec.PREF_ACTIVE_H, 0);
        int actD = prefs.getInt(IpadView.Spec.PREF_ACTIVE_D, 0);
        int origW = prefs.getInt(IpadView.Spec.PREF_ORIG_PHYS_W, 0);
        int origH = prefs.getInt(IpadView.Spec.PREF_ORIG_PHYS_H, 0);
        int origD = prefs.getInt(IpadView.Spec.PREF_ORIG_PHYS_D, 0);

        if (!active) {
            DisplayMetrics dm = new DisplayMetrics();
            getWindowManager().getDefaultDisplay().getRealMetrics(dm);
            actW = Math.min(dm.widthPixels, dm.heightPixels);
            actH = Math.max(dm.widthPixels, dm.heightPixels);
            actD = dm.densityDpi;
        }

        ipadViewStatus.setText(IpadView.Spec.formatStatusLine(
            granted, active, activeModeId, actW, actH, actD, origW, origH, origD));
        ipadViewStatus.setTextColor(!granted ? C_RED : (active ? C_GOLD_GLOW : C_GREEN));

        IpadView.Spec.Mode selMode = IpadView.Spec.modeById(selectedIpadModeId);
        for (int i = 0; i < IpadView.Spec.MODES.length; i++) {
            IpadView.Spec.Mode m = IpadView.Spec.MODES[i];
            Button mb = ipadModeBtns[i];
            if (mb == null) continue;
            if (!m.available) {
                mb.setEnabled(false);
                styleBtn(mb, BTN_DISABLED);
            } else {
                mb.setEnabled(granted && !ipadBusy);
                if (!granted || ipadBusy) {
                    styleBtn(mb, BTN_DISABLED);
                } else {
                    styleBtn(mb, m.id.equals(selMode.id) ? BTN_GOLD : BTN_CHARCOAL);
                }
            }
        }
        if (ipadModeNote != null) {
            ipadModeNote.setText("Pilihan aktif: " + selMode.label + " — " + selMode.shortDesc
                + ". Pulihkan otomatis saat Stop Booster, aplikasi ditutup, atau game keluar.");
        }
        if (ipadApplyBtn != null) {
            boolean canApply = granted && !ipadBusy && selMode.available;
            ipadApplyBtn.setEnabled(canApply);
            ipadApplyBtn.setText(ipadBusy ? "Menerapkan resolusi..."
                : (granted ? IpadView.Spec.BTN_APPLY_LAUNCH : "Butuh Shizuku Aktif"));
            styleBtn(ipadApplyBtn, canApply ? BTN_GOLD : BTN_DISABLED);
        }
        if (ipadRestoreBtn != null) {
            boolean canRestore = granted && !ipadBusy;
            ipadRestoreBtn.setEnabled(canRestore);
            styleBtn(ipadRestoreBtn, !canRestore ? BTN_DISABLED : (active ? BTN_DANGER : BTN_GOLD_OUTLINE));
        }
        if (ipadShizukuBtn != null) {
            ipadShizukuBtn.setVisibility(granted ? View.GONE : View.VISIBLE);
        }
    }

    private void applyIpadViewAndLaunch() {
        if (ipadBusy) return;
        if (!ShizukuHelper.isGranted()) {
            log("[GAGAL] Mode iPad View butuh Shizuku aktif. Ikuti panduan pairing di panel 8. Shizuku.");
            openShizukuPanelWithGuide();
            return;
        }
        final IpadView.Spec.Mode mode = IpadView.Spec.modeById(selectedIpadModeId);
        if (!mode.available) {
            log("[GAGAL] " + mode.label + ": " + mode.unavailableReason);
            toast(mode.label + " tidak tersedia");
            return;
        }
        final Games.Game g = Games.LIST[Math.max(0, Math.min(selectedIpadGameIdx, Games.LIST.length - 1))];
        if (!isInstalled(g.pkg)) {
            log("[GAGAL] Mode iPad View: " + g.name + " belum terpasang — layar tidak diubah.");
            toast(g.name + ": game belum terpasang");
            return;
        }

        ipadBusy = true;
        refreshIpadViewUi();
        log("Mode iPad View (" + mode.label + "): membaca & menyimpan wm size / wm density asli...");
        new Thread(new Runnable() {
            @Override public void run() {
                final IpadView.ApplyResult res = IpadView.applySync(MainActivity.this, mode, g.pkg);
                uiHandler.post(new Runnable() {
                    @Override public void run() {
                        ipadBusy = false;
                        log(res.message);
                        refreshIpadViewUi();
                        if (!res.ok) {
                            toast("Mode iPad View gagal — cek Log");
                            return;
                        }
                        Intent watch = new Intent(MainActivity.this, OverlayService.class);
                        watch.setAction(OverlayService.ACTION_IPAD_WATCH_START);
                        watch.putExtra(OverlayService.EXTRA_GAME_PKG, g.pkg);
                        try {
                            if (Build.VERSION.SDK_INT >= 26) startForegroundService(watch);
                            else startService(watch);
                        } catch (Exception e) {
                            log("[INFO] Watcher auto-restore game keluar tidak berjalan: " + e.getMessage());
                        }
                        playAndBoostGame(g);
                    }
                });
            }
        }).start();
    }

    private void restoreIpadViewManual() {
        if (ipadBusy) return;
        if (!ShizukuHelper.isGranted()) {
            log("[GAGAL] Pulihkan Layar butuh Shizuku aktif. Buka panel 8. Shizuku.");
            openShizukuPanelWithGuide();
            return;
        }
        ipadBusy = true;
        refreshIpadViewUi();
        new Thread(new Runnable() {
            @Override public void run() {
                final IpadView.RestoreResult rr = IpadView.restoreSync(MainActivity.this, "Manual", true);
                uiHandler.post(new Runnable() {
                    @Override public void run() {
                        ipadBusy = false;
                        if (rr.message != null && !rr.message.isEmpty()) log(rr.message);
                        if (rr.ok) {
                            try { sendOverlayService(OverlayService.ACTION_IPAD_WATCH_STOP, false, null); }
                            catch (Exception ignored) {}
                            toast("Layar dipulihkan ke normal");
                        } else {
                            toast("Gagal memulihkan layar — cek Log");
                        }
                        refreshIpadViewUi();
                    }
                });
            }
        }).start();
    }

    // ==================== 8. SHIZUKU ====================

    private void refreshShizukuUi() {
        ShizukuHelper.State st = ShizukuHelper.getState(this);
        String extra = ShizukuHelper.pingUserServiceInfo();
        String txt = "Status: " + ShizukuHelper.statusText(this) + (extra != null ? ("\n" + extra) : "");
        shizukuStatus.setText(txt);
        shizukuStatus.setTextColor(st == ShizukuHelper.State.GRANTED ? C_GREEN : C_GOLD);

        boolean canAsk = (st == ShizukuHelper.State.RUNNING_NO_PERMISSION);
        boolean granted = (st == ShizukuHelper.State.GRANTED);
        shizukuPermBtn.setEnabled(canAsk);
        styleBtn(shizukuPermBtn, canAsk ? BTN_GOLD : BTN_DISABLED);
        shizukuTestBtn.setEnabled(granted);
        styleBtn(shizukuTestBtn, granted ? BTN_GOLD_OUTLINE : BTN_DISABLED);
        styleBtn(cacheBtn, granted ? BTN_GOLD_OUTLINE : BTN_DISABLED);
        cacheBtn.setText(granted ? "Bersihkan Cache Sistem" : "Bersihkan Cache (Butuh Shizuku)");
        if (ramTrimBtn != null) {
            styleBtn(ramTrimBtn, granted ? BTN_GOLD_OUTLINE : BTN_DISABLED);
            ramTrimBtn.setText(granted ? "Hapus Cache (Shizuku)" : "Hapus Cache (Butuh Shizuku)");
        }
        refreshPermissionAndMotionUi();
        refreshHomeStateUi();
        refreshIpadViewUi();
        refreshSystemBoostUi();
        refreshThermalOverrideUi();
        refreshBloatFreezeUi();
    }

    private void refreshSystemBoostUi() {
        if (prefs == null) return;
        boolean enabled = prefs.getBoolean(Automation.SystemBoost.PREF_ENABLED, true);
        boolean active = Automation.SystemBoost.isActive(this);
        boolean shOk = ShizukuHelper.isGranted();
        String lastSum = prefs.getString(Automation.SystemBoost.PREF_LAST_SUMMARY, "");
        if (swSystemBoost != null) {
            updatingSystemBoostUi = true;
            swSystemBoost.setChecked(enabled);
            updatingSystemBoostUi = false;
        }
        if (systemBoostStatusView != null) {
            systemBoostStatusView.setText(
                Automation.SystemBoost.formatStatus(enabled, shOk, active, lastSum));
            systemBoostStatusView.setTextColor(active ? C_GREEN : (enabled && shOk ? C_TEXT : C_MUTED));
        }
    }

    private void refreshFullChargeUi() {
        if (prefs == null) return;
        boolean enabled = prefs.getBoolean(Automation.FullChargeReminder.PREF_ENABLED, true);
        if (swFullChargeRemind != null) {
            updatingFullChargeUi = true;
            swFullChargeRemind.setChecked(enabled);
            updatingFullChargeUi = false;
        }
        if (fullChargeStatusView != null) {
            SysStats.BatteryInfo bat = SysStats.readBattery(this);
            fullChargeStatusView.setText(Automation.FullChargeReminder.formatStatus(
                enabled, prefs.getBoolean("gm_active", false),
                bat != null && bat.charging, bat != null ? bat.levelPct : -1));
        }
    }

    private void refreshWeeklyCacheUi() {
        if (prefs == null) return;
        boolean enabled = prefs.getBoolean(Automation.WeeklyCacheClean.PREF_ENABLED, true);
        if (swWeeklyCacheClean != null) {
            updatingWeeklyCacheUi = true;
            swWeeklyCacheClean.setChecked(enabled);
            updatingWeeklyCacheUi = false;
        }
        if (weeklyCacheStatusView != null) {
            weeklyCacheStatusView.setText(Automation.WeeklyCacheClean.formatStatus(
                enabled,
                prefs.getString(Automation.WeeklyCacheClean.PREF_LAST_RUN_DATE, ""),
                prefs.getString(Automation.WeeklyCacheClean.PREF_LAST_RESULT, "")));
        }
    }

    private void evaluateWeeklyCacheLive() {
        new Thread(new Runnable() {
            @Override public void run() {
                final String res = Automation.WeeklyCacheClean.evaluateSync(MainActivity.this);
                if (res == null) return;
                uiHandler.post(new Runnable() {
                    @Override public void run() {
                        if (activityDestroyed) return;
                        log(res);
                        refreshWeeklyCacheUi();
                    }
                });
            }
        }).start();
    }

    // v2.14.0 (No. 124): evaluasi hapus statistik lama, pola yang sama dengan cache mingguan.
    private void refreshStatsPruneUi() {
        if (prefs == null) return;
        boolean enabled = prefs.getBoolean(Automation.StatsPrune.PREF_ENABLED, true);
        if (swStatsPrune != null) {
            updatingStatsPruneUi = true;
            swStatsPrune.setChecked(enabled);
            updatingStatsPruneUi = false;
        }
        if (statsPruneStatusView != null) {
            statsPruneStatusView.setText(Automation.StatsPrune.formatStatus(
                enabled,
                prefs.getString(Automation.StatsPrune.PREF_LAST_RUN_DATE, ""),
                prefs.getString(Automation.StatsPrune.PREF_LAST_RESULT, "")));
        }
    }

    private void evaluateStatsPruneLive() {
        new Thread(new Runnable() {
            @Override public void run() {
                final String res = Automation.StatsPrune.evaluateSync(MainActivity.this);
                if (res == null) return;
                uiHandler.post(new Runnable() {
                    @Override public void run() {
                        if (activityDestroyed) return;
                        log(res);
                        refreshStatsPruneUi();
                        refreshStatsUi();
                        refreshMilestonesUi();
                        refreshStaleGamesUi();
                    }
                });
            }
        }).start();
    }

    // v2.15.0 (No. 106): evaluasi pengikut Penghemat Data sistem di thread latar.
    private void refreshSysDataSaverUi() {
        if (prefs == null) return;
        boolean enabled = prefs.getBoolean(Automation.SystemDataSaver.PREF_ENABLED, true);
        if (swSysDataSaver != null) {
            updatingSysDataSaverUi = true;
            swSysDataSaver.setChecked(enabled);
            updatingSysDataSaverUi = false;
        }
        if (sysDataSaverStatusView != null) {
            sysDataSaverStatusView.setText(Automation.SystemDataSaver.formatStatus(
                enabled,
                Automation.SystemDataSaver.isRestrictOn(this),
                prefs.getBoolean(Automation.SystemDataSaver.PREF_APPLIED, false),
                prefs.getBoolean(Automation.SystemDataSaver.PREF_MANUAL_HOLD, false)));
        }
    }

    private void evaluateSystemDataSaverLive() {
        new Thread(new Runnable() {
            @Override public void run() {
                final String res = Automation.SystemDataSaver.evaluateAndApplySync(MainActivity.this);
                if (res == null) return;
                uiHandler.post(new Runnable() {
                    @Override public void run() {
                        if (activityDestroyed) return;
                        log(res);
                        refreshSysDataSaverUi();
                        refreshDataSaverUi();
                    }
                });
            }
        }).start();
    }

    // v2.15.0 (No. 114): evaluasi cek update otomatis mingguan di thread latar.
    private void refreshAutoUpdateCheckUi() {
        if (prefs == null) return;
        boolean enabled = prefs.getBoolean(Automation.AutoUpdateCheck.PREF_ENABLED, true);
        if (swAutoUpdateCheck != null) {
            updatingAutoUpdateCheckUi = true;
            swAutoUpdateCheck.setChecked(enabled);
            updatingAutoUpdateCheckUi = false;
        }
        if (autoUpdateCheckStatusView != null) {
            autoUpdateCheckStatusView.setText(Automation.AutoUpdateCheck.formatStatus(
                enabled,
                prefs.getString(Automation.AutoUpdateCheck.PREF_LAST_RUN_DATE, ""),
                prefs.getString(Automation.AutoUpdateCheck.PREF_LAST_RESULT, "")));
        }
    }

    private void evaluateAutoUpdateCheckLive() {
        new Thread(new Runnable() {
            @Override public void run() {
                final String res = Automation.AutoUpdateCheck.evaluateSync(MainActivity.this);
                if (res == null) return;
                uiHandler.post(new Runnable() {
                    @Override public void run() {
                        if (activityDestroyed) return;
                        log(res);
                        refreshAutoUpdateCheckUi();
                        refreshUpdateBanner();
                    }
                });
            }
        }).start();
    }

    // v2.15.0 (No. 125): evaluasi hapus riwayat notifikasi lama di thread latar.
    private void refreshNotifPruneUi() {
        if (prefs == null) return;
        boolean enabled = prefs.getBoolean(Automation.NotifHistoryPrune.PREF_ENABLED, true);
        if (swNotifPrune != null) {
            updatingNotifPruneUi = true;
            swNotifPrune.setChecked(enabled);
            updatingNotifPruneUi = false;
        }
        if (notifPruneStatusView != null) {
            notifPruneStatusView.setText(Automation.NotifHistoryPrune.formatStatus(
                enabled,
                prefs.getString(Automation.NotifHistoryPrune.PREF_LAST_RUN_DATE, ""),
                prefs.getString(Automation.NotifHistoryPrune.PREF_LAST_RESULT, "")));
        }
    }

    private void evaluateNotifPruneLive() {
        new Thread(new Runnable() {
            @Override public void run() {
                final String res = Automation.NotifHistoryPrune.evaluateSync(MainActivity.this);
                if (res == null) return;
                uiHandler.post(new Runnable() {
                    @Override public void run() {
                        if (activityDestroyed) return;
                        log(res);
                        refreshNotifPruneUi();
                        refreshNotifHistoryUi();
                    }
                });
            }
        }).start();
    }

    // v2.15.0 (No. 101): status + daftar aplikasi filter notifikasi.
    private void refreshNotifFilterUi() {
        if (prefs == null) return;
        boolean enabled = prefs.getBoolean(GameNotificationListener.NotifFilter.PREF_ENABLED, true);
        if (swNotifFilter != null) {
            updatingNotifFilterUi = true;
            swNotifFilter.setChecked(enabled);
            updatingNotifFilterUi = false;
        }
        if (notifFilterStatusView != null) {
            boolean granted = GameNotificationListener.isAccessGranted(this);
            java.util.Set<String> allowed = prefs.getStringSet(
                GameNotificationListener.NotifFilter.PREF_ALLOWED_PKGS, null);
            int count = allowed != null ? allowed.size() : 0;
            notifFilterStatusView.setText(granted
                ? ("Izin Akses Notifikasi: Aktif · " + GameNotificationListener.NotifFilter.formatAllowedSummary(count))
                : "Izin Akses Notifikasi: Belum diizinkan");
            notifFilterStatusView.setTextColor(granted ? C_GREEN : C_GOLD_GLOW);
        }
    }

    private void rebuildNotifFilterList() {
        if (notifFilterListBox == null) return;
        notifFilterListBox.removeAllViews();
        if (!appPolicyLoaded) {
            addText(notifFilterListBox, "Ketuk Muat Daftar App untuk menampilkan aplikasi terpasang.",
                C_MUTED, ThemeSpec.TEXT_SMALL_SP, false);
            return;
        }
        String filter = "";
        if (notifFilterInput != null) {
            Editable ed = notifFilterInput.getText();
            if (ed != null) filter = ed.toString().trim().toLowerCase(Locale.US);
        }
        final java.util.Set<String> allowed = prefs.getStringSet(
            GameNotificationListener.NotifFilter.PREF_ALLOWED_PKGS, null);
        final java.util.Set<String> allowedSet = allowed != null
            ? new java.util.HashSet<String>(allowed) : new java.util.HashSet<String>();
        int shown = 0;
        for (final AppPolicyEntry e : installedAppEntries) {
            if (!filter.isEmpty()
                && !e.label.toLowerCase(Locale.US).contains(filter)
                && !e.pkg.toLowerCase(Locale.US).contains(filter)) continue;
            if (shown >= 150) break;
            shown++;
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setMinimumHeight(dp(ThemeSpec.TOUCH_TARGET_MIN_DP));
            row.setPadding(dp(8), dp(8), dp(8), dp(8));
            GradientDrawable rowBg = new GradientDrawable();
            rowBg.setColor(ThemeSpec.SUB_ROW);
            rowBg.setCornerRadius(dp(ThemeSpec.CORNER_BTN_DP));
            rowBg.setStroke(Math.max(1, dp(1)), ThemeSpec.HAIRLINE);
            row.setBackground(rowBg);
            LinearLayout.LayoutParams rowLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            rowLp.setMargins(0, 0, 0, dp(4));
            row.setLayoutParams(rowLp);
            if (e.icon != null) {
                ImageView iv = new ImageView(this);
                iv.setImageDrawable(e.icon);
                LinearLayout.LayoutParams ivLp = new LinearLayout.LayoutParams(dp(36), dp(36));
                ivLp.setMargins(0, 0, dp(8), 0);
                iv.setLayoutParams(ivLp);
                row.addView(iv);
            }
            LinearLayout textCol = new LinearLayout(this);
            textCol.setOrientation(LinearLayout.VERTICAL);
            textCol.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            TextView labelView = new TextView(this);
            labelView.setText(e.label);
            labelView.setTextSize(ThemeSpec.TEXT_BODY_SP);
            labelView.setTextColor(C_TEXT);
            textCol.addView(labelView);
            TextView pkgView = new TextView(this);
            pkgView.setText(e.pkg);
            pkgView.setTextSize(ThemeSpec.TEXT_SMALL_SP);
            pkgView.setTextColor(C_MUTED);
            textCol.addView(pkgView);
            row.addView(textCol);
            final Button allowBtn = new Button(this);
            allowBtn.setText(allowedSet.contains(e.pkg) ? "Diizinkan" : "Izinkan");
            allowBtn.setTextSize(ThemeSpec.TEXT_SMALL_SP);
            styleBtn(allowBtn, allowedSet.contains(e.pkg) ? BTN_GOLD : BTN_CHARCOAL);
            allowBtn.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    java.util.Set<String> next = prefs.getStringSet(
                        GameNotificationListener.NotifFilter.PREF_ALLOWED_PKGS, null);
                    java.util.Set<String> updated = next != null
                        ? new java.util.HashSet<String>(next) : new java.util.HashSet<String>();
                    if (updated.contains(e.pkg)) updated.remove(e.pkg); else updated.add(e.pkg);
                    prefs.edit().putStringSet(
                        GameNotificationListener.NotifFilter.PREF_ALLOWED_PKGS, updated).apply();
                    log((updated.contains(e.pkg) ? "Diizinkan tampil di panel: " : "Tidak lagi diizinkan tampil di panel: ") + e.pkg);
                    refreshNotifFilterUi();
                    rebuildNotifFilterList();
                }
            });
            row.addView(allowBtn);
            notifFilterListBox.addView(row);
        }
        if (shown == 0 && appPolicyLoaded) {
            addText(notifFilterListBox, "Tidak ada aplikasi yang cocok dengan pencarian.",
                C_MUTED, ThemeSpec.TEXT_SMALL_SP, false);
        }
    }

    // v2.15.0 (No. 114): banner update di About bila ada versi lebih baru yang diketahui.
    private void refreshUpdateBanner() {
        if (aboutUpdateBannerView == null || prefs == null) return;
        String latest = prefs.getString(Automation.AutoUpdateCheck.PREF_LATEST_KNOWN, "");
        boolean newer = latest != null && !latest.trim().isEmpty()
            && NetworkTools.UpdateCheck.compareVersions(latest, NetworkTools.UpdateCheck.INSTALLED_VERSION) > 0;
        if (newer) {
            aboutUpdateBannerView.setText("Update tersedia: LingXuan v" + latest.trim()
                + " (terpasang v" + NetworkTools.UpdateCheck.INSTALLED_VERSION + "). Ketuk Periksa Update untuk detail.");
            aboutUpdateBannerView.setVisibility(View.VISIBLE);
        } else {
            aboutUpdateBannerView.setVisibility(View.GONE);
        }
    }

    private void refreshLiveTestRows(List<SecurityCenter.LiveCheck.Item> items) {
        if (liveTestListBox == null) return;
        liveTestListBox.removeAllViews();
        if (items == null) return;
        for (final SecurityCenter.LiveCheck.Item it : items) {
            int col = SecurityCenter.LiveCheck.STATUS_PASS.equals(it.status) ? C_GREEN
                : (SecurityCenter.LiveCheck.STATUS_FAIL.equals(it.status) ? C_RED : C_MUTED);
            addText(liveTestListBox, it.name + " " + it.status, col, ThemeSpec.TEXT_BODY_SP, false);
            addText(liveTestListBox, it.detail, C_MUTED, ThemeSpec.TEXT_SMALL_SP, false);
            if (it.fixAction != null && !it.fixAction.isEmpty()) {
                Button fb = addBtn(liveTestListBox, it.fixLabel, BTN_CHARCOAL);
                fb.setOnClickListener(new View.OnClickListener() {
                    @Override public void onClick(View v) { applyLiveTestFix(it.fixAction); }
                });
            }
        }
    }

    private void applyLiveTestFix(String action) {
        if (action == null || action.isEmpty()) return;
        if (SecurityCenter.LiveCheck.FIX_SHIZUKU_PERM.equals(action)) {
            String res = ShizukuHelper.requestPermission();
            log(res);
            toast(res);
            refreshShizukuUi();
        } else if (SecurityCenter.LiveCheck.FIX_SHIZUKU_OPEN.equals(action)) {
            if (!ShizukuHelper.openManager(this)) {
                log("[GAGAL] Shizuku belum terpasang (paket: " + ShizukuHelper.MANAGER_PKG + ").");
                toast("Shizuku belum terpasang");
            }
        } else if (SecurityCenter.LiveCheck.FIX_SHIZUKU_GUIDE.equals(action)) {
            log(ShizukuHelper.pairingGuide());
            toast("Panduan Shizuku ditampilkan di Log bawah");
        } else if (SecurityCenter.LiveCheck.FIX_OVERLAY.equals(action)) {
            ensureOverlayPermission("Tes Live Terpadu");
        } else if (SecurityCenter.LiveCheck.FIX_USAGE.equals(action)) {
            openUsageAccessSettings();
        } else if (SecurityCenter.LiveCheck.FIX_NOTIF.equals(action)) {
            openNotificationListenerSettings();
        } else if (SecurityCenter.LiveCheck.FIX_TOOLS.equals(action)) {
            switchPanel(PANEL_TOOLS, true);
        } else if (SecurityCenter.LiveCheck.FIX_AUDIO_PERM.equals(action)) {
            requestPermissions(new String[] { Manifest.permission.RECORD_AUDIO }, REQ_AUDIO_LIVE_TEST);
        } else if (SecurityCenter.LiveCheck.FIX_CALIBRATE.equals(action)) {
            switchPanel(PANEL_TOOLS, true);
            toast("Ketuk Mulai Kalibrasi (3 dtk) di kartu Kalibrasi Sound Radar");
        } else if (SecurityCenter.LiveCheck.FIX_STORAGE.equals(action)) {
            try {
                Intent i = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS);
                i.setData(Uri.fromParts("package", getPackageName(), null));
                startActivity(i);
            } catch (Exception e) { log("[GAGAL] Buka pengaturan aplikasi: " + e.getMessage()); }
        }
    }

    private void runLiveTestAll() {
        if (liveTestRunning) return;
        liveTestRunning = true;
        if (liveTestRunBtn != null) {
            liveTestRunBtn.setEnabled(false);
            liveTestRunBtn.setText("Menguji...");
        }
        if (liveTestStatusView != null) {
            liveTestStatusView.setText("Menguji izin dan kemampuan perangkat...");
        }
        new Thread(new Runnable() {
            @Override public void run() {
                final List<SecurityCenter.LiveCheck.Item> out =
                    new ArrayList<SecurityCenter.LiveCheck.Item>();
                // 1. Shizuku
                ShizukuHelper.State shState = ShizukuHelper.getState(MainActivity.this);
                if (shState == ShizukuHelper.State.GRANTED) {
                    out.add(new SecurityCenter.LiveCheck.Item("Shizuku",
                        SecurityCenter.LiveCheck.STATUS_PASS,
                        "Shizuku aktif dan izin diberikan (uid 2000).",
                        SecurityCenter.LiveCheck.FIX_NONE, ""));
                } else if (shState == ShizukuHelper.State.RUNNING_NO_PERMISSION) {
                    out.add(new SecurityCenter.LiveCheck.Item("Shizuku",
                        SecurityCenter.LiveCheck.STATUS_FAIL,
                        "Shizuku berjalan, izin belum diberikan.",
                        SecurityCenter.LiveCheck.FIX_SHIZUKU_PERM, "Minta Izin"));
                } else if (shState == ShizukuHelper.State.INSTALLED_NOT_RUNNING) {
                    out.add(new SecurityCenter.LiveCheck.Item("Shizuku",
                        SecurityCenter.LiveCheck.STATUS_FAIL,
                        "Shizuku terpasang tapi belum berjalan.",
                        SecurityCenter.LiveCheck.FIX_SHIZUKU_OPEN, "Buka Shizuku"));
                } else {
                    out.add(new SecurityCenter.LiveCheck.Item("Shizuku",
                        SecurityCenter.LiveCheck.STATUS_FAIL,
                        "Shizuku belum terpasang di HP ini.",
                        SecurityCenter.LiveCheck.FIX_SHIZUKU_GUIDE, "Panduan Shizuku"));
                }
                // 2. Overlay
                boolean overlayOk = false;
                try { overlayOk = Settings.canDrawOverlays(MainActivity.this); } catch (Exception ignored) {}
                out.add(new SecurityCenter.LiveCheck.Item("Overlay",
                    overlayOk ? SecurityCenter.LiveCheck.STATUS_PASS : SecurityCenter.LiveCheck.STATUS_FAIL,
                    overlayOk ? "Overlay diizinkan." : "Izin Overlay belum diberikan.",
                    overlayOk ? SecurityCenter.LiveCheck.FIX_NONE : SecurityCenter.LiveCheck.FIX_OVERLAY,
                    overlayOk ? "" : "Buka Izin Overlay"));
                // 3. Akses Penggunaan (UsageStats)
                boolean usageOk = SysStats.hasUsageStatsPermission(MainActivity.this);
                out.add(new SecurityCenter.LiveCheck.Item("Akses Penggunaan (UsageStats)",
                    usageOk ? SecurityCenter.LiveCheck.STATUS_PASS : SecurityCenter.LiveCheck.STATUS_FAIL,
                    usageOk ? "Izin Akses Penggunaan aktif."
                        : "Izin Akses Penggunaan belum diberikan. Bila toggle abu-abu, aktifkan dulu Izinkan setelan terbatas (lihat Panduan Fitur).",
                    usageOk ? SecurityCenter.LiveCheck.FIX_NONE : SecurityCenter.LiveCheck.FIX_USAGE,
                    usageOk ? "" : "Buka Pengaturan"));
                // 5. Akses Notifikasi
                boolean notifOk = GameNotificationListener.isAccessGranted(MainActivity.this);
                out.add(new SecurityCenter.LiveCheck.Item("Akses Notifikasi",
                    notifOk ? SecurityCenter.LiveCheck.STATUS_PASS : SecurityCenter.LiveCheck.STATUS_FAIL,
                    notifOk ? "Akses Notifikasi aktif."
                        : "Akses Notifikasi belum diberikan. Bila toggle abu-abu, aktifkan dulu Izinkan setelan terbatas (lihat Panduan Fitur).",
                    notifOk ? SecurityCenter.LiveCheck.FIX_NONE : SecurityCenter.LiveCheck.FIX_NOTIF,
                    notifOk ? "" : "Buka Pengaturan"));
                // 6. MediaProjection
                out.add(SecurityCenter.LiveCheck.evaluateMediaProjection(
                    OverlayService.hasActiveMediaProjection));
                // 7. Tangkap Audio (diagnostik singkat Kalibrasi No. 10 bila proyeksi aktif)
                boolean hasRecPerm = checkSelfPermission(Manifest.permission.RECORD_AUDIO)
                    == PackageManager.PERMISSION_GRANTED;
                boolean projectionActive = OverlayService.hasActiveMediaProjection;
                SecurityCenter.LiveCheck.Item audioItem;
                if (Build.VERSION.SDK_INT >= 29 && hasRecPerm && projectionActive
                    && OverlayService.radarCalibRunning) {
                    audioItem = new SecurityCenter.LiveCheck.Item("Tangkap Audio",
                        SecurityCenter.LiveCheck.STATUS_UNTESTED,
                        "Kalibrasi sedang berjalan, lihat hasilnya di kartu Kalibrasi Sound Radar.",
                        SecurityCenter.LiveCheck.FIX_CALIBRATE, "Lihat Kalibrasi");
                } else {
                    String probeStatus = null;
                    String probeLevel = "";
                    String probeErr = "";
                    if (Build.VERSION.SDK_INT >= 29 && hasRecPerm && projectionActive) {
                        final long runStartMs = System.currentTimeMillis();
                        uiHandler.post(new Runnable() {
                            @Override public void run() {
                                if (!activityDestroyed) startRadarCalibrationService(0, null);
                            }
                        });
                        try { Thread.sleep(3800L); } catch (InterruptedException ignored) {}
                        if (prefs != null) {
                            long testedMs = prefs.getLong(SoundRadarEngine.Calibration.PREF_LAST_TIME_MS, 0L);
                            String st = prefs.getString(SoundRadarEngine.Calibration.PREF_LAST_STATUS, "");
                            float rms = prefs.getFloat(SoundRadarEngine.Calibration.PREF_LAST_RMS, 0f);
                            if (testedMs >= runStartMs && !st.isEmpty()) {
                                probeStatus = st;
                                probeLevel = SoundRadarEngine.Calibration.levelLabel(rms);
                            } else {
                                probeStatus = SoundRadarEngine.Calibration.STATUS_ERROR;
                                probeErr = "kalibrasi tidak selesai";
                            }
                        } else {
                            probeStatus = SoundRadarEngine.Calibration.STATUS_ERROR;
                            probeErr = "prefs tidak tersedia";
                        }
                    }
                    audioItem = SecurityCenter.LiveCheck.evaluateAudioCapture(
                        Build.VERSION.SDK_INT, hasRecPerm, projectionActive,
                        probeStatus, probeLevel, probeErr);
                }
                out.add(audioItem);
                // 8. Tulis Penyimpanan (file tes kecil, langsung dihapus)
                File dlDir = new File(Environment.getExternalStoragePublicDirectory(
                    Environment.DIRECTORY_DOWNLOADS), "GameBooster");
                File probeFile = new File(dlDir, ".livetest.tmp");
                try {
                    if (!dlDir.exists() && !dlDir.mkdirs()) {
                        throw new java.io.IOException("folder Download/GameBooster tidak bisa dibuat");
                    }
                    FileOutputStream fos = new FileOutputStream(probeFile);
                    try {
                        fos.write("ok".getBytes("UTF-8"));
                    } finally {
                        try { fos.close(); } catch (Exception ignored) {}
                    }
                    boolean deleted = probeFile.delete();
                    out.add(new SecurityCenter.LiveCheck.Item("Tulis Penyimpanan",
                        SecurityCenter.LiveCheck.STATUS_PASS,
                        deleted ? "Tulis + hapus file tes di Download/GameBooster/ berhasil."
                            : "File tes berhasil ditulis, tetapi file tes tidak terhapus.",
                        SecurityCenter.LiveCheck.FIX_NONE, ""));
                } catch (Exception e) {
                    try { probeFile.delete(); } catch (Exception ignored) {}
                    out.add(new SecurityCenter.LiveCheck.Item("Tulis Penyimpanan",
                        SecurityCenter.LiveCheck.STATUS_FAIL,
                        "Gagal tulis file tes: " + (e.getMessage() != null ? e.getMessage() : "tidak diketahui"),
                        SecurityCenter.LiveCheck.FIX_STORAGE, "Buka Pengaturan Aplikasi"));
                }
                uiHandler.post(new Runnable() {
                    @Override public void run() {
                        liveTestRunning = false;
                        if (activityDestroyed) return;
                        refreshLiveTestRows(out);
                        int passCount = 0;
                        for (SecurityCenter.LiveCheck.Item it : out) {
                            log(it.toLogLine());
                            if (SecurityCenter.LiveCheck.STATUS_PASS.equals(it.status)) passCount++;
                        }
                        if (liveTestStatusView != null) {
                            liveTestStatusView.setText("Selesai: " + passCount + "/" + out.size()
                                + " pemeriksaan lolos ("
                                + new java.text.SimpleDateFormat("HH:mm:ss", java.util.Locale.US)
                                    .format(new java.util.Date()) + ").");
                        }
                        if (liveTestRunBtn != null) {
                            liveTestRunBtn.setEnabled(true);
                            liveTestRunBtn.setText(Strings.t(SecurityCenter.LiveCheck.BTN_RUN_ALL));
                        }
                    }
                });
            }
        }).start();
    }

    private void testShizukuShell() {
        log("Menjalankan tes shell Shizuku: id ...");
        new Thread(new Runnable() {
            @Override public void run() {
                ShizukuHelper.Result r = ShizukuHelper.exec("id", 4000);
                String us = ShizukuHelper.pingUserServiceInfo();
                if (r.ok) {
                    log("[OK] Shizuku shell (id): " + r.summary() + (us != null ? (" | " + us) : ""));
                } else {
                    log("[GAGAL] Shizuku shell (id): " + r.summary());
                }
            }
        }).start();
    }

    // ==================== 9. GAME LAUNCHER ====================

    private Games.Profile resolveProfileForGame(Games.Game g) {
        String perGame = prefs.getString("game_prof_" + g.pkg, null);
        if (perGame != null) return resolveProfile(perGame);
        return resolveProfile(prefs.getString("active_profile", "seimbang"));
    }

    private void rebuildGameLauncher() {
        if (launcherBox == null) return;
        launcherBox.removeAllViews();
        final int buildGen = ++launcherBuildGen;
        List<Games.Game> allGames = GameStats.CustomGames.allLauncherGames(prefs);
        // v2.14.0 (No. 115): urutkan Nama (A-Z) atau Ukuran (terbesar dulu, yang belum terbaca di akhir).
        launcherBuiltWithSizeVersion = launcherSizeCacheVersion;
        if (launcherSortMode == 1) {
            Collections.sort(allGames, new Comparator<Games.Game>() {
                @Override public int compare(Games.Game a, Games.Game b) {
                    long sa = launcherSizeBytesByPkg.containsKey(a.pkg) ? launcherSizeBytesByPkg.get(a.pkg) : -1L;
                    long sb = launcherSizeBytesByPkg.containsKey(b.pkg) ? launcherSizeBytesByPkg.get(b.pkg) : -1L;
                    int c = Long.compare(sb, sa);
                    if (c != 0) return c;
                    return a.name.compareToIgnoreCase(b.name);
                }
            });
        } else {
            Collections.sort(allGames, new Comparator<Games.Game>() {
                @Override public int compare(Games.Game a, Games.Game b) {
                    return a.name.compareToIgnoreCase(b.name);
                }
            });
        }
        final Map<String, TextView> ramViewsByPkg = new HashMap<String, TextView>();
        final Map<String, TextView> sizeViewsByPkg = new HashMap<String, TextView>();
        final Map<String, TextView> dataViewsByPkg = new HashMap<String, TextView>();
        final Set<String> installedPkgs = new HashSet<String>();
        for (int i = 0; i < allGames.size(); i++) {
            final Games.Game g = allGames.get(i);
            SysStats.GamePkgInfo pkgInfo = SysStats.readGamePkgInfo(this, g.pkg);
            final boolean inst = pkgInfo.installed;
            if (inst) installedPkgs.add(g.pkg);
            final Games.Profile prof = resolveProfileForGame(g);

            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.VERTICAL);
            row.setPadding(dp(12), dp(12), dp(12), dp(12));
            GradientDrawable bg = new GradientDrawable();
            bg.setColor(inst ? ThemeSpec.SURFACE_RAISED : ThemeSpec.SUB_ROW);
            bg.setCornerRadius(dp(ThemeSpec.CORNER_BTN_DP));
            bg.setStroke(Math.max(1, dp(1)), ThemeSpec.HAIRLINE);
            row.setBackground(withRipple(bg, ThemeSpec.RIPPLE_GOLD));
            LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            rlp.setMargins(0, 0, 0, dp(ThemeSpec.SPACE_ITEM_DP));
            row.setLayoutParams(rlp);

            // Ketuk baris game langsung menjalankan urutan Main + Boost
            row.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) { playAndBoostGame(g); }
            });

            // v2.14.0 (No. 118): label dukungan 120fps di samping nama (Flash = 60 FPS, game lain tanpa label).
            String fpsLabel = Games.fpsSupportLabel(g.pkg);
            String titleText = g.name + (g.isCustom() ? " (Kustom)" : "")
                + (fpsLabel.isEmpty() ? "" : " · " + fpsLabel)
                + "  |  " + (inst ? "Terpasang" : "Belum terpasang");
            addText(row, titleText, inst ? C_GREEN : C_MUTED, ThemeSpec.TEXT_BODY_SP, false);

            String verLine = GameStats.formatGameVersionLine(pkgInfo.installed, pkgInfo.versionName, pkgInfo.lastUpdateTime);
            TextView verView = addText(row, "Versi: " + verLine, C_SECONDARY, ThemeSpec.TEXT_SMALL_SP, false);
            if (Build.VERSION.SDK_INT >= 21) verView.setFontFeatureSettings("tnum");

            long lastPlayedMs = prefs.getLong(GameStats.lastPlayedKey(g.pkg), 0L);
            TextView playedView = addText(row,
                "Terakhir dimainkan: " + GameStats.formatLastPlayedDate(lastPlayedMs),
                C_MUTED, ThemeSpec.TEXT_SMALL_SP, false);
            if (Build.VERSION.SDK_INT >= 21) playedView.setFontFeatureSettings("tnum");

            TextView ramView = addText(row, "RAM: " + GameStats.RAM_UNAVAILABLE,
                C_MUTED, ThemeSpec.TEXT_SMALL_SP, false);
            if (Build.VERSION.SDK_INT >= 21) ramView.setFontFeatureSettings("tnum");
            if (inst) ramViewsByPkg.put(g.pkg, ramView);

            // v2.14.0 (No. 115 ukuran game, No. 105 pemakaian data): diisi thread latar bersama RAM.
            TextView sizeView = addText(row, "Ukuran: —", C_MUTED, ThemeSpec.TEXT_SMALL_SP, false);
            if (Build.VERSION.SDK_INT >= 21) sizeView.setFontFeatureSettings("tnum");
            if (inst) sizeViewsByPkg.put(g.pkg, sizeView);
            TextView dataView = addText(row, "Data: —", C_MUTED, ThemeSpec.TEXT_SMALL_SP, false);
            if (Build.VERSION.SDK_INT >= 21) dataView.setFontFeatureSettings("tnum");
            if (inst) dataViewsByPkg.put(g.pkg, dataView);

            final TextView profLine = addText(row,
                "Profil: " + prof.label + " (" + prof.peakHz + "Hz)"
                    + (g.isCustom() ? " · tanpa patch FPS config" : ""),
                C_SECONDARY, ThemeSpec.TEXT_SMALL_SP, false);

            LinearLayout btns = new LinearLayout(this);
            btns.setOrientation(LinearLayout.HORIZONTAL);
            row.addView(btns);

            final String prefKey = "game_prof_" + g.pkg;
            final Button profBtn = new Button(this);
            profBtn.setAllCaps(false);
            profBtn.setTextSize(ThemeSpec.TEXT_SMALL_SP);
            profBtn.setMinHeight(dp(ThemeSpec.TOUCH_TARGET_MIN_DP));
            profBtn.setMinimumHeight(dp(ThemeSpec.TOUCH_TARGET_MIN_DP));
            profBtn.setText("Profil: " + prof.label);
            styleBtn(profBtn, BTN_CHARCOAL);
            LinearLayout.LayoutParams plp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            plp.setMargins(0, dp(ThemeSpec.SPACE_ITEM_DP), dp(ThemeSpec.SPACE_ITEM_DP), 0);
            profBtn.setLayoutParams(plp);
            profBtn.setPadding(dp(8), dp(8), dp(8), dp(8));
            profBtn.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    List<Games.Profile> all = CustomProfiles.allProfiles(prefs);
                    String cur = resolveProfileForGame(g).id;
                    int idx = 0;
                    for (int k = 0; k < all.size(); k++) {
                        if (all.get(k).id.equals(cur)) { idx = k; break; }
                    }
                    Games.Profile next = all.get((idx + 1) % all.size());
                    prefs.edit().putString(prefKey, next.id).apply();
                    profBtn.setText("Profil: " + next.label);
                    profLine.setText("Profil: " + next.label + " (" + next.peakHz + "Hz)"
                        + (g.isCustom() ? " · tanpa patch FPS config" : ""));
                    log("Profil " + g.name + " diset ke: " + next.label);
                }
            });
            btns.addView(profBtn);

            Button mainBoostBtn = new Button(this);
            mainBoostBtn.setAllCaps(false);
            mainBoostBtn.setTextSize(ThemeSpec.TEXT_SMALL_SP);
            mainBoostBtn.setMinHeight(dp(ThemeSpec.TOUCH_TARGET_MIN_DP));
            mainBoostBtn.setMinimumHeight(dp(ThemeSpec.TOUCH_TARGET_MIN_DP));
            mainBoostBtn.setText("Main + Boost");
            styleBtn(mainBoostBtn, inst ? BTN_GOLD : BTN_DISABLED);
            LinearLayout.LayoutParams mbLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1.2f);
            mbLp.setMargins(0, dp(ThemeSpec.SPACE_ITEM_DP), dp(ThemeSpec.SPACE_ITEM_DP), 0);
            mainBoostBtn.setLayoutParams(mbLp);
            mainBoostBtn.setPadding(dp(8), dp(8), dp(8), dp(8));
            mainBoostBtn.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) { playAndBoostGame(g); }
            });
            btns.addView(mainBoostBtn);

            Button plainBtn = new Button(this);
            plainBtn.setAllCaps(false);
            plainBtn.setTextSize(ThemeSpec.TEXT_SMALL_SP);
            plainBtn.setMinHeight(dp(ThemeSpec.TOUCH_TARGET_MIN_DP));
            plainBtn.setMinimumHeight(dp(ThemeSpec.TOUCH_TARGET_MIN_DP));
            plainBtn.setText("Buka Biasa");
            styleBtn(plainBtn, inst ? BTN_GOLD_OUTLINE : BTN_DISABLED);
            LinearLayout.LayoutParams plnLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            plnLp.setMargins(0, dp(ThemeSpec.SPACE_ITEM_DP), 0, 0);
            plainBtn.setLayoutParams(plnLp);
            plainBtn.setPadding(dp(8), dp(8), dp(8), dp(8));
            plainBtn.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) { launchGamePlain(g); }
            });
            btns.addView(plainBtn);

            if (g.isCustom()) {
                Button removeBtn = addBtn(row, "Hapus dari Launcher", BTN_CHARCOAL);
                removeBtn.setOnClickListener(new View.OnClickListener() {
                    @Override public void onClick(View v) {
                        List<GameStats.CustomGames.Entry> cur = GameStats.CustomGames.load(prefs);
                        GameStats.CustomGames.save(prefs, GameStats.CustomGames.removeEntry(cur, g.pkg));
                        GameStats.CustomGames.markDismissed(prefs, g.pkg);
                        log("[OK] Game kustom dihapus dari launcher: " + g.name);
                        rebuildGameLauncher();
                    }
                });
            }

            launcherBox.addView(row);
        }

        // Baca RAM PSS + ukuran + data game saat launcher direfresh saja (bukan polling tiap detik).
        if (!installedPkgs.isEmpty()) {
            new Thread(new Runnable() {
                @Override public void run() {
                    final Map<String, Integer> pssMap = SysStats.queryGamesRamPssKb(MainActivity.this, installedPkgs);
                    final Map<String, Long> sizeMap = new HashMap<String, Long>();
                    final Map<String, Boolean> sizeTotalMap = new HashMap<String, Boolean>();
                    final Map<String, Long> dataMap = new HashMap<String, Long>();
                    for (String pkg : installedPkgs) {
                        SysStats.GameSize.Result sz = SysStats.GameSize.queryGameSize(MainActivity.this, pkg);
                        sizeMap.put(pkg, sz.bytes);
                        sizeTotalMap.put(pkg, sz.isTotal);
                        dataMap.put(pkg, SysStats.GameDataUsage.readGameDataBytes(MainActivity.this, pkg));
                    }
                    uiHandler.post(new Runnable() {
                        @Override public void run() {
                            if (buildGen != launcherBuildGen || isFinishing() || isDestroyed()) return;
                            for (Map.Entry<String, TextView> e : ramViewsByPkg.entrySet()) {
                                Integer kb = pssMap.get(e.getKey());
                                String fmt = GameStats.formatGameRamPss(kb != null ? kb : 0);
                                e.getValue().setText("RAM: " + fmt);
                            }
                            boolean sizesChanged = false;
                            for (Map.Entry<String, TextView> e : sizeViewsByPkg.entrySet()) {
                                Long bytes = sizeMap.get(e.getKey());
                                Boolean isTotal = sizeTotalMap.get(e.getKey());
                                long b = bytes != null ? bytes : -1L;
                                boolean tot = isTotal != null && isTotal;
                                e.getValue().setText("Ukuran: " + SysStats.GameSize.formatSizeLine(b, tot));
                                Long prev = launcherSizeBytesByPkg.get(e.getKey());
                                Boolean prevTot = launcherSizeTotalByPkg.get(e.getKey());
                                if (prev == null || prev.longValue() != b
                                    || prevTot == null || prevTot.booleanValue() != tot) {
                                    launcherSizeBytesByPkg.put(e.getKey(), b);
                                    launcherSizeTotalByPkg.put(e.getKey(), tot);
                                    sizesChanged = true;
                                }
                            }
                            for (Map.Entry<String, TextView> e : dataViewsByPkg.entrySet()) {
                                Long bytes = dataMap.get(e.getKey());
                                long b = bytes != null ? bytes : -1L;
                                launcherDataBytesByPkg.put(e.getKey(), b);
                                e.getValue().setText("Data: " + SysStats.GameDataUsage.formatDataBytes(b)
                                    + " (" + SysStats.GameDataUsage.HONEST_LABEL + ")");
                            }
                            if (sizesChanged) launcherSizeCacheVersion++;
                            refreshStaleGamesUi();
                            if (launcherSortMode == 1
                                && launcherSizeCacheVersion != launcherBuiltWithSizeVersion) {
                                rebuildGameLauncher();
                            }
                        }
                    });
                }
            }).start();
        }
    }

    private void runJunkCleanBeforePlay(final Runnable onDone) {
        if (!ShizukuHelper.isGranted()) {
            log("[INFO] Bersihkan Sampah Sebelum Main: Shizuku tidak aktif — trim-caches dilewati, lanjut buka game.");
            onDone.run();
            return;
        }
        final long freeBefore = SysStats.readFreeStorageMb();
        new Thread(new Runnable() {
            @Override public void run() {
                ShizukuHelper.Result r = ShizukuHelper.exec("pm trim-caches 999999999999", 10000);
                final long freeAfter = SysStats.readFreeStorageMb();
                final long delta = (freeBefore >= 0 && freeAfter >= 0) ? (freeAfter - freeBefore) : 0;
                uiHandler.post(new Runnable() {
                    @Override public void run() {
                        if (r.ok) {
                            log("[OK] Bersihkan sampah sebelum main: storage bebas " + freeBefore + " MB -> " +
                                freeAfter + " MB (" + (delta >= 0 ? "+" : "") + delta + " MB).");
                        } else {
                            log("[GAGAL] Bersihkan sampah sebelum main: " + r.summary() + " — lanjut buka game.");
                        }
                        onDone.run();
                    }
                });
            }
        }).start();
    }

    private void startBoostFlow(final Games.Game g, final Intent launchIntent) {
        final int dpi = GameStats.DpiPerGame.loadDpi(prefs, g.pkg);
        if (dpi > 0) {
            new Thread(new Runnable() {
                @Override public void run() {
                    final String res = applyDpiOverride(g, dpi);
                    uiHandler.post(new Runnable() {
                        @Override public void run() {
                            log(res);
                            runBoostChain(g, launchIntent);
                        }
                    });
                }
            }).start();
        } else {
            runBoostChain(g, launchIntent);
        }
    }

    private String applyDpiOverride(Games.Game g, int dpi) {
        if (!ShizukuHelper.isGranted()) {
            return "[GAGAL] DPI per Game (" + g.name + "): Shizuku tidak aktif — DPI asli dipakai.";
        }
        ShizukuHelper.Result rCur = ShizukuHelper.exec("wm density", 4000);
        int[] parsed = GameStats.DpiPerGame.parseWmDensity(rCur.out);
        int physical = parsed[0];
        int override = parsed[1];
        if (physical < 0) {
            return "[GAGAL] DPI per Game (" + g.name + "): output 'wm density' tidak terbaca — DPI asli dipakai.";
        }
        if (override == dpi || (override < 0 && physical == dpi)) {
            prefs.edit()
                .putBoolean(GameStats.DpiPerGame.PREF_OVERRIDE_ACTIVE, true)
                .putInt(GameStats.DpiPerGame.PREF_ORIG_DENSITY, override)
                .putString(GameStats.DpiPerGame.PREF_OVERRIDE_PKG, g.pkg)
                .putInt(GameStats.DpiPerGame.PREF_OVERRIDE_DPI, dpi)
                .apply();
            return "[OK] DPI per Game (" + g.name + "): sudah " + dpi + " dpi.";
        }
        ShizukuHelper.Result rSet = ShizukuHelper.exec("wm density " + dpi, 4000);
        if (!rSet.ok) {
            return "[GAGAL] DPI per Game (" + g.name + "): 'wm density " + dpi + "' gagal (" + rSet.summary() + ") — DPI asli dipakai.";
        }
        prefs.edit()
            .putBoolean(GameStats.DpiPerGame.PREF_OVERRIDE_ACTIVE, true)
            .putInt(GameStats.DpiPerGame.PREF_ORIG_DENSITY, override)
            .putString(GameStats.DpiPerGame.PREF_OVERRIDE_PKG, g.pkg)
            .putInt(GameStats.DpiPerGame.PREF_OVERRIDE_DPI, dpi)
            .apply();
        return "[OK] DPI per Game (" + g.name + "): density diubah " + physical + " -> " + dpi + " dpi (pulih otomatis saat Stop Booster / game keluar).";
    }


    // Pengingat isi daya non-blocking sebelum main (No. 48): diam bila baterai tidak terbaca.
    private void checkLowBatteryReminderOnPlay() {
        SysStats.BatteryInfo bat = SysStats.readBattery(this);
        if (bat == null || bat.levelPct < 0) return;
        if (bat.levelPct < 30 && !bat.charging) {
            String msg = "Baterai " + bat.levelPct + "%, colok charger sebelum main";
            toast(msg);
            log("[INFO] Pengingat isi daya: " + msg);
            if (boostBatteryNoteView != null) {
                boostBatteryNoteView.setText(msg);
                boostBatteryNoteView.setVisibility(View.VISIBLE);
            }
        } else if (boostBatteryNoteView != null) {
            boostBatteryNoteView.setText("");
            boostBatteryNoteView.setVisibility(View.GONE);
        }
    }

    private void playAndBoostGame(final Games.Game g) {
        if (!isInstalled(g.pkg)) {
            log("[GAGAL] " + g.name + ": game belum terpasang — boost tidak dijalankan.");
            if (launcherStatus != null) {
                launcherStatus.setText(g.name + ": game belum terpasang");
                launcherStatus.setTextColor(C_RED);
            }
            toast(g.name + ": game belum terpasang");
            return;
        }
        final Intent launchIntent = getPackageManager().getLaunchIntentForPackage(g.pkg);
        if (launchIntent == null) {
            log("[GAGAL] " + g.name + ": game belum terpasang / tidak ada launcher activity — boost tidak dijalankan.");
            toast(g.name + ": tidak bisa dibuka");
            return;
        }
        checkLowBatteryReminderOnPlay();
        if (prefs.getBoolean(GameStats.JunkClean.PREF_ENABLED, false)) {
            runJunkCleanBeforePlay(new Runnable() {
                @Override public void run() { startBoostFlow(g, launchIntent); }
            });
            return;
        }
        startBoostFlow(g, launchIntent);
    }

    private void runBoostChain(final Games.Game g, final Intent launchIntent) {
        final Games.Profile prof = resolveProfileForGame(g);
        OverlayService.setBrightFullLock(this, true);
        log("=== Main + Boost: " + g.name + " (Profil: " + prof.label + ") ===");
        log("Langkah 1/5: Menerapkan profil " + prof.label + "...");
        applyProfile(prof, g.pkg, false, new Runnable() {
            @Override public void run() {
                log("Langkah 2/5: Menjalankan BOOST (kill app latar + trim-caches Shizuku bila ada)...");
                runBoost(g.pkg, new Runnable() {
                    @Override public void run() {
                        enableGameModeForBoost(prof, new Runnable() {
                            @Override public void run() {
                                // Simpan status game aktif sebelum overlay menyala agar judul panel langsung tampil
                                prefs.edit()
                                    .putString(OverlayService.PanelSpec.PREF_LAST_GAME, g.name)
                                    .putString(OverlayService.PanelSpec.PREF_LAST_PKG, g.pkg)
                                    .putString(OverlayService.PanelSpec.PREF_LAST_PROFILE, prof.label)
                                    .putString(OverlayService.PanelSpec.PREF_ACTIVE_GAME, g.name)
                                    .apply();

                                // Langkah 4/5: Nyalakan overlay FPS + tab tepi panel asisten in-game
                                if (Build.VERSION.SDK_INT < 23 || Settings.canDrawOverlays(MainActivity.this)) {
                                    try {
                                        sendOverlayService(OverlayService.ACTION_HUD_ASSISTANT_ON, true, null);
                                        log("[OK] Langkah 4/5: Overlay FPS (dengan verifikasi HUD) + tab tepi Asisten Game + kecerahan 255/255 dinyalakan (ketuk/geser tab 'GB' di tepi kanan saat main).");
                                    } catch (Exception e) {
                                        log("[GAGAL] Langkah 4/5: Overlay FPS/Asisten gagal dinyalakan: " + e.getMessage());
                                    }
                                } else {
                                    log("[GAGAL] Langkah 4/5: Overlay FPS & Asisten Game butuh izin 'Tampilkan di atas aplikasi lain' (aktifkan di bagian 5).");
                                }

                                // Langkah 5/5: Terapkan volume media per game (bila diatur) lalu buka game
                                String volMsg = OverlayService.applyMediaVolumeForGameSync(MainActivity.this, g.pkg, g.name);
                                if (volMsg != null && !volMsg.isEmpty()) log(volMsg);
                                refreshLastPlayedUi();
                                refreshOverlayUi();
                                String activeMsg = OverlayService.PanelSpec.formatActiveStatus(g.name);
                                try {
                                    launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                                    startActivity(launchIntent);
                                    long nowMs = System.currentTimeMillis();
                                    prefs.edit()
                                        .putLong(GameStats.PREF_SESSION_START_MS, nowMs)
                                        .putString(GameStats.PREF_SESSION_PKG, g.pkg)
                                        .putString(GameStats.PREF_SESSION_PROFILE, prof.label)
                                        .putLong(GameStats.lastPlayedKey(g.pkg), nowMs)
                                        .apply();
                                    if (GameStats.DpiPerGame.loadDpi(prefs, g.pkg) > 0
                                            || Automation.SystemBoost.isActive(MainActivity.this)) {
                                        Intent watch = new Intent(MainActivity.this, OverlayService.class);
                                        watch.setAction(OverlayService.ACTION_IPAD_WATCH_START);
                                        watch.putExtra(OverlayService.EXTRA_GAME_PKG, g.pkg);
                                        try { startService(watch); } catch (Exception ignored) {}
                                    }
                                    log("[OK] Langkah 5/5: Membuka " + g.name + " (" + g.pkg + "). " + activeMsg + ".");
                                    toast(activeMsg);
                                } catch (Exception e) {
                                    log("[GAGAL] Langkah 5/5: Gagal membuka " + g.name + ": " + e.getMessage());
                                    toast("Gagal membuka " + g.name);
                                }
                            }
                        });
                    }
                });
            }
        });
    }
    private void launchGamePlain(final Games.Game g) {
        if (!isInstalled(g.pkg)) {
            log("[GAGAL] " + g.name + ": game belum terpasang.");
            toast(g.name + ": game belum terpasang");
            return;
        }
        Intent i = getPackageManager().getLaunchIntentForPackage(g.pkg);
        if (i == null) {
            log("[GAGAL] " + g.name + ": tidak menemukan launcher activity untuk " + g.pkg);
            return;
        }
        try {
            long nowMs = System.currentTimeMillis();
            prefs.edit()
                .putString(OverlayService.PanelSpec.PREF_LAST_GAME, g.name)
                .putString(OverlayService.PanelSpec.PREF_LAST_PKG, g.pkg)
                .putString(OverlayService.PanelSpec.PREF_LAST_PROFILE, "Buka Biasa")
                .putLong(GameStats.lastPlayedKey(g.pkg), nowMs)
                .apply();
            refreshLastPlayedUi();
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(i);
            log("[OK] Buka Biasa: membuka " + g.name + " (" + g.pkg + ") tanpa auto-boost.");
        } catch (Exception e) {
            log("[GAGAL] Buka Biasa " + g.name + ": " + e.getMessage());
        }
    }

    // ==================== 8. FPS UNLOCK (REUSE fps-unlock-120) ====================

    private void rebuildFpsUnlockControls() {
        fpsActionBox.removeAllViews();
        final int idx = selectedFpsGameIdx;
        final Games.Game g = Games.LIST[idx];
        lastChosenFps = Games.clampFpsForGame(g, g.isFlash() ? 60 : 120);

        StringBuilder info = new StringBuilder();
        info.append("Paket: ").append(g.pkg).append("  •  Metode: ").append(g.method).append("\n");
        info.append(g.note).append("\n");
        info.append("Di game: ").append(g.ingame);
        if (!g.configPath.startsWith("-")) info.append("\nFile: Android/data/").append(g.pkg).append("/").append(g.configPath);
        fpsGameInfo.setText(info.toString());

        if (g.method.equals("CONFIG")) {
            addBtn(fpsActionBox, "1. Pilih Folder Game (SAF)", BTN_CHARCOAL).setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) { pickFolder(idx); }
            });
            addBtn(fpsActionBox, "1b. Export UserCustom.ini ke Download/FPSUnlock120", BTN_GOLD_OUTLINE).setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) { exportToDownload(idx, lastChosenFps); }
            });
            addBtn(fpsActionBox, "1c. Salin Perintah LADB", BTN_CHARCOAL).setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) { copyLadb(idx, lastChosenFps); }
            });

            if (g.isFlash()) {
                // JUJUR: Flash dikunci 60fps resmi — HANYA tawarkan 60 FPS STABIL.
                addBtn(fpsActionBox, "2. Terapkan 60 FPS Stabil (Flash dikunci 60 FPS)", BTN_GOLD)
                    .setOnClickListener(new View.OnClickListener() {
                        @Override public void onClick(View v) { unlockFps(idx, 60); }
                    });
            } else {
                addBtn(fpsActionBox, "2. Unlock 120 FPS (Risiko ban — tes akun cadangan)", BTN_DANGER)
                    .setOnClickListener(new View.OnClickListener() {
                        @Override public void onClick(View v) { unlockFps(idx, 120); }
                    });
                addBtn(fpsActionBox, "Unlock 90 FPS (Lebih stabil & dingin)", BTN_GOLD)
                    .setOnClickListener(new View.OnClickListener() {
                        @Override public void onClick(View v) { unlockFps(idx, 90); }
                    });
                addBtn(fpsActionBox, "60 FPS Stabil (Ringan & hemat)", BTN_GOLD_OUTLINE)
                    .setOnClickListener(new View.OnClickListener() {
                        @Override public void onClick(View v) { unlockFps(idx, 60); }
                    });
            }

            addBtn(fpsActionBox, "Restore / Kembalikan Config Asli", BTN_CHARCOAL).setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) { restoreConfig(idx); }
            });
        } else {
            if (g.method.equals("ASSET")) {
                addBtn(fpsActionBox, "Pilih Folder Assets (SAF)", BTN_CHARCOAL).setOnClickListener(new View.OnClickListener() {
                    @Override public void onClick(View v) { pickFolder(idx); }
                });
            }
            addBtn(fpsActionBox, "Terapkan 120Hz + Game Driver untuk " + g.name, BTN_GOLD).setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) { unlockFps(idx, 120); }
            });
        }
    }

    private void pickFolder(int idx) {
        pendingSafGameIdx = idx;
        log("PENTING: jangan berhenti di root Android/data (diblokir Android 14/15). Masuk sampai subfolder Config/Android milik " + Games.LIST[idx].pkg + " lalu pilih 'Pakai folder ini'.");
        Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE);
        i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_WRITE_URI_PERMISSION
            | Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION | Intent.FLAG_GRANT_PREFIX_URI_PERMISSION);
        try { startActivityForResult(i, REQ_TREE); }
        catch (Exception e) { log("[GAGAL] Buka pemilih folder SAF: " + e.getMessage()); }
    }

    @Override
    protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);
        if (req == REQ_IMPORT_PROFILE) {
            if (res == RESULT_OK && data != null && data.getData() != null) {
                importProfilesFromUri(data.getData());
            } else {
                log("[INFO] Impor profil dibatalkan oleh pengguna.");
            }
            return;
        }
        if (req == REQ_TREE && res == RESULT_OK && data != null && data.getData() != null) {
            Uri tree = data.getData();
            try {
                getContentResolver().takePersistableUriPermission(tree,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_WRITE_URI_PERMISSION);
            } catch (Exception ignored) {}
            if (pendingSafGameIdx >= 0 && pendingSafGameIdx < Games.LIST.length) {
                Games.Game g = Games.LIST[pendingSafGameIdx];
                prefs.edit().putString("tree_" + g.pkg, tree.toString()).apply();
                log("[OK] Folder SAF tersimpan untuk " + g.name + ": " + tree);
            }
        } else if (req == REQ_MEDIA_PROJECTION) {
            int target = pendingProjectionTarget;
            pendingProjectionTarget = PROJ_TARGET_NONE;
            if (target == PROJ_TARGET_RECORD) {
                if (res == RESULT_OK && data != null) {
                    startScreenRecordingService(res, data);
                } else {
                    log("[INFO] Izin tangkap layar untuk Rekam Layar dibatalkan oleh pengguna.");
                    toast("Izin rekam layar dibatalkan");
                }
                return;
            }
            if (target == PROJ_TARGET_CALIBRATE) {
                if (res == RESULT_OK && data != null) {
                    startRadarCalibrationService(res, data);
                } else {
                    log("[INFO] Izin tangkap layar untuk Kalibrasi Sound Radar dibatalkan oleh pengguna.");
                    toast("Izin kalibrasi dibatalkan");
                    refreshRadarCalibrationUi();
                }
                return;
            }
            if (AppGuard.isLockedFeatureBlocked()) {
                log("[DITOLAK] Build tidak terverifikasi atau debugger aktif, permintaan MediaProjection diabaikan.");
                return;
            }
            if (res == RESULT_OK && data != null) {
                if (target == PROJ_TARGET_RADAR) {
                    startSoundRadarService(res, data);
                }
            } else {
                log("[INFO] Izin tangkap layar (MediaProjection) dibatalkan oleh pengguna.");
                toast("Izin tangkap layar dibatalkan");
                refreshSoundRadarUi();
            }
        }
    }

    // Fitur v2.10.0: rekam layar panel, Quick Settings tile, kalibrasi radar, dan riwayat notifikasi.

    private void requestScreenRecordingFromPanel() {
        if (OverlayService.screenRecordingRunning) return;
        if (OverlayService.hasActiveMediaProjection) {
            startScreenRecordingService(0, null);
            return;
        }
        MediaProjectionManager mpm = (MediaProjectionManager) getSystemService(Context.MEDIA_PROJECTION_SERVICE);
        if (mpm == null) {
            log("[GAGAL] MediaProjectionManager tidak tersedia untuk Rekam Layar.");
            toast("MediaProjection tidak tersedia");
            return;
        }
        try {
            pendingProjectionTarget = PROJ_TARGET_RECORD;
            log("Meminta izin tangkap layar (MediaProjection) untuk Rekam Layar...");
            startActivityForResult(mpm.createScreenCaptureIntent(), REQ_MEDIA_PROJECTION);
        } catch (Exception e) {
            pendingProjectionTarget = PROJ_TARGET_NONE;
            log("[GAGAL] Buka dialog izin MediaProjection (Rekam Layar): " + e.getMessage());
            toast("Gagal buka dialog izin layar");
        }
    }

    private void startScreenRecordingService(int resCode, Intent mpData) {
        Intent svc = new Intent(this, OverlayService.class);
        svc.setAction(OverlayService.ACTION_RECORD_START);
        if (mpData != null) {
            svc.putExtra(OverlayService.EXTRA_PROJECTION_CODE, resCode);
            svc.putExtra(OverlayService.EXTRA_PROJECTION_DATA, mpData);
        }
        try {
            if (Build.VERSION.SDK_INT >= 26) startForegroundService(svc);
            else startService(svc);
            log(mpData == null
                ? "[OK] Reuse sesi MediaProjection aktif untuk Rekam Layar."
                : "[OK] Izin MediaProjection diberikan, memulai Rekam Layar...");
        } catch (Exception e) {
            log("[GAGAL] Mulai layanan Rekam Layar: " + e.getMessage());
            toast("Gagal mulai rekam layar");
        }
    }

    private void startSoundRadarCalibrationFlow() {
        if (OverlayService.radarCalibRunning) return;
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
            log("[GAGAL] Kalibrasi Sound Radar butuh Android 10 (API 29) ke atas.");
            toast("Butuh Android 10 ke atas");
            return;
        }
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            log("Meminta izin RECORD_AUDIO untuk tes AudioPlaybackCapture (tanpa mikrofon)...");
            requestPermissions(new String[] { Manifest.permission.RECORD_AUDIO }, REQ_AUDIO_CALIB);
            return;
        }
        launchCalibrationAfterAudioPerm();
    }

    private void launchCalibrationAfterAudioPerm() {
        if (OverlayService.hasActiveMediaProjection) {
            startRadarCalibrationService(0, null);
            return;
        }
        MediaProjectionManager mpm = (MediaProjectionManager) getSystemService(Context.MEDIA_PROJECTION_SERVICE);
        if (mpm == null) {
            log("[GAGAL] MediaProjectionManager tidak tersedia untuk Kalibrasi Sound Radar.");
            toast("MediaProjection tidak tersedia");
            return;
        }
        try {
            pendingProjectionTarget = PROJ_TARGET_CALIBRATE;
            log("Meminta izin MediaProjection untuk Kalibrasi Sound Radar...");
            startActivityForResult(mpm.createScreenCaptureIntent(), REQ_MEDIA_PROJECTION);
        } catch (Exception e) {
            pendingProjectionTarget = PROJ_TARGET_NONE;
            log("[GAGAL] Buka dialog izin MediaProjection (Kalibrasi): " + e.getMessage());
            toast("Gagal buka dialog izin layar");
        }
    }

    private void startRadarCalibrationService(int resCode, Intent mpData) {
        Intent svc = new Intent(this, OverlayService.class);
        svc.setAction(OverlayService.ACTION_SOUND_RADAR_CALIBRATE);
        if (mpData != null) {
            svc.putExtra(OverlayService.EXTRA_PROJECTION_CODE, resCode);
            svc.putExtra(OverlayService.EXTRA_PROJECTION_DATA, mpData);
        }
        try {
            if (Build.VERSION.SDK_INT >= 26) startForegroundService(svc);
            else startService(svc);
            toast("Mengukur audio internal (~3 detik)...");
        } catch (Exception e) {
            log("[GAGAL] Mulai Kalibrasi Sound Radar: " + e.getMessage());
            toast("Gagal mulai kalibrasi");
        }
        refreshRadarCalibrationUi();
        uiHandler.postDelayed(new Runnable() {
            @Override public void run() {
                if (activityDestroyed) return;
                drainOverlayLogs();
                refreshRadarCalibrationUi();
                refreshSoundRadarUi();
            }
        }, 3300L);
    }

    private void refreshRadarCalibrationUi() {
        if (radarCalibStatusView == null || prefs == null) return;
        boolean running = OverlayService.radarCalibRunning;
        if (radarCalibStartBtn != null) {
            radarCalibStartBtn.setEnabled(!running);
            radarCalibStartBtn.setText(running ? "Mengukur audio (~3 dtk)..." : Strings.t(SoundRadarEngine.Calibration.BTN_START));
            styleBtn(radarCalibStartBtn, running ? BTN_DISABLED : BTN_GOLD_OUTLINE);
        }
        if (running) {
            radarCalibStatusView.setText("Status: Mengukur energi RMS audio internal (~3 detik). Putar audio game atau media sekarang.");
            radarCalibStatusView.setTextColor(C_GOLD_GLOW);
            if (radarCalibApplyBtn != null) radarCalibApplyBtn.setVisibility(View.GONE);
            return;
        }
        long testedMs = prefs.getLong(SoundRadarEngine.Calibration.PREF_LAST_TIME_MS, 0L);
        String status = prefs.getString(SoundRadarEngine.Calibration.PREF_LAST_STATUS, "");
        String summary = prefs.getString(SoundRadarEngine.Calibration.PREF_LAST_SUMMARY, "");
        float recSens = prefs.getFloat(SoundRadarEngine.Calibration.PREF_LAST_REC_SENS, -1f);

        if (testedMs <= 0L || summary.isEmpty()) {
            radarCalibStatusView.setText("Belum pernah dikalibrasi. Ketuk Mulai Kalibrasi saat audio game atau media sedang berbunyi.");
            radarCalibStatusView.setTextColor(C_MUTED);
            if (radarCalibApplyBtn != null) radarCalibApplyBtn.setVisibility(View.GONE);
            return;
        }
        String ts = SoundRadarEngine.Calibration.formatTimestamp(testedMs);
        radarCalibStatusView.setText("Tes terakhir (" + ts + "):\n" + summary);
        if (SoundRadarEngine.Calibration.STATUS_OK.equals(status)) {
            radarCalibStatusView.setTextColor(C_GREEN);
            if (radarCalibApplyBtn != null) {
                if (recSens > 0f) {
                    radarCalibApplyBtn.setVisibility(View.VISIBLE);
                    radarCalibApplyBtn.setText(Strings.t(SoundRadarEngine.Calibration.BTN_APPLY_REC)
                        + " (" + Math.round(recSens * 100f) + "%)");
                } else {
                    radarCalibApplyBtn.setVisibility(View.GONE);
                }
            }
        } else {
            radarCalibStatusView.setTextColor(C_RED);
            if (radarCalibApplyBtn != null) radarCalibApplyBtn.setVisibility(View.GONE);
        }
    }

    private void applyCalibratedSensitivity() {
        if (prefs == null) return;
        float rec = prefs.getFloat(SoundRadarEngine.Calibration.PREF_LAST_REC_SENS, -1f);
        if (rec <= 0f) return;
        float clamped = SoundRadarEngine.Spec.clampSensitivity(rec);
        prefs.edit().putFloat(SoundRadarEngine.Spec.PREF_SENSITIVITY, clamped).apply();
        if (soundRadarSensSeek != null) {
            soundRadarSensSeek.setProgress(SoundRadarEngine.Spec.sensitivityToProgress(clamped));
        }
        if (OverlayService.soundRadarRunning) {
            Intent cfg = new Intent(this, OverlayService.class);
            cfg.setAction(OverlayService.ACTION_SOUND_RADAR_CONFIG);
            cfg.putExtra(OverlayService.EXTRA_RADAR_SENSITIVITY, clamped);
            try { startService(cfg); } catch (Exception ignored) {}
        }
        int pct = Math.round(clamped * 100f);
        refreshSoundRadarUi();
        log("[OK] Sensitivitas Sound Radar diterapkan dari kalibrasi: " + pct + "%.");
        toast("Sensitivitas Sound Radar diset ke " + pct + "%");
    }

    private void refreshQsTileUi() {
        if (qsTileStatusView == null || prefs == null) return;
        boolean active = BoostTileService.Spec.isBoosterActive(
            prefs.getBoolean("gm_active", false),
            OverlayService.hudRunning,
            OverlayService.assistantRunning);
        String activeGame = prefs.getString(OverlayService.PanelSpec.PREF_ACTIVE_GAME, "");
        String lastGame = prefs.getString(OverlayService.PanelSpec.PREF_LAST_GAME, "");
        String sub = BoostTileService.Spec.formatSubtitle(active, activeGame, lastGame);
        String apiNote = Build.VERSION.SDK_INT >= 33
            ? "Android 13+ mendukung dialog tambah tile langsung."
            : ("Android di bawah 13: " + BoostTileService.Spec.MANUAL_GUIDE);
        qsTileStatusView.setText("Status tile: " + (active ? "Aktif" : "Tidak aktif") + " (" + sub + ")\n" + apiNote);
        qsTileStatusView.setTextColor(active ? C_GREEN : C_TEXT);
    }

    private void requestAddBoostTile() {
        if (Build.VERSION.SDK_INT >= 33) {
            try {
                StatusBarManager sbm = (StatusBarManager) getSystemService(Context.STATUS_BAR_SERVICE);
                if (sbm != null) {
                    int iconRes = getResources().getIdentifier("ic_qs_boost", "drawable", getPackageName());
                    Icon icon = Icon.createWithResource(this,
                        iconRes != 0 ? iconRes : android.R.drawable.ic_menu_manage);
                    sbm.requestAddTileService(
                        new ComponentName(this, BoostTileService.class),
                        BoostTileService.Spec.TILE_LABEL,
                        icon,
                        getMainExecutor(),
                        new Consumer<Integer>() {
                            @Override public void accept(Integer result) {
                                if (activityDestroyed) return;
                                int code = result != null ? result : -1;
                                String msg;
                                if (code == StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ADDED) {
                                    msg = "Tile LingXuan Boost ditambahkan ke panel cepat.";
                                } else if (code == StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ALREADY_ADDED) {
                                    msg = "Tile LingXuan Boost sudah ada di panel cepat.";
                                } else if (code == StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_NOT_ADDED) {
                                    msg = "Penambahan tile dibatalkan. " + BoostTileService.Spec.MANUAL_GUIDE;
                                } else {
                                    msg = "Permintaan tile tidak diproses sistem (kode " + code + "). " + BoostTileService.Spec.MANUAL_GUIDE;
                                }
                                log("[TILE] " + msg);
                                toast(msg);
                                refreshQsTileUi();
                            }
                        });
                    return;
                }
            } catch (Throwable t) {
                log("[TILE] requestAddTileService tidak tersedia (" + t.getMessage() + "), menampilkan panduan manual.");
            }
        }
        showAnimatedDialog(new AlertDialog.Builder(this)
            .setTitle(BoostTileService.Spec.CARD_TITLE)
            .setMessage(BoostTileService.Spec.MANUAL_GUIDE)
            .setPositiveButton("Mengerti", null)
            .create());
    }

    private void openNotificationListenerSettings() {
        try {
            startActivity(new Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS));
            log("Membuka pengaturan Akses Notifikasi untuk Riwayat Notifikasi Diblokir.");
        } catch (Exception e) {
            log("[GAGAL] Buka pengaturan Akses Notifikasi: " + e.getMessage());
            toast("Buka Pengaturan > Akses Notifikasi secara manual");
        }
    }

    private void clearBlockedNotifHistory() {
        GameNotificationListener.clearHistory(this);
        log("[OK] Riwayat notifikasi yang diblokir telah dihapus.");
        toast("Riwayat notifikasi dihapus");
        refreshNotifHistoryUi();
    }

    private void refreshNotifHistoryUi() {
        if (notifHistStatusView == null || notifHistListBox == null) return;
        boolean granted = GameNotificationListener.isAccessGranted(this);
        List<GameNotificationListener.Spec.Entry> entries = GameNotificationListener.loadHistory(this);
        notifHistStatusView.setText(granted
            ? ("Izin Akses Notifikasi: Aktif · Tercatat " + entries.size() + "/" + GameNotificationListener.Spec.MAX_ENTRIES)
            : "Izin Akses Notifikasi: Belum diizinkan");
        notifHistStatusView.setTextColor(granted ? C_GREEN : C_GOLD_GLOW);
        if (notifHistClearBtn != null) {
            boolean hasItems = !entries.isEmpty();
            notifHistClearBtn.setEnabled(hasItems);
            styleBtn(notifHistClearBtn, hasItems ? BTN_CHARCOAL : BTN_DISABLED);
        }
        notifHistListBox.removeAllViews();
        if (!granted) {
            addText(notifHistListBox, GameNotificationListener.Spec.EMPTY_NO_PERMISSION, C_MUTED, ThemeSpec.TEXT_SMALL_SP, false);
            return;
        }
        if (entries.isEmpty()) {
            addText(notifHistListBox, GameNotificationListener.Spec.EMPTY_NO_DATA, C_MUTED, ThemeSpec.TEXT_SMALL_SP, false);
            return;
        }
        for (int i = 0; i < entries.size(); i++) {
            GameNotificationListener.Spec.Entry e = entries.get(i);
            TextView row = new TextView(this);
            row.setText(GameNotificationListener.Spec.formatEntry(e));
            row.setTextSize(ThemeSpec.TEXT_SMALL_SP);
            row.setTextColor(C_TEXT);
            applyTabularNums(row);
            row.setPadding(dp(8), dp(8), dp(8), dp(8));
            GradientDrawable rBg = new GradientDrawable();
            rBg.setColor(ThemeSpec.SUB_ROW);
            rBg.setCornerRadius(dp(ThemeSpec.CORNER_SMALL_DP));
            rBg.setStroke(Math.max(1, dp(1)), ThemeSpec.HAIRLINE);
            row.setBackground(rBg);
            LinearLayout.LayoutParams rLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            rLp.setMargins(0, dp(4), 0, 0);
            notifHistListBox.addView(row, rLp);
        }
    }

    // Panduan Fitur v2.11.0 (panel ke-6, tanpa mengubah 5 menu sidebar).

    private void buildGuidePanel(LinearLayout parent) {
        if (expandedGuideKeys.isEmpty()) {
            expandedGuideKeys.add("perm_restricted");
        }

        LinearLayout headerRow = new LinearLayout(this);
        headerRow.setOrientation(LinearLayout.HORIZONTAL);
        headerRow.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams hLp = new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        hLp.setMargins(0, 0, 0, dp(ThemeSpec.SPACE_GROUP_DP));
        headerRow.setLayoutParams(hLp);

        Button backBtn = new Button(this);
        backBtn.setText(Strings.t(FeatureGuide.BTN_BACK));
        backBtn.setAllCaps(false);
        backBtn.setTextSize(ThemeSpec.TEXT_BODY_SP);
        backBtn.setMinHeight(dp(ThemeSpec.TOUCH_TARGET_MIN_DP));
        backBtn.setMinimumHeight(dp(ThemeSpec.TOUCH_TARGET_MIN_DP));
        backBtn.setPadding(dp(16), dp(8), dp(16), dp(8));
        styleBtn(backBtn, BTN_CHARCOAL);
        LinearLayout.LayoutParams bLp = new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        bLp.setMargins(0, 0, dp(ThemeSpec.SPACE_CARD_PAD_DP), 0);
        backBtn.setLayoutParams(bLp);
        backBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { closeGuidePanel(); }
        });
        headerRow.addView(backBtn);

        TextView titleView = new TextView(this);
        titleView.setText(Strings.t(FeatureGuide.TITLE));
        titleView.setTextSize(ThemeSpec.TEXT_APP_TITLE_SP);
        titleView.setTypeface(typefaceMedium(true));
        titleView.setTextColor(C_TEXT);
        titleView.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        headerRow.addView(titleView);

        guideCountView = new TextView(this);
        guideCountView.setTextSize(ThemeSpec.TEXT_SMALL_SP);
        guideCountView.setTypeface(Typeface.MONOSPACE);
        applyTabularNums(guideCountView);
        guideCountView.setTextColor(C_MUTED);
        guideCountView.setPadding(dp(8), 0, 0, 0);
        headerRow.addView(guideCountView);
        parent.addView(headerRow);

        LinearLayout searchRow = new LinearLayout(this);
        searchRow.setOrientation(LinearLayout.HORIZONTAL);
        searchRow.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams srLp = new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        srLp.setMargins(0, 0, 0, dp(ThemeSpec.SPACE_GROUP_DP));
        searchRow.setLayoutParams(srLp);

        guideSearchInput = new EditText(this);
        guideSearchInput.setHint(Strings.t(FeatureGuide.SEARCH_HINT));
        guideSearchInput.setTextSize(ThemeSpec.TEXT_BODY_SP);
        guideSearchInput.setTextColor(C_TEXT);
        guideSearchInput.setHintTextColor(C_MUTED);
        guideSearchInput.setSingleLine(true);
        guideSearchInput.setMinHeight(dp(ThemeSpec.TOUCH_TARGET_MIN_DP));
        guideSearchInput.setMinimumHeight(dp(ThemeSpec.TOUCH_TARGET_MIN_DP));
        guideSearchInput.setPadding(dp(ThemeSpec.SPACE_CARD_PAD_DP), dp(8), dp(ThemeSpec.SPACE_CARD_PAD_DP), dp(8));
        GradientDrawable searchBg = new GradientDrawable();
        searchBg.setColor(ThemeSpec.SUB_ROW);
        searchBg.setCornerRadius(dp(ThemeSpec.CORNER_BTN_DP));
        searchBg.setStroke(Math.max(1, dp(1)), ThemeSpec.HAIRLINE);
        guideSearchInput.setBackground(searchBg);
        guideSearchInput.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        guideSearchInput.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}
            @Override public void afterTextChanged(Editable s) { rebuildGuideList(); }
        });
        searchRow.addView(guideSearchInput);

        guideClearSearchBtn = new Button(this);
        guideClearSearchBtn.setText(Strings.t("Hapus"));
        guideClearSearchBtn.setAllCaps(false);
        guideClearSearchBtn.setTextSize(ThemeSpec.TEXT_SMALL_SP);
        guideClearSearchBtn.setMinHeight(dp(ThemeSpec.TOUCH_TARGET_MIN_DP));
        guideClearSearchBtn.setMinimumHeight(dp(ThemeSpec.TOUCH_TARGET_MIN_DP));
        guideClearSearchBtn.setPadding(dp(12), dp(8), dp(12), dp(8));
        styleBtn(guideClearSearchBtn, BTN_CHARCOAL);
        LinearLayout.LayoutParams cLp = new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        cLp.setMargins(dp(ThemeSpec.SPACE_ITEM_DP), 0, 0, 0);
        guideClearSearchBtn.setLayoutParams(cLp);
        guideClearSearchBtn.setVisibility(View.GONE);
        guideClearSearchBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                if (guideSearchInput != null) guideSearchInput.setText("");
            }
        });
        searchRow.addView(guideClearSearchBtn);
        parent.addView(searchRow);

        guidePermCard = card(parent, FeatureGuide.PERM_SECTION_TITLE);
        LinearLayout.LayoutParams permLp = (LinearLayout.LayoutParams) guidePermCard.getLayoutParams();
        if (permLp != null) {
            permLp.setMargins(0, 0, 0, dp(ThemeSpec.SPACE_SECTION_DP));
            guidePermCard.setLayoutParams(permLp);
        }
        addText(guidePermCard,
            "Ketuk baris izin di bawah untuk melihat langkah pengaktifan. Di Android 13-16, aktifkan setelan terbatas lebih dulu untuk Akses Penggunaan dan Akses Notifikasi.",
            C_MUTED, ThemeSpec.TEXT_SMALL_SP, false);
        for (int i = 0; i < FeatureGuide.PERMISSION_GUIDES.size(); i++) {
            addGuidePermissionRow(guidePermCard, FeatureGuide.PERMISSION_GUIDES.get(i));
        }

        guideListHost = new LinearLayout(this);
        guideListHost.setOrientation(LinearLayout.VERTICAL);
        parent.addView(guideListHost, new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        rebuildGuideList();
    }

    private void addGuidePermissionRow(LinearLayout parent, final FeatureGuide.PermGuide perm) {
        final String key = perm.id;
        boolean expanded = expandedGuideKeys.contains(key);

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.VERTICAL);
        row.setMinimumHeight(dp(ThemeSpec.TOUCH_TARGET_MIN_DP));
        int pad = dp(ThemeSpec.SPACE_CARD_PAD_DP);
        row.setPadding(pad, pad, pad, pad);
        GradientDrawable rowBg = new GradientDrawable();
        rowBg.setColor(ThemeSpec.SUB_ROW);
        rowBg.setCornerRadius(dp(ThemeSpec.CORNER_BTN_DP));
        rowBg.setStroke(Math.max(1, dp(1)), ThemeSpec.HAIRLINE);
        row.setBackground(withRipple(rowBg, ThemeSpec.RIPPLE_GOLD));
        LinearLayout.LayoutParams rLp = new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        rLp.setMargins(0, 0, 0, dp(ThemeSpec.SPACE_ITEM_DP));
        row.setLayoutParams(rLp);

        LinearLayout head = new LinearLayout(this);
        head.setOrientation(LinearLayout.HORIZONTAL);
        head.setGravity(Gravity.CENTER_VERTICAL);
        row.addView(head);

        TextView title = new TextView(this);
        title.setText(Strings.t(perm.title));
        title.setTextSize(ThemeSpec.TEXT_BODY_SP);
        title.setTypeface(typefaceMedium(false));
        title.setTextColor(C_GOLD_GLOW);
        title.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        head.addView(title);

        final TextView mark = new TextView(this);
        mark.setText(expanded ? "-" : "+");
        mark.setTextSize(ThemeSpec.TEXT_BODY_SP);
        mark.setTypeface(Typeface.MONOSPACE);
        mark.setTextColor(C_GOLD);
        mark.setPadding(dp(8), 0, 0, 0);
        head.addView(mark);

        final TextView summary = new TextView(this);
        summary.setText(perm.summary);
        summary.setTextSize(ThemeSpec.TEXT_SMALL_SP);
        summary.setTextColor(C_MUTED);
        summary.setLineSpacing(dp(2), 1f);
        summary.setPadding(0, dp(4), 0, 0);
        if (!expanded) {
            summary.setMaxLines(1);
            summary.setEllipsize(TextUtils.TruncateAt.END);
        }
        row.addView(summary);

        final LinearLayout detail = new LinearLayout(this);
        detail.setOrientation(LinearLayout.VERTICAL);
        detail.setPadding(0, dp(ThemeSpec.SPACE_ITEM_DP), 0, 0);
        detail.setVisibility(expanded ? View.VISIBLE : View.GONE);

        View div = new View(this);
        div.setBackgroundColor(ThemeSpec.HAIRLINE);
        LinearLayout.LayoutParams dLp = new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, Math.max(1, dp(1)));
        dLp.setMargins(0, 0, 0, dp(ThemeSpec.SPACE_ITEM_DP));
        detail.addView(div, dLp);

        addText(detail, perm.steps, C_TEXT, ThemeSpec.TEXT_SMALL_SP, false);
        addText(detail, "Dipakai oleh: " + perm.usedBy, C_SECONDARY, ThemeSpec.TEXT_SMALL_SP, false);
        row.addView(detail);

        row.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                boolean nowOpen;
                if (expandedGuideKeys.contains(key)) {
                    expandedGuideKeys.remove(key);
                    nowOpen = false;
                } else {
                    expandedGuideKeys.add(key);
                    nowOpen = true;
                }
                animateGuideExpand(detail, mark, nowOpen);
                summary.setMaxLines(nowOpen ? Integer.MAX_VALUE : 1);
                summary.setEllipsize(nowOpen ? null : TextUtils.TruncateAt.END);
            }
        });
        parent.addView(row);
    }

    private void addGuideFeatureRow(LinearLayout parent, final FeatureGuide.Entry entry) {
        final String key = "feat:" + entry.group + ":" + entry.title;
        boolean expanded = expandedGuideKeys.contains(key);

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.VERTICAL);
        row.setMinimumHeight(dp(ThemeSpec.TOUCH_TARGET_MIN_DP));
        int pad = dp(ThemeSpec.SPACE_CARD_PAD_DP);
        row.setPadding(pad, pad, pad, pad);
        GradientDrawable rowBg = new GradientDrawable();
        rowBg.setColor(ThemeSpec.SUB_ROW);
        rowBg.setCornerRadius(dp(ThemeSpec.CORNER_BTN_DP));
        rowBg.setStroke(Math.max(1, dp(1)), ThemeSpec.HAIRLINE);
        row.setBackground(withRipple(rowBg, ThemeSpec.RIPPLE_GOLD));
        LinearLayout.LayoutParams rLp = new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        rLp.setMargins(0, 0, 0, dp(ThemeSpec.SPACE_ITEM_DP));
        row.setLayoutParams(rLp);

        LinearLayout head = new LinearLayout(this);
        head.setOrientation(LinearLayout.HORIZONTAL);
        head.setGravity(Gravity.CENTER_VERTICAL);
        row.addView(head);

        TextView title = new TextView(this);
        title.setText(Strings.t(entry.title));
        title.setTextSize(ThemeSpec.TEXT_BODY_SP);
        title.setTypeface(typefaceMedium(false));
        title.setTextColor(C_TEXT);
        title.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        head.addView(title);

        final TextView mark = new TextView(this);
        mark.setText(expanded ? "-" : "+");
        mark.setTextSize(ThemeSpec.TEXT_BODY_SP);
        mark.setTypeface(Typeface.MONOSPACE);
        mark.setTextColor(C_GOLD);
        mark.setPadding(dp(8), 0, 0, 0);
        head.addView(mark);

        final TextView desc = new TextView(this);
        desc.setText(entry.desc);
        desc.setTextSize(ThemeSpec.TEXT_SMALL_SP);
        desc.setTextColor(C_MUTED);
        desc.setLineSpacing(dp(2), 1f);
        desc.setPadding(0, dp(4), 0, 0);
        if (!expanded) {
            desc.setMaxLines(1);
            desc.setEllipsize(TextUtils.TruncateAt.END);
        }
        row.addView(desc);

        final LinearLayout detail = new LinearLayout(this);
        detail.setOrientation(LinearLayout.VERTICAL);
        detail.setPadding(0, dp(ThemeSpec.SPACE_ITEM_DP), 0, 0);
        detail.setVisibility(expanded ? View.VISIBLE : View.GONE);

        View div = new View(this);
        div.setBackgroundColor(ThemeSpec.HAIRLINE);
        LinearLayout.LayoutParams dLp = new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, Math.max(1, dp(1)));
        dLp.setMargins(0, 0, 0, dp(ThemeSpec.SPACE_ITEM_DP));
        detail.addView(div, dLp);

        addText(detail, "Cara pakai: " + entry.howTo, C_TEXT, ThemeSpec.TEXT_SMALL_SP, false);
        if (!entry.needs.isEmpty()) {
            addText(detail, "Butuh: " + entry.needs, C_GOLD_GLOW, ThemeSpec.TEXT_SMALL_SP, false);
        }
        if (!entry.limit.isEmpty()) {
            addText(detail, "Batasan: " + entry.limit, C_SECONDARY, ThemeSpec.TEXT_SMALL_SP, false);
        }
        row.addView(detail);

        row.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                boolean nowOpen;
                if (expandedGuideKeys.contains(key)) {
                    expandedGuideKeys.remove(key);
                    nowOpen = false;
                } else {
                    expandedGuideKeys.add(key);
                    nowOpen = true;
                }
                animateGuideExpand(detail, mark, nowOpen);
                desc.setMaxLines(nowOpen ? Integer.MAX_VALUE : 1);
                desc.setEllipsize(nowOpen ? null : TextUtils.TruncateAt.END);
            }
        });
        parent.addView(row);
    }

    private void animateGuideExpand(final View detail, final TextView mark, boolean nowOpen) {
        if (mark != null) mark.setText(nowOpen ? "-" : "+");
        if (detail == null) return;
        detail.animate().cancel();
        if (isMotionDisabled()) {
            detail.setAlpha(1f);
            detail.setTranslationY(0f);
            detail.setVisibility(nowOpen ? View.VISIBLE : View.GONE);
            return;
        }
        if (nowOpen) {
            detail.setVisibility(View.VISIBLE);
            detail.setAlpha(0f);
            detail.setTranslationY(-dpF(6f));
            detail.animate()
                .alpha(1f)
                .translationY(0f)
                .setDuration(ThemeSpec.MOTION_SHORT_MS)
                .setInterpolator(easeOut())
                .start();
        } else {
            detail.animate()
                .alpha(0f)
                .translationY(-dpF(4f))
                .setDuration(110L)
                .setInterpolator(easeOut())
                .withEndAction(new Runnable() {
                    @Override public void run() {
                        detail.setVisibility(View.GONE);
                        detail.setAlpha(1f);
                        detail.setTranslationY(0f);
                    }
                })
                .start();
        }
    }

    private void rebuildGuideList() {
        if (guideListHost == null) return;
        Editable ed = guideSearchInput != null ? guideSearchInput.getText() : null;
        String raw = ed != null ? ed.toString().trim() : "";
        boolean hasQuery = !raw.isEmpty();

        if (guideClearSearchBtn != null) {
            guideClearSearchBtn.setVisibility(hasQuery ? View.VISIBLE : View.GONE);
        }
        if (guidePermCard != null) {
            guidePermCard.setVisibility(hasQuery ? View.GONE : View.VISIBLE);
        }

        List<FeatureGuide.Entry> matched;
        if (!hasQuery) {
            matched = FeatureGuide.ALL;
        } else if (!Strings.isEnglish()) {
            matched = FeatureGuide.filterByQuery(raw);
        } else {
            String needle = raw.toLowerCase(Locale.US);
            matched = new ArrayList<FeatureGuide.Entry>();
            for (int i = 0; i < FeatureGuide.ALL.size(); i++) {
                FeatureGuide.Entry item = FeatureGuide.ALL.get(i);
                if (item.title.toLowerCase(Locale.US).contains(needle)
                        || Strings.t(item.title).toLowerCase(Locale.US).contains(needle)) {
                    matched.add(item);
                }
            }
        }

        if (guideCountView != null) {
            int total = FeatureGuide.ALL.size();
            String unit = Strings.isEnglish() ? "features" : "fitur";
            guideCountView.setText(hasQuery
                ? (matched.size() + " / " + total + " " + unit)
                : (total + " " + unit));
        }

        guideListHost.removeAllViews();
        if (matched.isEmpty()) {
            LinearLayout emptyBox = makeAngularBox(false, false);
            addText(emptyBox, Strings.t(FeatureGuide.SEARCH_EMPTY), C_MUTED, ThemeSpec.TEXT_BODY_SP, false);
            guideListHost.addView(emptyBox, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
            return;
        }

        for (int gIdx = 0; gIdx < FeatureGuide.GROUPS.size(); gIdx++) {
            FeatureGuide.Group grp = FeatureGuide.GROUPS.get(gIdx);
            List<FeatureGuide.Entry> items = FeatureGuide.entriesInGroup(grp.id, matched);
            if (items.isEmpty()) continue;
            LinearLayout grpCard = card(guideListHost, grp.title);
            for (int i = 0; i < items.size(); i++) {
                addGuideFeatureRow(grpCard, items.get(i));
            }
        }
    }

    private File exportToDownload(int idx, int fps) {
        Games.Game g = Games.LIST[idx];
        int safeFps = Games.clampFpsForGame(g, fps);
        if (!g.method.equals("CONFIG")) {
            log(g.name + ": tidak punya UserCustom.ini — cukup terapkan refresh rate + game driver.");
            return null;
        }
        FileOutputStream fos = null;
        try {
            File dir = new File(Environment.getExternalStoragePublicDirectory(
                Environment.DIRECTORY_DOWNLOADS), "FPSUnlock120/" + g.pkg);
            dir.mkdirs();
            File out = new File(dir, "UserCustom.ini");
            fos = new FileOutputStream(out);
            fos.write(Games.templateFor(safeFps).getBytes("UTF-8"));
            log("[OK] Export tersimpan: Download/FPSUnlock120/" + g.pkg + "/UserCustom.ini (" + safeFps + "fps).");
            return out;
        } catch (Exception e) {
            log("[GAGAL] Export ke Download: " + e.getMessage() + " — izinkan 'All Files Access'.");
            return null;
        } finally {
            if (fos != null) {
                try { fos.close(); } catch (Exception ignored) {}
            }
        }
    }

    private void copyLadb(int idx, int fps) {
        Games.Game g = Games.LIST[idx];
        int safeFps = Games.clampFpsForGame(g, fps);
        if (!g.method.equals("CONFIG")) {
            log(g.name + ": tidak perlu LADB config — cukup: settings put system peak_refresh_rate 120");
            return;
        }
        exportToDownload(idx, safeFps);
        String cmd = Games.ladbCommands(g, safeFps);
        try {
            ClipboardManager cm = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
            cm.setPrimaryClip(ClipData.newPlainText("LADB FPS Unlock", cmd));
        } catch (Exception ignored) {}
        log("=== PERINTAH LADB (" + g.name + ", " + safeFps + "fps) — disalin ke clipboard ===\n" + cmd);
        toast("Perintah LADB disalin ke clipboard");
    }

    private void unlockFps(int idx, int requestedFps) {
        Games.Game g = Games.LIST[idx];
        int fps = Games.clampFpsForGame(g, requestedFps);
        lastChosenFps = fps;
        Games.Profile p = g.isFlash() ? Games.profileById("seimbang") : Games.profileById("kompetisi");
        applyProfile(p, g.pkg, false, null);

        if (!g.method.equals("CONFIG")) {
            log(g.name + ": refresh rate + game driver diterapkan. Di game: " + g.ingame);
            return;
        }
        exportToDownload(idx, fps);
        String treeS = prefs.getString("tree_" + g.pkg, null);
        if (treeS == null) {
            log(g.name + ": file " + fps + "fps sudah di-export ke Download/FPSUnlock120/" + g.pkg +
                "/. Pilih subfolder Config/Android via SAF, atau salin manual lewat ZArchiver+Shizuku / LADB.");
            pickFolder(idx);
            return;
        }
        boolean ok = patchUserCustom(Uri.parse(treeS), g, fps);
        if (ok) {
            log("[OK] " + g.name + " patch " + fps + "fps BERHASIL. Tutup game lalu buka ulang, cek " + g.ingame);
        } else {
            log("[GAGAL] UserCustom.ini tidak ketemu di folder SAF. Buka game 1x dulu atau salin manual dari Download/FPSUnlock120/" + g.pkg + "/.");
        }
    }

    private boolean patchUserCustom(Uri tree, Games.Game g, int fps) {
        InputStream in = null;
        FileOutputStream fos = null;
        OutputStream out = null;
        try {
            Uri found = findFile(tree, "UserCustom.ini", 0);
            if (found == null) {
                log("UserCustom.ini belum ada di folder tersebut.");
                return false;
            }
            File backupDir = new File(getExternalFilesDir(null), "backup/" + g.pkg);
            backupDir.mkdirs();
            in = getContentResolver().openInputStream(found);
            if (in == null) throw new Exception("Tidak bisa membaca UserCustom.ini");
            ByteArrayOutputStream bos = new ByteArrayOutputStream();
            byte[] buf = new byte[4096];
            int n;
            while ((n = in.read(buf)) > 0) bos.write(buf, 0, n);
            in.close();
            in = null;
            fos = new FileOutputStream(new File(backupDir, "UserCustom.ini.bak"));
            fos.write(bos.toByteArray());
            fos.close();
            fos = null;
            log("[OK] Backup asli disimpan: " + backupDir + "/UserCustom.ini.bak");

            out = getContentResolver().openOutputStream(found, "wt");
            if (out == null) throw new Exception("Tidak bisa menulis UserCustom.ini");
            out.write(Games.templateFor(fps).getBytes("UTF-8"));
            out.close();
            out = null;
            return true;
        } catch (Exception e) {
            log("[GAGAL] Patch SAF: " + e.getMessage());
            return false;
        } finally {
            if (in != null) { try { in.close(); } catch (Exception ignored) {} }
            if (fos != null) { try { fos.close(); } catch (Exception ignored) {} }
            if (out != null) { try { out.close(); } catch (Exception ignored) {} }
        }
    }

    private Uri findFile(Uri parent, String target, int depth) throws Exception {
        if (depth > 6) return null;
        String docId = (depth == 0)
            ? DocumentsContract.getTreeDocumentId(parent)
            : DocumentsContract.getDocumentId(parent);
        Uri children = DocumentsContract.buildChildDocumentsUriUsingTree(parent, docId);
        Cursor c = getContentResolver().query(children,
            new String[] {
                DocumentsContract.Document.COLUMN_DOCUMENT_ID,
                DocumentsContract.Document.COLUMN_DISPLAY_NAME,
                DocumentsContract.Document.COLUMN_MIME_TYPE
            }, null, null, null);
        if (c == null) return null;
        ArrayList<Uri> dirs = new ArrayList<Uri>();
        Uri result = null;
        try {
            while (c.moveToNext()) {
                String id = c.getString(0), name = c.getString(1), mime = c.getString(2);
                Uri doc = DocumentsContract.buildDocumentUriUsingTree(parent, id);
                if (target.equals(name)) { result = doc; break; }
                if (DocumentsContract.Document.MIME_TYPE_DIR.equals(mime)) dirs.add(doc);
            }
        } finally { c.close(); }
        if (result != null) return result;
        for (Uri d : dirs) {
            Uri r = findFile(d, target, depth + 1);
            if (r != null) return r;
        }
        return null;
    }

    private void restoreConfig(int idx) {
        Games.Game g = Games.LIST[idx];
        FileInputStream in = null;
        OutputStream out = null;
        try {
            File bak = new File(getExternalFilesDir(null), "backup/" + g.pkg + "/UserCustom.ini.bak");
            if (!bak.exists()) {
                log("[GAGAL] Tidak ada backup untuk " + g.name + ".");
                return;
            }
            String treeS = prefs.getString("tree_" + g.pkg, null);
            if (treeS == null) {
                log("Pilih folder game SAF dulu untuk restore.");
                pickFolder(idx);
                return;
            }
            Uri found = findFile(Uri.parse(treeS), "UserCustom.ini", 0);
            if (found == null) {
                log("[GAGAL] UserCustom.ini tidak ketemu untuk restore.");
                return;
            }
            in = new FileInputStream(bak);
            out = getContentResolver().openOutputStream(found, "wt");
            if (out == null) throw new Exception("Tidak bisa menulis UserCustom.ini");
            byte[] buf = new byte[4096];
            int n;
            while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
            log("[OK] " + g.name + " dikembalikan ke UserCustom.ini asli.");
        } catch (Exception e) {
            log("[GAGAL] Restore: " + e.getMessage());
        } finally {
            if (in != null) { try { in.close(); } catch (Exception ignored) {} }
            if (out != null) { try { out.close(); } catch (Exception ignored) {} }
        }
    }

    private void requestAllFiles() {
        try {
            if (Build.VERSION.SDK_INT >= 30) {
                startActivity(new Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION));
                log("Buka Pengaturan > izinkan LingXuan mengelola semua file.");
            } else {
                log("Android versi ini tidak memerlukan All Files Access.");
            }
        } catch (Exception e) {
            log("[GAGAL] Buka pengaturan All Files Access: " + e.getMessage());
        }
    }

    private void showDataFixGuide() {
        log("=== PANDUAN ANDROID/DATA DI ANDROID 14/15 ===\n" +
            "Root Android/data memang diblokir Google ('Can't use this folder'). Jalan keluar:\n" +
            "1. SAF subfolder: masuk terus ke Android/data/<paket>/files/UE4Game/ShadowTrackerExtra/ShadowTrackerExtra/Saved/Config/Android baru ketuk 'Pakai folder ini'.\n" +
            "2. ZArchiver / MT Manager + Shizuku: ketuk '1b. Export ke Download', lalu salin Download/FPSUnlock120/<paket>/UserCustom.ini ke folder Config/Android.\n" +
            "3. LADB (tanpa PC): ketuk '1c. Salin Perintah LADB' lalu tempel dan jalankan di LADB.");
        toast("Panduan Android/data ditampilkan di Log bawah");
    }
}
