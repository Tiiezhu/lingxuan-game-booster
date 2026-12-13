package com.tiiezhu.gamebooster;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.view.View;

/**
 * Tampilan visual Sound Radar (panah + bar Kiri / Tengah / Kanan + intensitas) dengan palet LingXuan.
 * Dipakai ulang di overlay mengambang maupun pratinjau langsung di panel Tools.
 */
public class SoundRadarView extends View {

    private final boolean overlayMode;
    private final Paint bgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint borderPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint trackPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint fillMutedPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint fillGoldPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint fillGlowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint arrowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint titlePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint subPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rectTmp = new RectF();
    private final Path arrowPath = new Path();

    private int direction = SoundRadarEngine.DIR_NONE;
    private int distance = SoundRadarEngine.DIST_NONE;
    private float intensity = 0f;
    private float leftBar = 0f;
    private float centerBar = 0f;
    private float rightBar = 0f;
    private boolean active = false;

    public SoundRadarView(Context context, boolean overlayMode) {
        super(context);
        this.overlayMode = overlayMode;

        bgPaint.setStyle(Paint.Style.FILL);
        bgPaint.setColor(overlayMode ? ThemeSpec.withAlpha(ThemeSpec.OBSIDIAN, 0xD8) : ThemeSpec.SUB_ROW);

        borderPaint.setStyle(Paint.Style.STROKE);
        borderPaint.setColor(overlayMode ? ThemeSpec.withAlpha(ThemeSpec.ACCENT, 0x7A) : ThemeSpec.HAIRLINE);
        borderPaint.setStrokeWidth(dp(1f));

        trackPaint.setStyle(Paint.Style.FILL);
        trackPaint.setColor(ThemeSpec.CHARCOAL);

        fillMutedPaint.setStyle(Paint.Style.FILL);
        fillMutedPaint.setColor(ThemeSpec.SMOKE);

        fillGoldPaint.setStyle(Paint.Style.FILL);
        fillGoldPaint.setColor(ThemeSpec.ACCENT);

        fillGlowPaint.setStyle(Paint.Style.FILL);
        fillGlowPaint.setColor(ThemeSpec.ACCENT_GLOW);

        arrowPaint.setStyle(Paint.Style.STROKE);
        arrowPaint.setStrokeWidth(dp(2f));
        arrowPaint.setStrokeCap(Paint.Cap.ROUND);
        arrowPaint.setStrokeJoin(Paint.Join.ROUND);

        titlePaint.setColor(ThemeSpec.TEXT);
        titlePaint.setTextSize(sp(ThemeSpec.TEXT_SMALL_SP));
        titlePaint.setTypeface(Typeface.create(Typeface.MONOSPACE, Typeface.BOLD));

        subPaint.setColor(ThemeSpec.TEXT_MUTED);
        subPaint.setTextSize(sp(ThemeSpec.TEXT_SMALL_SP));
        subPaint.setTypeface(Typeface.SANS_SERIF);
    }

    public void updateState(boolean isActive, int dir, float inten, float lBar, float cBar, float rBar) {
        updateState(isActive, dir, SoundRadarEngine.DIST_NONE, inten, lBar, cBar, rBar);
    }

    public void updateState(boolean isActive, int dir, int dist, float inten, float lBar, float cBar, float rBar) {
        this.active = isActive;
        this.direction = isActive ? dir : SoundRadarEngine.DIR_NONE;
        this.distance = (isActive && dir != SoundRadarEngine.DIR_NONE) ? dist : SoundRadarEngine.DIST_NONE;
        this.intensity = isActive ? clamp01(inten) : 0f;
        this.leftBar = isActive ? clamp01(lBar) : 0f;
        this.centerBar = isActive ? clamp01(cBar) : 0f;
        this.rightBar = isActive ? clamp01(rBar) : 0f;
        invalidate();
    }

    public void updateSnapshot(SoundRadarEngine.Snapshot snap) {
        if (snap == null) {
            updateState(false, SoundRadarEngine.DIR_NONE, SoundRadarEngine.DIST_NONE, 0f, 0f, 0f, 0f);
            return;
        }
        updateState(true, snap.direction, snap.distance, snap.intensity, snap.leftBar, snap.centerBar, snap.rightBar);
    }

    private static float clamp01(float v) {
        return v < 0f ? 0f : (v > 1f ? 1f : v);
    }

    private float dp(float v) {
        return v * getResources().getDisplayMetrics().density;
    }

