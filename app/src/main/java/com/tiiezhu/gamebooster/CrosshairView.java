package com.tiiezhu.gamebooster;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.view.View;

/**
 * Custom View crosshair murni gambar Canvas/Paint di atas layar (tanpa asset, tanpa interaksi game).
 */
public class CrosshairView extends View {

    public static final int SHAPE_DOT = 0;
    public static final int SHAPE_CROSS = 1;
    public static final int SHAPE_CIRCLE = 2;
    public static final int SHAPE_CROSS_DOT = 3;

    public static final String[] SHAPE_LABELS = Spec.SHAPE_LABELS;
    public static final String[] COLOR_LABELS = Spec.COLOR_LABELS;
    public static final int[] COLOR_VALUES = Spec.COLOR_VALUES;

    public static final int MIN_SIZE_DP = 10;
    public static final int MAX_SIZE_DP = 80;
    public static final int DEFAULT_SIZE_DP = 28;

    public static final int MIN_THICK_DP = 2;
    public static final int MAX_THICK_DP = 10;
    public static final int DEFAULT_THICK_DP = 3;

    public static final int MIN_ALPHA_PCT = 30;
    public static final int MAX_ALPHA_PCT = 100;
    public static final int DEFAULT_ALPHA_PCT = 90;

    public static final String KEY_SHAPE = "ch_shape";
    public static final String KEY_COLOR = "ch_color";
    public static final String KEY_SIZE = "ch_size";
    public static final String KEY_THICK = "ch_thick";
    public static final String KEY_ALPHA = "ch_alpha";
    public static final String KEY_OFFSET_X = "ch_offset_x";
    public static final String KEY_OFFSET_Y = "ch_offset_y";

    private final Paint strokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint outlinePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint outlineFillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint editBgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint editBorderPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    private int shape = SHAPE_CROSS;
    private int colorIdx = 1;
    private int sizeDp = DEFAULT_SIZE_DP;
    private int thickDp = DEFAULT_THICK_DP;
    private int alphaPct = DEFAULT_ALPHA_PCT;
    private boolean editMode = false;

    public CrosshairView(Context context) {
        super(context);
        strokePaint.setStyle(Paint.Style.STROKE);
        strokePaint.setStrokeCap(Paint.Cap.BUTT);
        outlinePaint.setStyle(Paint.Style.STROKE);
        outlinePaint.setStrokeCap(Paint.Cap.BUTT);
        fillPaint.setStyle(Paint.Style.FILL);
        outlineFillPaint.setStyle(Paint.Style.FILL);
        editBgPaint.setStyle(Paint.Style.FILL);
        editBorderPaint.setStyle(Paint.Style.STROKE);
        editBgPaint.setColor(ThemeSpec.withAlpha(ThemeSpec.ACCENT, 0x33));
        editBorderPaint.setColor(ThemeSpec.withAlpha(ThemeSpec.ACCENT_GLOW, 0xCC));
    }

    /** Pure-Java spec & clamp helpers agar bisa diuji lewat SelfCheck tanpa android.jar di runtime. */
    public static final class Spec {
        public static final String[] SHAPE_LABELS = { "Titik", "Silang", "Lingkaran", "Silang+Titik" };
        public static final String[] COLOR_LABELS = { "Putih", "Hijau", "Kuning", "Merah", "Cyan" };
        public static final int[] COLOR_VALUES = {
            0xFFFFFFFF, // Putih
            0xFF00FF66, // Hijau
            0xFFFFD600, // Kuning
            0xFFFF2D2D, // Merah
            0xFF00E5FF  // Cyan
        };

        public static int clamp(int v, int min, int max) {
            return v < min ? min : (v > max ? max : v);
        }

        public static int clampShape(int s) {
            return (s >= 0 && s < SHAPE_LABELS.length) ? s : SHAPE_CROSS;
        }

        public static int clampColorIdx(int c) {
            return (c >= 0 && c < COLOR_VALUES.length) ? c : 1;
        }

        public static int alphaFromPercent(int pct) {
            return Math.round(clamp(pct, MIN_ALPHA_PCT, MAX_ALPHA_PCT) * 255f / 100f);
        }

        /** Preset cepat: { shape, colorIdx, sizeDp, thickDp, alphaPct }. */
        public static int[] preset(String id) {
            if ("pubg".equals(id)) return new int[] { SHAPE_CROSS, 1, 32, 3, 90 };
            if ("ff".equals(id))   return new int[] { SHAPE_DOT, 2, 18, 4, 95 };
            if ("codm".equals(id)) return new int[] { SHAPE_CIRCLE, 0, 28, 3, 90 };
            return new int[] { SHAPE_CROSS, 1, DEFAULT_SIZE_DP, DEFAULT_THICK_DP, DEFAULT_ALPHA_PCT };
        }
    }

