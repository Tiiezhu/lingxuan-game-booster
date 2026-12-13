package com.tiiezhu.gamebooster;

import android.animation.TimeInterpolator;
import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.SweepGradient;
import android.graphics.Typeface;
import android.os.Build;
import android.os.SystemClock;
import android.view.View;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.LinearInterpolator;
import android.view.animation.PathInterpolator;

/**
 * Cincin energi emas LingXuan (Momen 1):
 * - Instrumen presisi di palet LingXuan tanpa glow kabur dan tanpa loop animasi saat idle.
 * - Angka tabular bertransisi singkat saat skor sistem nyata berubah (atau '-' bila data tidak tersedia).
 * - Berputar hanya saat BOOST sedang berjalan; berhenti segera setelah selesai.
 */
public class LingXuanRingView extends View {

    private final Paint corePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint trackPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint hairlinePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint activeSweepPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint boostRingPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint progressPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint tipPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint checkPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint valueTextPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint labelTextPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    private final RectF ringRect = new RectF();
    private final RectF outerHairlineRect = new RectF();
    private final Matrix sweepMatrix = new Matrix();
    private final Path checkPath = new Path();
    private SweepGradient activeSweepShader;

    private float density = 1f;
    private int desiredSizeDp = 160;
    private float rotationDeg = 0f;

    private boolean hasScore = false;
    private int targetScore = -1;
    private float displayScore = 0f;

    private boolean boosting = false;
    private float boostPulse = 0f;
    private boolean inSuccess = false;
    private float successFrac = 1f;
    private boolean reducedMotion = false;
    private boolean motionDisabled = false;
    private boolean splashMode = false;
    private float splashProgress = 0f;

    private ValueAnimator boostSpinAnim;
    private ValueAnimator scoreAnim;
    private ValueAnimator successAnim;
    private long lastTickMs = 0L;

    private final Runnable clearSuccessTask = new Runnable() {
        @Override public void run() {
            inSuccess = false;
            invalidate();
        }
    };

    public LingXuanRingView(Context context) {
        super(context);
        density = context.getResources().getDisplayMetrics().density;
        reducedMotion = LingXuanBackgroundView.checkReducedMotion(context);

        corePaint.setStyle(Paint.Style.FILL);

        trackPaint.setStyle(Paint.Style.STROKE);
        trackPaint.setStrokeWidth(dp(6));

        hairlinePaint.setStyle(Paint.Style.STROKE);
        hairlinePaint.setStrokeWidth(Math.max(1f, dp(1)));

        activeSweepPaint.setStyle(Paint.Style.STROKE);
        activeSweepPaint.setStrokeWidth(dp(2.5f));
        activeSweepPaint.setStrokeCap(Paint.Cap.ROUND);

        boostRingPaint.setStyle(Paint.Style.STROKE);
        boostRingPaint.setStrokeWidth(dp(1.8f));

        progressPaint.setStyle(Paint.Style.STROKE);
        progressPaint.setStrokeWidth(dp(6));
        progressPaint.setStrokeCap(Paint.Cap.ROUND);

        tipPaint.setStyle(Paint.Style.FILL);

        checkPaint.setStyle(Paint.Style.STROKE);
        checkPaint.setStrokeWidth(dp(3.5f));
        checkPaint.setStrokeCap(Paint.Cap.ROUND);
        checkPaint.setStrokeJoin(Paint.Join.ROUND);

        valueTextPaint.setTextAlign(Paint.Align.CENTER);
        valueTextPaint.setTextSize(dp(32));
        if (Build.VERSION.SDK_INT >= 21) {
            valueTextPaint.setFontFeatureSettings("tnum");
        }

        labelTextPaint.setTextAlign(Paint.Align.CENTER);
        labelTextPaint.setTextSize(dp(ThemeSpec.TEXT_SMALL_SP));

        applyThemePaints();
    }

    private static TimeInterpolator easeOut() {
        if (Build.VERSION.SDK_INT >= 21) {
            return new PathInterpolator(ThemeSpec.EASE_X1, ThemeSpec.EASE_Y1, ThemeSpec.EASE_X2, ThemeSpec.EASE_Y2);
        }
        return new DecelerateInterpolator();
    }

