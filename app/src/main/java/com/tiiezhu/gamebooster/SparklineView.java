package com.tiiezhu.gamebooster;

import android.animation.TimeInterpolator;
import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Shader;
import android.os.Build;
import android.view.View;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.PathInterpolator;

/**
 * Grafik garis kecil (sparkline Canvas) dari riwayat 30 titik terakhir metrik nyata.
 * Murni Canvas tanpa library.
 */
public class SparklineView extends View {

    /** Buffer riwayat murni Java (dapat diuji SelfCheck tanpa android.jar). */
    public static final class History {
        public static final int CAPACITY = 30;
        private final int maxValue;
        private final int[] buf = new int[CAPACITY];
        private int head = 0;
        private int count = 0;

        public History() {
            this(100);
        }

        public History(int maxValue) {
            this.maxValue = Math.max(1, maxValue);
        }

        public int maxValue() {
            return maxValue;
        }

        public void push(int value) {
            if (value < 0) return;
            int clamped = Math.max(0, Math.min(maxValue, value));
            buf[head] = clamped;
            head = (head + 1) % CAPACITY;
            if (count < CAPACITY) count++;
        }

        public int size() {
            return count;
        }

        public int get(int index) {
            if (index < 0 || index >= count) return 0;
            int start = (head - count + CAPACITY) % CAPACITY;
            return buf[(start + index) % CAPACITY];
        }
    }

    private final History history;
    private final Paint gridPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint linePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint dotPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path linePath = new Path();
    private final Path fillPath = new Path();
    private final float density;
    private boolean motionDisabled = false;
    private float drawProgress = 1f;
    private ValueAnimator revealAnim;

    public SparklineView(Context context) {
        this(context, 100);
    }

    public SparklineView(Context context, int maxValue) {
        super(context);
        this.history = new History(maxValue);
        density = context.getResources().getDisplayMetrics().density;
        motionDisabled = LingXuanBackgroundView.checkReducedMotion(context);

        gridPaint.setStyle(Paint.Style.STROKE);
        gridPaint.setStrokeWidth(Math.max(1f, 0.75f * density));

        linePaint.setStyle(Paint.Style.STROKE);
        linePaint.setStrokeWidth(1.8f * density);
        linePaint.setStrokeCap(Paint.Cap.ROUND);
        linePaint.setStrokeJoin(Paint.Join.ROUND);

        fillPaint.setStyle(Paint.Style.FILL);
        dotPaint.setStyle(Paint.Style.FILL);
        applyThemePaints();
    }

    private static TimeInterpolator easeOut() {
        if (Build.VERSION.SDK_INT >= 21) {
            return new PathInterpolator(ThemeSpec.EASE_X1, ThemeSpec.EASE_Y1, ThemeSpec.EASE_X2, ThemeSpec.EASE_Y2);
        }
        return new DecelerateInterpolator();
    }

    public void setMotionDisabled(boolean disabled) {
        this.motionDisabled = disabled;
        if (disabled) {
            if (revealAnim != null) { revealAnim.cancel(); revealAnim = null; }
            drawProgress = 1f;
            invalidate();
        }
    }