    public static int clamp(int v, int min, int max) { return Spec.clamp(v, min, max); }
    public static int clampShape(int s) { return Spec.clampShape(s); }
    public static int clampColorIdx(int c) { return Spec.clampColorIdx(c); }
    public static int alphaFromPercent(int pct) { return Spec.alphaFromPercent(pct); }
    public static int[] preset(String id) { return Spec.preset(id); }

    public void loadFromPrefs(SharedPreferences prefs, boolean editMode) {
        this.shape = clampShape(prefs.getInt(KEY_SHAPE, SHAPE_CROSS));
        this.colorIdx = clampColorIdx(prefs.getInt(KEY_COLOR, 1));
        this.sizeDp = clamp(prefs.getInt(KEY_SIZE, DEFAULT_SIZE_DP), MIN_SIZE_DP, MAX_SIZE_DP);
        this.thickDp = clamp(prefs.getInt(KEY_THICK, DEFAULT_THICK_DP), MIN_THICK_DP, MAX_THICK_DP);
        this.alphaPct = clamp(prefs.getInt(KEY_ALPHA, DEFAULT_ALPHA_PCT), MIN_ALPHA_PCT, MAX_ALPHA_PCT);
        this.editMode = editMode;
        requestLayout();
        invalidate();
    }

    private float dp(float v) {
        return v * getResources().getDisplayMetrics().density;
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        // Minimal 64dp agar mudah digeser saat mode atur posisi; saat terkunci FLAG_NOT_TOUCHABLE menembus sentuhan.
        int dim = (int) Math.ceil(Math.max(dp(sizeDp + thickDp * 2 + 12), dp(64)));
        setMeasuredDimension(dim, dim);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        float cx = getWidth() / 2f;
        float cy = getHeight() / 2f;
        float sizePx = dp(sizeDp);
        float thickPx = dp(thickDp);
        int alpha = alphaFromPercent(alphaPct);
        int rgb = COLOR_VALUES[colorIdx] & 0x00FFFFFF;
        int mainColor = (alpha << 24) | rgb;
        int outColor = Color.argb(Math.round(alpha * 0.65f), 0, 0, 0);

        if (editMode) {
            float pad = dp(2);
            editBorderPaint.setStrokeWidth(dp(1.5f));
            canvas.drawCircle(cx, cy, Math.min(cx, cy) - pad, editBgPaint);
            canvas.drawCircle(cx, cy, Math.min(cx, cy) - pad, editBorderPaint);
        }

        outlinePaint.setColor(outColor);
        outlinePaint.setStrokeWidth(thickPx + dp(1.5f));
        strokePaint.setColor(mainColor);
        strokePaint.setStrokeWidth(thickPx);
        outlineFillPaint.setColor(outColor);
        fillPaint.setColor(mainColor);

        if (shape == SHAPE_DOT) {
            float r = Math.max(thickPx * 0.6f, sizePx * 0.16f);
            canvas.drawCircle(cx, cy, r + dp(0.75f), outlineFillPaint);
            canvas.drawCircle(cx, cy, r, fillPaint);
        } else if (shape == SHAPE_CIRCLE) {
            float r = Math.max(thickPx, (sizePx - thickPx) / 2f);
            canvas.drawCircle(cx, cy, r, outlinePaint);
            canvas.drawCircle(cx, cy, r, strokePaint);
        } else if (shape == SHAPE_CROSS || shape == SHAPE_CROSS_DOT) {
            float half = sizePx / 2f;
            float gap = (shape == SHAPE_CROSS_DOT)
                ? Math.max(thickPx * 1.8f, sizePx * 0.2f)
                : Math.max(thickPx * 1.4f, sizePx * 0.15f);
            drawCross(canvas, cx, cy, half, gap, outlinePaint);
            drawCross(canvas, cx, cy, half, gap, strokePaint);
            if (shape == SHAPE_CROSS_DOT) {
                float r = Math.max(thickPx * 0.55f, dp(1.5f));
                canvas.drawCircle(cx, cy, r + dp(0.75f), outlineFillPaint);
                canvas.drawCircle(cx, cy, r, fillPaint);
            }
        }
    }

    private void drawCross(Canvas c, float cx, float cy, float half, float gap, Paint p) {
        if (half > gap + 1f) {
            c.drawLine(cx - half, cy, cx - gap, cy, p);
            c.drawLine(cx + gap, cy, cx + half, cy, p);
            c.drawLine(cx, cy - half, cx, cy - gap, p);
            c.drawLine(cx, cy + gap, cx, cy + half, p);
        } else {
            c.drawLine(cx - half, cy, cx + half, cy, p);
            c.drawLine(cx, cy - half, cx, cy + half, p);
        }
    }
}
