package com.tiiezhu.gamebooster;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.TimeInterpolator;
import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.os.Build;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewParent;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.LinearInterpolator;
import android.view.animation.PathInterpolator;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

/**
 * Overlay animasi pembuka LingXuan (凌玄) non-blocking (~2,5 detik):
 * - Reuse LingXuanBackgroundView, LingXuanRingView, dan palet/easing ThemeSpec tanpa library tambahan.
 * - Urutan: 0-0,5s latar tinta + asap tipis -> 0,5-1,2s cincin emas + debu emas (<=40) ->
 *   1,2-2,0s emblem roket emas + teks LingXuan/凌玄 + created by Tiiezhu -> 2,0-2,5s fade-out.
 * - Ketuk layar = skip langsung; Reduced Motion aktif = lewati seketika tanpa animasi.
 */
public class LingXuanSplashView extends FrameLayout {

    /** Konstanta & rumus fase murni Java agar SelfCheck bisa memverifikasi tanpa android.jar. */
    public static final class Spec {
        public static final long TOTAL_DURATION_MS = 2500L;
        public static final long MAX_DURATION_MS = 3000L;

        public static final long PHASE_BG_START_MS = 0L;
        public static final long PHASE_BG_END_MS = 500L;
        public static final long PHASE_RING_START_MS = 500L;
        public static final long PHASE_RING_END_MS = 1200L;
        public static final long PHASE_BRAND_START_MS = 1200L;
        public static final long PHASE_BRAND_END_MS = 2000L;
        public static final long PHASE_TAGLINE_START_MS = 1480L;
        public static final long PHASE_TAGLINE_END_MS = 1960L;
        public static final long PHASE_FADEOUT_START_MS = 2000L;
        public static final long PHASE_FADEOUT_END_MS = 2500L;

        public static final int MAX_PARTICLES = 36;
        public static final int MAX_PARTICLES_LIMIT = 40;

        public static final String TITLE_LATIN = "LingXuan";
        public static final String TITLE_HANZI = "凌玄";
        public static final String TAGLINE = LingXuanBackgroundView.Spec.BRAND_TAGLINE;

        public static boolean shouldShowSplash(boolean reducedMotion) {
            return !reducedMotion;
        }

        public static boolean isWithinMaxDuration(long durationMs) {
            return durationMs > 0L && durationMs <= MAX_DURATION_MS;
        }

        public static float phaseProgress(long elapsedMs, long startMs, long endMs) {
            if (endMs <= startMs) return elapsedMs >= endMs ? 1f : 0f;
            if (elapsedMs <= startMs) return 0f;
            if (elapsedMs >= endMs) return 1f;
            return (elapsedMs - startMs) / (float) (endMs - startMs);
        }
    }

    private final float density;
    private final TimeInterpolator ease;
    private final Runnable onDismiss;

    private final LingXuanBackgroundView bgLayer;
    private final AtmosphereView atmosphereView;
    private final LingXuanRingView ringView;
    private final RocketEmblemView rocketView;
    private final LinearLayout titleRow;
    private final LinearLayout taglineBox;

    private ValueAnimator masterAnim;
    private boolean dismissed = false;

