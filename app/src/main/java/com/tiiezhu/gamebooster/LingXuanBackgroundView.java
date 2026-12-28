package com.tiiezhu.gamebooster;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Shader;
import android.os.Build;
import android.provider.Settings;
import android.view.View;

/**
 * Latar LingXuan (凌玄) statis: gradasi obsidian tunggal tanpa loop animasi atau partikel.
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

        public static final int MAX_AMBIENT_PARTICLES = 0;
        public static final long FRAME_INTERVAL_MS = 33L;

        public static boolean isReducedMotionScale(float animatorDurationScale) {
            return animatorDurationScale <= 0f;
        }
    }

    private final Paint bgPaint = new Paint();
    private boolean reducedMotion = false;

    public LingXuanBackgroundView(Context context) {
        super(context);
        setClickable(false);
        setFocusable(false);
        setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        reducedMotion = checkReducedMotion(context);
        bgPaint.setColor(ThemeSpec.BG);
    }

    public void setHomeVisible(boolean visible) {
        // Latar statis tidak menjalankan loop gambar ulang per panel.
    }

    public void setMotionDisabled(boolean disabled) {
        // Latar statis selalu tanpa animasi.
    }

    private void updateBgShader(int h) {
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

    public boolean isReducedMotion() {
        return reducedMotion;
    }

    public void resumeAnimation() {
        reducedMotion = checkReducedMotion(getContext());
    }

    public void pauseAnimation() {
        // Latar statis tidak punya loop aktif.
    }

    @Override
    protected void onDraw(Canvas canvas) {
        int w = getWidth(), h = getHeight();
        if (w <= 0 || h <= 0) return;
        canvas.drawRect(0, 0, w, h, bgPaint);
    }
}