    private void applyThemePaints() {
        corePaint.setColor(ThemeSpec.SUB_ROW_OPAQUE);
        trackPaint.setColor(ThemeSpec.SURFACE_RAISED);
        hairlinePaint.setColor(ThemeSpec.HAIRLINE);
        progressPaint.setColor(ThemeSpec.ACCENT);
        tipPaint.setColor(ThemeSpec.ACCENT_GLOW);
        checkPaint.setColor(ThemeSpec.ACCENT_GLOW);

        Typeface valTf = Build.VERSION.SDK_INT >= 28
            ? Typeface.create(Typeface.SERIF, 500, false)
            : Typeface.create(Typeface.SERIF, Typeface.NORMAL);
        valueTextPaint.setTypeface(valTf);
        valueTextPaint.setColor(ThemeSpec.TEXT);

        labelTextPaint.setTypeface(Typeface.DEFAULT);
        labelTextPaint.setColor(ThemeSpec.TEXT_MUTED);
    }

    private void rebuildSweepShader(float cx, float cy) {
        activeSweepShader = new SweepGradient(
            cx, cy,
            new int[] {
                ThemeSpec.withAlpha(ThemeSpec.ACCENT, 0x00),
                ThemeSpec.ACCENT,
                ThemeSpec.ACCENT_GLOW,
                ThemeSpec.withAlpha(ThemeSpec.ACCENT, 0x00)
            },
            new float[] { 0.0f, 0.30f, 0.48f, 0.70f });
        activeSweepPaint.setShader(activeSweepShader);
    }

    private float dp(float v) {
        return v * density;
    }

    public void setRingSizeDp(int sizeDp) {
        this.desiredSizeDp = Math.max(120, Math.min(240, sizeDp));
        requestLayout();
    }

    /** Mode pembuka: gambar cincin emas bertahap (0..1) tanpa teks skor agar emblem muat di tengah. */
    public void setSplashProgress(float fraction) {
        this.splashMode = true;
        this.splashProgress = Math.max(0f, Math.min(1f, fraction));
        invalidate();
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        int desired = Math.round(dp(desiredSizeDp));
        int wMode = MeasureSpec.getMode(widthMeasureSpec);
        int wSize = MeasureSpec.getSize(widthMeasureSpec);
        int w = (wMode == MeasureSpec.UNSPECIFIED) ? desired : wSize;
        int hMode = MeasureSpec.getMode(heightMeasureSpec);
        int hSize = MeasureSpec.getSize(heightMeasureSpec);
        int h = (hMode == MeasureSpec.EXACTLY) ? hSize
            : (hMode == MeasureSpec.AT_MOST ? Math.min(desired, hSize) : desired);
        setMeasuredDimension(w, h);
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        float cx = w / 2f;
        float cy = h / 2f;
        float r = Math.min(w, h) * 0.38f;
        ringRect.set(cx - r, cy - r, cx + r, cy + r);
        float outerR = r + dp(8);
        outerHairlineRect.set(cx - outerR, cy - outerR, cx + outerR, cy + outerR);
        valueTextPaint.setTextSize(Math.max(dp(24), r * 0.48f));
        labelTextPaint.setTextSize(dp(ThemeSpec.TEXT_SMALL_SP));
        rebuildSweepShader(cx, cy);
    }

    public void setMotionDisabled(boolean disabled) {
        this.motionDisabled = disabled;
        if (isMotionBlocked()) {
            stopBoostSpin();
            if (scoreAnim != null) { scoreAnim.cancel(); scoreAnim = null; }
            if (successAnim != null) { successAnim.cancel(); successAnim = null; }
            if (hasScore && targetScore >= 0) displayScore = targetScore;
            successFrac = 1f;
        } else if (boosting) {
            startBoostSpin();
        }
        invalidate();
    }

    private boolean isMotionBlocked() {
        return reducedMotion || motionDisabled;
    }