    private float sp(float v) {
        return v * getResources().getDisplayMetrics().scaledDensity;
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        int defW = Math.round(dp(overlayMode ? 264f : 320f));
        int defH = Math.round(dp(overlayMode ? 90f : 100f));
        int w = resolveSize(defW, widthMeasureSpec);
        int h = resolveSize(defH, heightMeasureSpec);
        setMeasuredDimension(w, h);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        int w = getWidth();
        int h = getHeight();
        if (w <= 0 || h <= 0) return;

        float pad = dp(10f);
        float r = dp(ThemeSpec.CORNER_BTN_DP);
        rectTmp.set(dp(1f), dp(1f), w - dp(1f), h - dp(1f));
        canvas.drawRoundRect(rectTmp, r, r, bgPaint);
        canvas.drawRoundRect(rectTmp, r, r, borderPaint);

        // Baris atas: label "Sound Radar" kiri, arah + intensitas kanan
        float topBaseline = pad + titlePaint.getTextSize();
        titlePaint.setColor(ThemeSpec.TEXT);
        canvas.drawText("Sound Radar", pad, topBaseline, titlePaint);

        int pct = Math.round(intensity * 100f);
        String distPart = (direction != SoundRadarEngine.DIR_NONE && distance != SoundRadarEngine.DIST_NONE)
            ? (" · " + SoundRadarEngine.Spec.distanceLabel(distance)) : "";
        String rightText = !active
            ? "Nonaktif"
            : (direction == SoundRadarEngine.DIR_NONE
                ? "Hening 0%"
                : (SoundRadarEngine.Spec.directionLabel(direction) + distPart + " " + pct + "%"));
        titlePaint.setColor(direction != SoundRadarEngine.DIR_NONE ? ThemeSpec.ACCENT_GLOW : ThemeSpec.TEXT_MUTED);
        float rw = titlePaint.measureText(rightText);
        canvas.drawText(rightText, w - pad - rw, topBaseline, titlePaint);

        // 3 sektor: Kiri | Tengah | Kanan (panah + bar intensitas)
        float secTop = topBaseline + dp(10f);
        float secGap = dp(8f);
        float secW = (w - pad * 2f - secGap * 2f) / 3f;
        float barH = dp(10f);
        float arrowCy = secTop + dp(9f);
        float barTop = arrowCy + dp(10f);

        drawSector(canvas, pad, secW, arrowCy, barTop, barH,
            SoundRadarEngine.DIR_LEFT, leftBar, "Kiri");
        drawSector(canvas, pad + secW + secGap, secW, arrowCy, barTop, barH,
            SoundRadarEngine.DIR_CENTER, centerBar, "Tengah");
        drawSector(canvas, pad + (secW + secGap) * 2f, secW, arrowCy, barTop, barH,
            SoundRadarEngine.DIR_RIGHT, rightBar, "Kanan");

        // Baris bawah: perkiraan jarak jujur (juga tampil di overlay mode)
        float distBaseline = barTop + barH + dp(overlayMode ? 14f : 26f);
        if (distBaseline < h - dp(4f)) {
            String distText = !active
                ? (SoundRadarEngine.Spec.DISTANCE_HONEST_LABEL + ": -")
                : (SoundRadarEngine.Spec.DISTANCE_HONEST_LABEL + ": "
                    + (direction == SoundRadarEngine.DIR_NONE ? "-" : SoundRadarEngine.Spec.distanceLabel(distance)));
            subPaint.setColor(direction != SoundRadarEngine.DIR_NONE ? ThemeSpec.ACCENT_GLOW : ThemeSpec.TEXT_MUTED);
            canvas.drawText(distText, pad, distBaseline, subPaint);
        }
    }

    private void drawSector(Canvas canvas, float x, float w, float arrowCy, float barTop, float barH,
                            int sectorDir, float level, String label) {
        boolean isPrimary = active && (direction == sectorDir) && level > 0.08f;
        float cx = x + w * 0.5f;
        float arrowSz = dp(5.5f);

        // Panah vektor (kiri <, tengah ^, kanan >)
        arrowPath.reset();
        if (sectorDir == SoundRadarEngine.DIR_LEFT) {
            arrowPath.moveTo(cx + arrowSz * 0.5f, arrowCy - arrowSz);
            arrowPath.lineTo(cx - arrowSz * 0.7f, arrowCy);
            arrowPath.lineTo(cx + arrowSz * 0.5f, arrowCy + arrowSz);
        } else if (sectorDir == SoundRadarEngine.DIR_RIGHT) {
            arrowPath.moveTo(cx - arrowSz * 0.5f, arrowCy - arrowSz);
            arrowPath.lineTo(cx + arrowSz * 0.7f, arrowCy);
            arrowPath.lineTo(cx - arrowSz * 0.5f, arrowCy + arrowSz);
        } else {
            arrowPath.moveTo(cx - arrowSz, arrowCy + arrowSz * 0.45f);
            arrowPath.lineTo(cx, arrowCy - arrowSz * 0.75f);
            arrowPath.lineTo(cx + arrowSz, arrowCy + arrowSz * 0.45f);
        }
        arrowPaint.setColor(isPrimary
            ? ThemeSpec.ACCENT_GLOW
            : (level > 0.12f ? ThemeSpec.ACCENT : ThemeSpec.TEXT_MUTED));
        canvas.drawPath(arrowPath, arrowPaint);

        // Track bar + isi intensitas
        float br = dp(4f);
        rectTmp.set(x, barTop, x + w, barTop + barH);
        canvas.drawRoundRect(rectTmp, br, br, trackPaint);

        if (level > 0.02f) {
            float fillW = Math.max(dp(4f), w * level);
            Paint fp = isPrimary ? fillGlowPaint : (level > 0.35f ? fillGoldPaint : fillMutedPaint);
            if (sectorDir == SoundRadarEngine.DIR_LEFT) {
                rectTmp.set(x + w - fillW, barTop, x + w, barTop + barH);
            } else if (sectorDir == SoundRadarEngine.DIR_CENTER) {
                float half = fillW * 0.5f;
                rectTmp.set(cx - half, barTop, cx + half, barTop + barH);
            } else {
                rectTmp.set(x, barTop, x + fillW, barTop + barH);
            }
            canvas.drawRoundRect(rectTmp, br, br, fp);
        }

        if (!overlayMode) {
            subPaint.setColor(isPrimary ? ThemeSpec.ACCENT_GLOW : ThemeSpec.TEXT_MUTED);
            float lw = subPaint.measureText(label);
            canvas.drawText(label, cx - lw * 0.5f, barTop + barH + dp(13f), subPaint);
        }
    }
}
