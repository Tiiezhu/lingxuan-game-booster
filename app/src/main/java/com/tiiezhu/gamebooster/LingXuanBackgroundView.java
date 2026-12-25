package com.tiiezhu.gamebooster;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Shader;
import android.os.Build;
import android.os.SystemClock;
import android.provider.Settings;
import android.view.View;

/**
 * Latar LingXuan (凌玄) v2.16:
 * Permukaan obsidian tunggal dengan gradasi nada netral halus plus debu emas sangat tipis khusus
 * saat panel Home terlihat (maks 12 partikel ringan). Berhenti total saat pindah panel, aplikasi
 * di latar, Reduced Motion aktif, atau profil Kompetisi (0.0x) aktif.
 */
public class LingXuanBackgroundView extends View {

    /** Palet & konstanta murni Java agar bisa diverifikasi SelfCheck tanpa android.jar. */
    public static final class Spec {
        public static final String BRAND_TITLE = "LingXuan 凌玄";
        public static final String BRAND_TAGLINE = "created by Tiiezhu";

        public static final String HEX_OBSIDIAN = "#111111";
        public static final String HEX_CHARCOAL = "#252525";
        public static final String HEX_SMOKE = "#777777";
        public static final String HEX_ASH_WHITE = "#D6D3CE";
        public static final String HEX_ANTIQUE_GOLD = "#C6A46A";
        public static final String HEX_SOFT_GOLD_GLOW = "#E8CC91";
        public static final String HEX_DEEP_SHADOW = "#090909";

        public static final int OBSIDIAN = 0xFF111111;
        public static final int CHARCOAL = 0xFF252525;
        public static final int SMOKE = 0xFF777777;
        public static final int ASH_WHITE = 0xFFD6D3CE;
        public static final int ANTIQUE_GOLD = 0xFFC6A46A;
        public static final int SOFT_GOLD_GLOW = 0xFFE8CC91;
        public static final int DEEP_SHADOW = 0xFF090909;

        public static final int GLASS_CARD = 0xFF252525;
        public static final int GLASS_SUB_ROW = 0xFF1A1A1A;
        public static final int GLASS_SUB_ROW_ACTIVE = 0xFF2D2D2D;
        public static final int GOLD_BORDER = 0x1FD6D3CE;
        public static final int GOLD_BORDER_STRONG = 0xFFC6A46A;
        public static final int JADE_OK = 0xFF8CC493;
        public static final int CRIMSON_MUTED = 0xFFE08E86;
        public static final int BTN_DANGER = 0xFF3A1D1D;

        public static final int MAX_AMBIENT_PARTICLES = 12;
        public static final long FRAME_INTERVAL_MS = 33L;

        public static boolean isReducedMotionScale(float animatorDurationScale) {
            return animatorDurationScale <= 0f;
        }
    }

    private final Paint bgPaint = new Paint();
    private final Paint dustPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final float density;
    private boolean reducedMotion = false;
    private boolean motionDisabled = false;
    private boolean homeVisible = true;
    private boolean paused = false;
    private boolean dustRunning = false;
    private long lastTickMs = 0L;

    // 12 partikel debu emas deterministik ringan (tanpa alokasi per frame)
    private final float[] px = new float[Spec.MAX_AMBIENT_PARTICLES];
    private final float[] py = new float[Spec.MAX_AMBIENT_PARTICLES];
    private final float[] vy = new float[Spec.MAX_AMBIENT_PARTICLES];
    private final float[] vx = new float[Spec.MAX_AMBIENT_PARTICLES];
    private final float[] rad = new float[Spec.MAX_AMBIENT_PARTICLES];
    private final float[] phase = new float[Spec.MAX_AMBIENT_PARTICLES];
    private boolean seeded = false;

    private final Runnable dustTick = new Runnable() {
        @Override public void run() {
            if (!shouldRunDust()) {
                dustRunning = false;
                return;
            }
            long now = SystemClock.uptimeMillis();
            long dtMs = lastTickMs > 0L ? (now - lastTickMs) : Spec.FRAME_INTERVAL_MS;
            lastTickMs = now;
            float dt = Math.min(0.08f, Math.max(0.01f, dtMs / 1000f));
            stepParticles(dt);
            invalidate();
            postDelayed(this, Spec.FRAME_INTERVAL_MS);
        }
    };

    public LingXuanBackgroundView(Context context) {
        super(context);
        setClickable(false);
        setFocusable(false);
        setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        density = context.getResources().getDisplayMetrics().density;
        reducedMotion = checkReducedMotion(context);
        motionDisabled = reducedMotion;
        bgPaint.setColor(ThemeSpec.BG);
        dustPaint.setStyle(Paint.Style.FILL);
        seedParticles();
    }