    /** Perbarui skor sistem nyata (0..100), atau < 0 jika metrik tidak tersedia (tampil '-'). */
    public void setScore(int newScore) {
        if (newScore < 0) {
            hasScore = false;
            targetScore = -1;
            if (scoreAnim != null) { scoreAnim.cancel(); scoreAnim = null; }
            invalidate();
            return;
        }
        int clamped = Math.max(0, Math.min(100, newScore));
        if (hasScore && clamped == targetScore) return;
        float start = hasScore ? displayScore : 0f;
        hasScore = true;
        targetScore = clamped;
        if (isMotionBlocked() || Math.abs(clamped - start) < 0.5f) {
            displayScore = clamped;
            invalidate();
            return;
        }
        if (scoreAnim != null) scoreAnim.cancel();
        scoreAnim = ValueAnimator.ofFloat(start, clamped);
        scoreAnim.setDuration(ThemeSpec.MOTION_MEDIUM_MS);
        scoreAnim.setInterpolator(easeOut());
        scoreAnim.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
            @Override public void onAnimationUpdate(ValueAnimator a) {
                displayScore = ((Float) a.getAnimatedValue()).floatValue();
                invalidate();
            }
        });
        scoreAnim.start();
    }

    /** Putar sweep + denyut cincin energi emas hanya saat BOOST benar-benar aktif (tanpa loop idle). */
    public void setBoosting(boolean active) {
        this.boosting = active;
        removeCallbacks(clearSuccessTask);
        if (active) {
            inSuccess = false;
            if (!isMotionBlocked()) startBoostSpin();
        } else {
            boostPulse = 0f;
            stopBoostSpin();
        }
        invalidate();
    }

    /** Tampilkan centang singkat setelah BOOST selesai lalu kembali ke skor nyata. */
    public void playBoostSuccess() {
        this.boosting = false;
        this.boostPulse = 0f;
        stopBoostSpin();
        inSuccess = true;
        removeCallbacks(clearSuccessTask);
        if (successAnim != null) { successAnim.cancel(); successAnim = null; }
        if (isMotionBlocked()) {
            successFrac = 1f;
            invalidate();
        } else {
            successFrac = 0f;
            successAnim = ValueAnimator.ofFloat(0f, 1f);
            successAnim.setDuration(ThemeSpec.MOTION_MEDIUM_MS);
            successAnim.setInterpolator(easeOut());
            successAnim.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
                @Override public void onAnimationUpdate(ValueAnimator a) {
                    successFrac = ((Float) a.getAnimatedValue()).floatValue();
                    invalidate();
                }
            });
            successAnim.start();
        }
        postDelayed(clearSuccessTask, 1400L);
    }

    public void resumeAnimation() {
        reducedMotion = LingXuanBackgroundView.checkReducedMotion(getContext());
        if (isMotionBlocked() || !boosting) {
            stopBoostSpin();
        } else {
            startBoostSpin();
        }
        invalidate();
    }

    public void pauseAnimation() {
        stopBoostSpin();
        if (scoreAnim != null) { scoreAnim.cancel(); scoreAnim = null; }
        if (successAnim != null) { successAnim.cancel(); successAnim = null; }
    }

    private void startBoostSpin() {
        if (boostSpinAnim != null && boostSpinAnim.isRunning()) return;
        lastTickMs = SystemClock.uptimeMillis();
        boostSpinAnim = ValueAnimator.ofFloat(0f, 1f);
        boostSpinAnim.setDuration(1200L);
        boostSpinAnim.setRepeatCount(ValueAnimator.INFINITE);
        boostSpinAnim.setInterpolator(new LinearInterpolator());
        boostSpinAnim.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
            @Override public void onAnimationUpdate(ValueAnimator animation) {
                if (!boosting) {
                    stopBoostSpin();
                    return;
                }
                long now = SystemClock.uptimeMillis();
                long dtMs = now - lastTickMs;
                if (dtMs < LingXuanBackgroundView.Spec.FRAME_INTERVAL_MS) return;
                lastTickMs = now;
                float dt = Math.min(0.1f, dtMs / 1000f);
                rotationDeg = (rotationDeg + 140f * dt) % 360f;
                boostPulse = (boostPulse + 1.15f * dt) % 1.0f;
                invalidate();
            }
        });
        boostSpinAnim.start();
    }

    private void stopBoostSpin() {
        if (boostSpinAnim != null) {
            boostSpinAnim.cancel();
            boostSpinAnim = null;
        }
    }

    @Override
    protected void onDetachedFromWindow() {
        removeCallbacks(clearSuccessTask);
        pauseAnimation();
        super.onDetachedFromWindow();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        int w = getWidth(), h = getHeight();
        if (w <= 0 || h <= 0) return;

        float cx = w / 2f;
        float cy = h / 2f;
        float r = ringRect.width() / 2f;

        if (splashMode) {
            if (splashProgress <= 0f) return;
            int baseAlpha = Math.round(255f * Math.min(1f, splashProgress * 1.4f));
            corePaint.setColor(ThemeSpec.withAlpha(ThemeSpec.BG_DEEP, Math.round(215f * splashProgress)));
            trackPaint.setColor(ThemeSpec.withAlpha(ThemeSpec.SURFACE_RAISED, Math.round(150f * splashProgress)));
            hairlinePaint.setColor(ThemeSpec.withAlpha(ThemeSpec.ACCENT, Math.round(72f * splashProgress)));
            canvas.drawCircle(cx, cy, r - dp(4), corePaint);
            canvas.drawCircle(cx, cy, r, trackPaint);
            canvas.drawCircle(cx, cy, r - dp(8), hairlinePaint);
            canvas.drawOval(outerHairlineRect, hairlinePaint);

            float sweep = 360f * splashProgress;
            progressPaint.setColor(ThemeSpec.withAlpha(ThemeSpec.ACCENT, baseAlpha));
            canvas.drawArc(ringRect, -90f, sweep, false, progressPaint);
            if (splashProgress > 0.01f && splashProgress < 0.995f) {
                double rad = Math.toRadians(-90.0 + sweep);
                float tx = cx + (float) Math.cos(rad) * r;
                float ty = cy + (float) Math.sin(rad) * r;
                canvas.drawCircle(tx, ty, dp(3.5f), tipPaint);
            }
            return;
        }

        // 1. Cakram inti tenang + hairline luar & dalam (tanpa glow kabur)
        canvas.drawCircle(cx, cy, r - dp(4), corePaint);
        canvas.drawCircle(cx, cy, r, trackPaint);
        canvas.drawCircle(cx, cy, r - dp(8), hairlinePaint);
        canvas.drawOval(outerHairlineRect, hairlinePaint);

        // 2. Sweep + cincin denyut emas hanya tampil saat BOOST sedang berjalan
        if (boosting && activeSweepShader != null) {
            sweepMatrix.setRotate(rotationDeg, cx, cy);
            activeSweepShader.setLocalMatrix(sweepMatrix);
            canvas.drawCircle(cx, cy, r + dp(4), activeSweepPaint);
            if (!isMotionBlocked()) {
                float expandR = r + dp(6) + boostPulse * dp(12);
                int pulseAlpha = Math.round((1f - boostPulse) * 125f);
                boostRingPaint.setColor(ThemeSpec.withAlpha(ThemeSpec.ACCENT_GLOW, pulseAlpha));
                canvas.drawCircle(cx, cy, expandR, boostRingPaint);
            }
        }

        // 3. Busur progres skor nyata (atau lingkaran penuh singkat saat sukses)
        if (inSuccess) {
            progressPaint.setColor(ThemeSpec.ACCENT_GLOW);
            canvas.drawCircle(cx, cy, r, progressPaint);
            progressPaint.setColor(ThemeSpec.ACCENT);
        } else if (hasScore) {
            float sweep = Math.max(2f, displayScore * 3.6f);
            canvas.drawArc(ringRect, -90f, sweep, false, progressPaint);
            double rad = Math.toRadians(-90.0 + sweep);
            float tx = cx + (float) Math.cos(rad) * r;
            float ty = cy + (float) Math.sin(rad) * r;
            canvas.drawCircle(tx, ty, dp(3.5f), tipPaint);
        }

        // 4. Konten tengah: centang saat selesai, atau angka persentase nyata / '-' (sentence case)
        if (inSuccess) {
            float frac = isMotionBlocked() ? 1f : successFrac;
            checkPath.reset();
            float x1 = cx - dp(14), y1 = cy - dp(2);
            float x2 = cx - dp(3), y2 = cy + dp(9);
            float x3 = cx + dp(16), y3 = cy - dp(12);
            checkPath.moveTo(x1, y1);
            if (frac <= 0.45f) {
                float t = frac / 0.45f;
                checkPath.lineTo(x1 + (x2 - x1) * t, y1 + (y2 - y1) * t);
            } else {
                float t = (frac - 0.45f) / 0.55f;
                checkPath.lineTo(x2, y2);
                checkPath.lineTo(x2 + (x3 - x2) * t, y2 + (y3 - y2) * t);
            }
            canvas.drawPath(checkPath, checkPaint);
            labelTextPaint.setColor(ThemeSpec.ACCENT_GLOW);
            canvas.drawText("Boost selesai", cx, cy + dp(28), labelTextPaint);
        } else {
            String mainVal = hasScore ? (Math.round(displayScore) + "%") : "-";
            canvas.drawText(mainVal, cx, cy + dp(8), valueTextPaint);

            String sub = boosting
                ? "Memproses"
                : (hasScore ? "Skor sistem" : "Data belum tersedia");
            labelTextPaint.setColor(boosting ? ThemeSpec.ACCENT_GLOW : ThemeSpec.TEXT_MUTED);
            canvas.drawText(sub, cx, cy + dp(28), labelTextPaint);
        }
    }
}