    public LingXuanSplashView(Context context, Runnable onDismiss) {
        super(context);
        this.density = context.getResources().getDisplayMetrics().density;
        this.ease = createEaseOut();
        this.onDismiss = onDismiss;

        // Latar dasar gelap solid agar dashboard di belakang tidak berkedip sebelum fade-in 0-0,5s
        setBackgroundColor(ThemeSpec.BG_DEEP);
        setClickable(true);
        setFocusable(true);
        setContentDescription("Animasi pembuka LingXuan, ketuk layar untuk melewati");
        setOnClickListener(new OnClickListener() {
            @Override public void onClick(View v) {
                skip();
            }
        });

        // 1. Reuse LingXuanBackgroundView sebagai lapisan tinta gelap
        bgLayer = new LingXuanBackgroundView(context);
        bgLayer.setAlpha(0f);
        addView(bgLayer, new LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        // 2. Lapisan asap tipis + partikel debu emas (maks 36, berhenti saat splash selesai)
        atmosphereView = new AtmosphereView(context, density);
        addView(atmosphereView, new LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        // 3. Komposisi tengah: cincin LingXuan + emblem roket emas + LingXuan 凌玄 + created by Tiiezhu
        LinearLayout center = new LinearLayout(context);
        center.setOrientation(LinearLayout.VERTICAL);
        center.setGravity(Gravity.CENTER_HORIZONTAL);
        LayoutParams centerLp = new LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER);
        addView(center, centerLp);

        int ringPx = dp(156);
        FrameLayout emblemHost = new FrameLayout(context);
        ringView = new LingXuanRingView(context);
        ringView.setRingSizeDp(156);
        ringView.setSplashProgress(0f);
        emblemHost.addView(ringView, new LayoutParams(ringPx, ringPx, Gravity.CENTER));

        rocketView = new RocketEmblemView(context, density);
        rocketView.setAlpha(0f);
        rocketView.setTranslationY(dp(14));
        int rocketPx = dp(84);
        emblemHost.addView(rocketView, new LayoutParams(rocketPx, rocketPx, Gravity.CENTER));
        center.addView(emblemHost, new LinearLayout.LayoutParams(ringPx, ringPx));

        titleRow = new LinearLayout(context);
        titleRow.setOrientation(LinearLayout.HORIZONTAL);
        titleRow.setGravity(Gravity.CENTER_VERTICAL);
        titleRow.setAlpha(0f);
        titleRow.setTranslationY(dp(12));
        LinearLayout.LayoutParams titleLp = new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        titleLp.topMargin = dp(12);

        TextView latinTv = new TextView(context);
        latinTv.setText(Spec.TITLE_LATIN);
        latinTv.setTextSize(26);
        latinTv.setTypeface(serifMedium());
        latinTv.setTextColor(ThemeSpec.ACCENT_GLOW);
        titleRow.addView(latinTv);

        TextView hanziTv = new TextView(context);
        hanziTv.setText(Spec.TITLE_HANZI);
        hanziTv.setTextSize(22);
        hanziTv.setTypeface(serifMedium());
        hanziTv.setTextColor(ThemeSpec.ACCENT);
        LinearLayout.LayoutParams hLp = new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        hLp.leftMargin = dp(8);
        titleRow.addView(hanziTv, hLp);
        center.addView(titleRow, titleLp);

        taglineBox = new LinearLayout(context);
        taglineBox.setOrientation(LinearLayout.VERTICAL);
        taglineBox.setGravity(Gravity.CENTER_HORIZONTAL);
        taglineBox.setAlpha(0f);
        taglineBox.setTranslationY(dp(8));
        LinearLayout.LayoutParams tagBoxLp = new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        tagBoxLp.topMargin = dp(6);

        View divider = new View(context);
        divider.setBackgroundColor(ThemeSpec.withAlpha(ThemeSpec.ACCENT, 0x66));
        LinearLayout.LayoutParams divLp = new LinearLayout.LayoutParams(dp(116), Math.max(1, dp(1)));
        divLp.bottomMargin = dp(6);
        taglineBox.addView(divider, divLp);

        TextView tagTv = new TextView(context);
        tagTv.setText(Spec.TAGLINE);
        tagTv.setTextSize(12);
        tagTv.setTypeface(Typeface.SANS_SERIF);
        tagTv.setTextColor(ThemeSpec.TEXT_MUTED);
        taglineBox.addView(tagTv);
        center.addView(taglineBox, tagBoxLp);
    }

    private static TimeInterpolator createEaseOut() {
        if (Build.VERSION.SDK_INT >= 21) {
            return new PathInterpolator(ThemeSpec.EASE_X1, ThemeSpec.EASE_Y1, ThemeSpec.EASE_X2, ThemeSpec.EASE_Y2);
        }
        return new DecelerateInterpolator();
    }

    private static Typeface serifMedium() {
        if (Build.VERSION.SDK_INT >= 28) {
            return Typeface.create(Typeface.SERIF, 500, false);
        }
        return Typeface.create(Typeface.SERIF, Typeface.BOLD);
    }

    private int dp(int v) {
        return Math.round(v * density);
    }

    /** Mulai animasi 2,5 detik; langsung lewati bila Reduced Motion aktif. */
    public void start() {
        if (dismissed) return;
        if (!Spec.shouldShowSplash(LingXuanBackgroundView.checkReducedMotion(getContext()))) {
            skip();
            return;
        }
        masterAnim = ValueAnimator.ofFloat(0f, (float) Spec.TOTAL_DURATION_MS);
        masterAnim.setDuration(Spec.TOTAL_DURATION_MS);
        masterAnim.setInterpolator(new LinearInterpolator());
        masterAnim.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
            @Override public void onAnimationUpdate(ValueAnimator animation) {
                if (dismissed) return;
                long elapsedMs = Math.round(((Float) animation.getAnimatedValue()).floatValue());
                applyFrame(elapsedMs);
            }
        });
        masterAnim.addListener(new AnimatorListenerAdapter() {
            @Override public void onAnimationEnd(Animator animation) {
                skip();
            }
        });
        masterAnim.start();
    }

    private void applyFrame(long elapsedMs) {
        // Fase 1 (0 - 500 ms): latar gelap tinta fade-in + asap tipis
        float bgT = ease.getInterpolation(
            Spec.phaseProgress(elapsedMs, Spec.PHASE_BG_START_MS, Spec.PHASE_BG_END_MS));
        bgLayer.setAlpha(bgT);

        // Fase 2 (500 - 1200 ms): cincin emas tergambar + debu emas bermunculan
        float ringT = ease.getInterpolation(
            Spec.phaseProgress(elapsedMs, Spec.PHASE_RING_START_MS, Spec.PHASE_RING_END_MS));
        ringView.setSplashProgress(ringT);

        float dustAppearT = ease.getInterpolation(
            Spec.phaseProgress(elapsedMs, Spec.PHASE_RING_START_MS, Spec.PHASE_RING_END_MS));
        atmosphereView.updateState(bgT, dustAppearT, elapsedMs);

        // Fase 3 (1200 - 2000 ms): emblem roket emas + teks LingXuan & 凌玄, lalu created by Tiiezhu
        float brandT = ease.getInterpolation(
            Spec.phaseProgress(elapsedMs, Spec.PHASE_BRAND_START_MS, 1760L));
        rocketView.setAlpha(brandT);
        rocketView.setTranslationY(dp(14) * (1f - brandT));

        titleRow.setAlpha(brandT);
        titleRow.setTranslationY(dp(12) * (1f - brandT));

        float tagT = ease.getInterpolation(
            Spec.phaseProgress(elapsedMs, Spec.PHASE_TAGLINE_START_MS, Spec.PHASE_TAGLINE_END_MS));
        taglineBox.setAlpha(tagT);
        taglineBox.setTranslationY(dp(8) * (1f - tagT));

        // Fase 4 (2000 - 2500 ms): seluruh splash fade-out ke dashboard utama
        float fadeOutT = ease.getInterpolation(
            Spec.phaseProgress(elapsedMs, Spec.PHASE_FADEOUT_START_MS, Spec.PHASE_FADEOUT_END_MS));
        setAlpha(1f - fadeOutT);
    }

    /** Lewati splash seketika (dipanggil saat ketuk layar, selesai, Reduced Motion, atau pause). */
    public void skip() {
        if (dismissed) return;
        dismissed = true;
        if (masterAnim != null) {
            masterAnim.cancel();
            masterAnim = null;
        }
        setVisibility(View.GONE);
        ViewParent parent = getParent();
        if (parent instanceof ViewGroup) {
            ((ViewGroup) parent).removeView(this);
        }
        if (onDismiss != null) {
            onDismiss.run();
        }
    }

    public boolean isDismissed() {
        return dismissed;
    }

    @Override
    protected void onDetachedFromWindow() {
        if (masterAnim != null) {
            masterAnim.cancel();
            masterAnim = null;
        }
        super.onDetachedFromWindow();
    }

    /** Menggambar asap tipis & maks 36 partikel debu emas tanpa loop mandiri (ikut timeline splash). */
    private static final class AtmosphereView extends View {
        private final float density;
        private final Paint puffPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint dustPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

        private final float[] px = new float[Spec.MAX_PARTICLES];
        private final float[] py = new float[Spec.MAX_PARTICLES];
        private final float[] pRadius = new float[Spec.MAX_PARTICLES];
        private final float[] pSpeedY = new float[Spec.MAX_PARTICLES];
        private final float[] pSway = new float[Spec.MAX_PARTICLES];
        private final float[] pPhase = new float[Spec.MAX_PARTICLES];
        private final boolean[] pBright = new boolean[Spec.MAX_PARTICLES];

        private RadialGradient puffShaderA;
        private RadialGradient puffShaderB;
        private float smokeAlpha = 0f;
        private float dustAlpha = 0f;
        private float elapsedSec = 0f;

        AtmosphereView(Context context, float density) {
            super(context);
            this.density = density;
            dustPaint.setStyle(Paint.Style.FILL);
            initParticles();
        }

        private void initParticles() {
            // Distribusi deterministik agar ringan tanpa alokasi ulang saat render
            int seed = 19573;
            for (int i = 0; i < Spec.MAX_PARTICLES; i++) {
                seed = seed * 1103515245 + 12345;
                float r1 = ((seed >>> 16) & 0x7FFF) / 32767f;
                seed = seed * 1103515245 + 12345;
                float r2 = ((seed >>> 16) & 0x7FFF) / 32767f;
                seed = seed * 1103515245 + 12345;
                float r3 = ((seed >>> 16) & 0x7FFF) / 32767f;

                px[i] = 0.10f + r1 * 0.80f;
                py[i] = 0.16f + r2 * 0.72f;
                pRadius[i] = (1.2f + r3 * 2.0f) * density;
                pSpeedY[i] = (10f + r3 * 18f) * density;
                pSway[i] = (4f + r1 * 10f) * density;
                pPhase[i] = r2 * 6.28318f;
                pBright[i] = (i % 3 == 0);
            }
        }

        void updateState(float smokeAlpha, float dustAlpha, long elapsedMs) {
            this.smokeAlpha = smokeAlpha;
            this.dustAlpha = dustAlpha;
            this.elapsedSec = elapsedMs / 1000f;
            invalidate();
        }

        @Override
        protected void onSizeChanged(int w, int h, int oldw, int oldh) {
            super.onSizeChanged(w, h, oldw, oldh);
            if (w <= 0 || h <= 0) return;
            float r1 = Math.max(w, h) * 0.34f;
            float r2 = Math.max(w, h) * 0.28f;
            puffShaderA = new RadialGradient(
                w * 0.34f, h * 0.62f, r1,
                new int[] { ThemeSpec.withAlpha(ThemeSpec.SMOKE, 0x2A), ThemeSpec.withAlpha(ThemeSpec.SMOKE, 0x00) },
                new float[] { 0f, 1f },
                Shader.TileMode.CLAMP);
            puffShaderB = new RadialGradient(
                w * 0.68f, h * 0.38f, r2,
                new int[] { ThemeSpec.withAlpha(ThemeSpec.CHARCOAL, 0x38), ThemeSpec.withAlpha(ThemeSpec.SMOKE, 0x00) },
                new float[] { 0f, 1f },
                Shader.TileMode.CLAMP);
        }

        @Override
        protected void onDraw(Canvas canvas) {
            int w = getWidth(), h = getHeight();
            if (w <= 0 || h <= 0) return;

            // Asap tipis di palet LingXuan (SMOKE & CHARCOAL)
            if (smokeAlpha > 0.01f && puffShaderA != null && puffShaderB != null) {
                float drift = elapsedSec * 10f * density;
                int a = Math.round(255f * smokeAlpha);
                puffPaint.setAlpha(a);

                canvas.save();
                canvas.translate(drift, -drift * 0.4f);
                puffPaint.setShader(puffShaderA);
                canvas.drawRect(-drift, drift * 0.4f, w - drift, h + drift * 0.4f, puffPaint);
                canvas.restore();

                canvas.save();
                canvas.translate(-drift * 0.8f, -drift * 0.3f);
                puffPaint.setShader(puffShaderB);
                canvas.drawRect(drift * 0.8f, drift * 0.3f, w + drift * 0.8f, h + drift * 0.3f, puffPaint);
                canvas.restore();
            }

            // Partikel debu emas melayang pelan (maks 36, tidak berputar tanpa henti)
            if (dustAlpha > 0.01f) {
                float dt = Math.max(0f, elapsedSec - 0.5f);
                for (int i = 0; i < Spec.MAX_PARTICLES; i++) {
                    float x = px[i] * w + (float) Math.sin(pPhase[i] + dt * 1.4f) * pSway[i];
                    float y = py[i] * h - pSpeedY[i] * dt;
                    if (y < -pRadius[i] || y > h + pRadius[i]) continue;
                    int baseColor = pBright[i] ? ThemeSpec.ACCENT_GLOW : ThemeSpec.ACCENT;
                    int alpha = Math.round((pBright[i] ? 185f : 125f) * dustAlpha);
                    dustPaint.setColor(ThemeSpec.withAlpha(baseColor, alpha));
                    canvas.drawCircle(x, y, pRadius[i], dustPaint);
                }
            }
        }
    }

    /** Emblem roket emas vektor murni di palet LingXuan (diposisikan di tengah cincin). */
    private static final class RocketEmblemView extends View {
        private final float density;
        private final Paint bodyPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint strokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint detailPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint flamePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path bodyPath = new Path();
        private final Path leftFinPath = new Path();
        private final Path rightFinPath = new Path();
        private final Path flamePath = new Path();

        RocketEmblemView(Context context, float density) {
            super(context);
            this.density = density;
            bodyPaint.setStyle(Paint.Style.FILL);
            strokePaint.setStyle(Paint.Style.STROKE);
            strokePaint.setStrokeWidth(Math.max(1f, 1.4f * density));
            strokePaint.setColor(ThemeSpec.ACCENT_GLOW);
            strokePaint.setStrokeJoin(Paint.Join.ROUND);
            detailPaint.setStyle(Paint.Style.FILL);
            flamePaint.setStyle(Paint.Style.FILL);
        }

        @Override
        protected void onSizeChanged(int w, int h, int oldw, int oldh) {
            super.onSizeChanged(w, h, oldw, oldh);
            if (w <= 0 || h <= 0) return;
            bodyPaint.setShader(new LinearGradient(
                0, h * 0.15f, w, h * 0.85f,
                new int[] { ThemeSpec.ACCENT_GLOW, ThemeSpec.ACCENT, ThemeSpec.ACCENT_DARK },
                new float[] { 0f, 0.55f, 1f },
                Shader.TileMode.CLAMP));
            flamePaint.setShader(new LinearGradient(
                w * 0.5f, h * 0.66f, w * 0.5f, h * 0.94f,
                new int[] { ThemeSpec.ACCENT_GLOW, ThemeSpec.withAlpha(ThemeSpec.ACCENT, 0x33) },
                new float[] { 0f, 1f },
                Shader.TileMode.CLAMP));
        }

        @Override
        protected void onDraw(Canvas canvas) {
            int w = getWidth(), h = getHeight();
            if (w <= 0 || h <= 0) return;
            float cx = w * 0.5f;
            float cy = h * 0.5f;
            float s = Math.min(w, h) * 0.42f;

            canvas.save();
            // Arah miring 38 derajat ke kanan-atas selaras dengan ikon LingXuan
            canvas.rotate(38f, cx, cy);

            // Semburan emas lembut di ekor roket
            flamePath.reset();
            flamePath.moveTo(cx - s * 0.22f, cy + s * 0.52f);
            flamePath.quadTo(cx, cy + s * 1.05f, cx, cy + s * 1.12f);
            flamePath.quadTo(cx, cy + s * 1.05f, cx + s * 0.22f, cy + s * 0.52f);
            flamePath.close();
            canvas.drawPath(flamePath, flamePaint);

            // Sirip kiri & kanan
            leftFinPath.reset();
            leftFinPath.moveTo(cx - s * 0.26f, cy + s * 0.14f);
            leftFinPath.lineTo(cx - s * 0.54f, cy + s * 0.54f);
            leftFinPath.lineTo(cx - s * 0.22f, cy + s * 0.46f);
            leftFinPath.close();
            canvas.drawPath(leftFinPath, bodyPaint);
            canvas.drawPath(leftFinPath, strokePaint);

            rightFinPath.reset();
            rightFinPath.moveTo(cx + s * 0.26f, cy + s * 0.14f);
            rightFinPath.lineTo(cx + s * 0.54f, cy + s * 0.54f);
            rightFinPath.lineTo(cx + s * 0.22f, cy + s * 0.46f);
            rightFinPath.close();
            canvas.drawPath(rightFinPath, bodyPaint);
            canvas.drawPath(rightFinPath, strokePaint);

            // Badan roket
            bodyPath.reset();
            bodyPath.moveTo(cx, cy - s * 0.86f);
            bodyPath.cubicTo(cx + s * 0.34f, cy - s * 0.44f, cx + s * 0.36f, cy + s * 0.18f, cx + s * 0.22f, cy + s * 0.52f);
            bodyPath.lineTo(cx - s * 0.22f, cy + s * 0.52f);
            bodyPath.cubicTo(cx - s * 0.36f, cy + s * 0.18f, cx - s * 0.34f, cy - s * 0.44f, cx, cy - s * 0.86f);
            bodyPath.close();
            canvas.drawPath(bodyPath, bodyPaint);
            canvas.drawPath(bodyPath, strokePaint);

            // Jendela bundar gelap obsidian berbingkai emas
            detailPaint.setColor(ThemeSpec.BG_DEEP);
            canvas.drawCircle(cx, cy - s * 0.16f, s * 0.15f, detailPaint);
            canvas.drawCircle(cx, cy - s * 0.16f, s * 0.15f, strokePaint);

            canvas.restore();
        }
    }
}