    private void seedParticles() {
        if (seeded) return;
        seeded = true;
        for (int i = 0; i < Spec.MAX_AMBIENT_PARTICLES; i++) {
            float f = (i + 0.5f) / Spec.MAX_AMBIENT_PARTICLES;
            px[i] = (0.08f + 0.84f * ((i * 0.37f + 0.13f) % 1.0f));
            py[i] = (0.06f + 0.88f * f);
            vy[i] = -(0.012f + 0.014f * ((i * 3) % 5) / 4f);
            vx[i] = ((i % 2 == 0) ? 1f : -1f) * (0.003f + 0.003f * (i % 3));
            rad[i] = (1.0f + 0.8f * (i % 3) / 2f) * density;
            phase[i] = i * 0.72f;
        }
    }

    private void stepParticles(float dt) {
        for (int i = 0; i < Spec.MAX_AMBIENT_PARTICLES; i++) {
            py[i] += vy[i] * dt;
            phase[i] += 1.4f * dt;
            px[i] += (vx[i] + (float) Math.sin(phase[i]) * 0.004f) * dt;
            if (py[i] < -0.04f) {
                py[i] = 1.04f;
            }
            if (px[i] < 0.02f) px[i] = 0.98f;
            if (px[i] > 0.98f) px[i] = 0.02f;
        }
    }

    private boolean shouldRunDust() {
        return homeVisible && !paused && !motionDisabled && !reducedMotion && isAttachedToWindow();
    }

    private void syncDustState() {
        if (shouldRunDust()) {
            if (!dustRunning) {
                dustRunning = true;
                lastTickMs = SystemClock.uptimeMillis();
                removeCallbacks(dustTick);
                postDelayed(dustTick, Spec.FRAME_INTERVAL_MS);
            }
        } else {
            dustRunning = false;
            removeCallbacks(dustTick);
        }
    }

    public void setHomeVisible(boolean visible) {
        if (this.homeVisible == visible) return;
        this.homeVisible = visible;
        syncDustState();
        invalidate();
    }

    public void setMotionDisabled(boolean disabled) {
        this.motionDisabled = disabled;
        syncDustState();
        invalidate();
    }

    private void updateBgShader(int h) {
        // Pergeseran nada tipis dalam satu ramp netral LingXuan (tanpa perubahan hue / tanpa blob)
        bgPaint.setShader(new LinearGradient(
            0, 0, 0, h,
            new int[] { ThemeSpec.SIDEBAR_BG, ThemeSpec.BG, ThemeSpec.BG_DEEP },
            new float[] { 0f, 0.55f, 1f },
            Shader.TileMode.CLAMP));
    }

    public static boolean checkReducedMotion(Context ctx) {
        try {
            float scale = Settings.Global.getFloat(
                ctx.getContentResolver(), Settings.Global.ANIMATOR_DURATION_SCALE, 1f);
            if (Spec.isReducedMotionScale(scale)) return true;
        } catch (Exception ignored) {}
        if (Build.VERSION.SDK_INT >= 26) {
            try {
                if (!ValueAnimator.areAnimatorsEnabled()) return true;
            } catch (Exception ignored) {}
        }
        return false;
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        if (w <= 0 || h <= 0) return;
        updateBgShader(h);
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        syncDustState();
    }

    @Override
    protected void onDetachedFromWindow() {
        dustRunning = false;
        removeCallbacks(dustTick);
        super.onDetachedFromWindow();
    }

    /** Dipertahankan agar pemanggil tidak berubah. */
    public void triggerGoldBurst(float viewX, float viewY) {
        // Sengaja tenang tanpa burst partikel dekoratif.
    }

    public boolean isReducedMotion() {
        return reducedMotion;
    }

    public void resumeAnimation() {
        paused = false;
        reducedMotion = checkReducedMotion(getContext());
        syncDustState();
        invalidate();
    }

    public void pauseAnimation() {
        paused = true;
        dustRunning = false;
        removeCallbacks(dustTick);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        int w = getWidth(), h = getHeight();
        if (w <= 0 || h <= 0) return;
        canvas.drawRect(0, 0, w, h, bgPaint);

        if (homeVisible && !motionDisabled && !reducedMotion && !paused) {
            for (int i = 0; i < Spec.MAX_AMBIENT_PARTICLES; i++) {
                float twinkle = 0.55f + 0.45f * (float) Math.sin(phase[i]);
                int alpha = Math.round(14f + 22f * twinkle);
                dustPaint.setColor(ThemeSpec.withAlpha(
                    (i % 3 == 0) ? ThemeSpec.ACCENT_GLOW : ThemeSpec.ACCENT, alpha));
                canvas.drawCircle(px[i] * w, py[i] * h, rad[i], dustPaint);
            }
        }
    }
}