    /** Animasi gambar garis singkat saat panel dibuka atau grafik muncul pertama kali. */
    public void playRevealAnimation() {
        if (motionDisabled || history.size() < 2) {
            drawProgress = 1f;
            invalidate();
            return;
        }
        if (revealAnim != null) revealAnim.cancel();
        drawProgress = 0.08f;
        revealAnim = ValueAnimator.ofFloat(0.08f, 1f);
        revealAnim.setDuration(ThemeSpec.MOTION_MEDIUM_MS);
        revealAnim.setInterpolator(easeOut());
        revealAnim.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
            @Override public void onAnimationUpdate(ValueAnimator a) {
                drawProgress = ((Float) a.getAnimatedValue()).floatValue();
                invalidate();
            }
        });
        revealAnim.start();
    }

    @Override
    protected void onDetachedFromWindow() {
        if (revealAnim != null) { revealAnim.cancel(); revealAnim = null; }
        super.onDetachedFromWindow();
    }

    private void applyThemePaints() {
        gridPaint.setColor(ThemeSpec.HAIRLINE);
        linePaint.setColor(ThemeSpec.ACCENT);
        dotPaint.setColor(ThemeSpec.ACCENT_GLOW);
    }

    private void updateFillShader(int h) {
        fillPaint.setShader(new LinearGradient(
            0, 0, 0, h,
            ThemeSpec.withAlpha(ThemeSpec.ACCENT, 0x33),
            ThemeSpec.withAlpha(ThemeSpec.BG, 0x00),
            Shader.TileMode.CLAMP));
    }

    public void copyHistoryFrom(SparklineView other) {
        if (other == null) return;
        copyHistoryFrom(other.history);
    }

    public void copyHistoryFrom(History src) {
        if (src == null) return;
        int n = src.size();
        for (int i = 0; i < n; i++) history.push(src.get(i));
        invalidate();
    }

    public void addSample(int value) {
        if (value < 0) return;
        int prevSize = history.size();
        history.push(value);
        if (prevSize == 1 && !motionDisabled) {
            playRevealAnimation();
        } else {
            invalidate();
        }
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        int desiredH = Math.round(48f * density);
        int w = MeasureSpec.getMode(widthMeasureSpec) == MeasureSpec.UNSPECIFIED
            ? Math.round(160f * density)
            : MeasureSpec.getSize(widthMeasureSpec);
        int h = MeasureSpec.getMode(heightMeasureSpec) == MeasureSpec.EXACTLY
            ? MeasureSpec.getSize(heightMeasureSpec)
            : desiredH;
        setMeasuredDimension(w, h);
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        if (h > 0) updateFillShader(h);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        int w = getWidth(), h = getHeight();
        if (w <= 0 || h <= 0) return;

        float padX = 4f * density;
        float padY = 4f * density;
        float plotW = Math.max(1f, w - padX * 2f);
        float plotH = Math.max(1f, h - padY * 2f);

        // Garis bantu horizontal tipis (0%, 50%, 100%)
        canvas.drawLine(padX, padY, w - padX, padY, gridPaint);
        canvas.drawLine(padX, padY + plotH * 0.5f, w - padX, padY + plotH * 0.5f, gridPaint);
        canvas.drawLine(padX, padY + plotH, w - padX, padY + plotH, gridPaint);

        int n = history.size();
        if (n <= 0) return;

        float denom = (float) history.maxValue();
        if (n == 1) {
            float y = padY + plotH * (1f - history.get(0) / denom);
            canvas.drawCircle(padX + plotW, y, 2.5f * density, dotPaint);
            return;
        }

        linePath.reset();
        fillPath.reset();
        float stepX = plotW / (History.CAPACITY - 1);
        float startX = padX + (History.CAPACITY - n) * stepX;
        float lastX = startX, lastY = padY + plotH;

        for (int i = 0; i < n; i++) {
            float x = startX + i * stepX;
            float y = padY + plotH * (1f - history.get(i) / denom);
            if (i == 0) {
                linePath.moveTo(x, y);
                fillPath.moveTo(x, padY + plotH);
                fillPath.lineTo(x, y);
            } else {
                linePath.lineTo(x, y);
                fillPath.lineTo(x, y);
            }
            lastX = x;
            lastY = y;
        }
        fillPath.lineTo(lastX, padY + plotH);
        fillPath.close();

        if (drawProgress < 0.999f) {
            float clipRight = startX + (lastX - startX) * drawProgress + 4f * density;
            canvas.save();
            canvas.clipRect(0f, 0f, Math.max(startX, clipRight), h);
            canvas.drawPath(fillPath, fillPaint);
            canvas.drawPath(linePath, linePaint);
            canvas.restore();
            if (drawProgress > 0.85f) {
                canvas.drawCircle(lastX, lastY, 2.6f * density, dotPaint);
            }
        } else {
            canvas.drawPath(fillPath, fillPaint);
            canvas.drawPath(linePath, linePaint);
            canvas.drawCircle(lastX, lastY, 2.6f * density, dotPaint);
        }
    }
}
