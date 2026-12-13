package com.tiiezhu.gamebooster;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Shader;
import android.view.View;

/**
 * Overlay filter visual layar (Mode View) non-touchable dengan 4 preset (Jelas, Terang, Vivid, Malam)
 * dan slider intensitas 0-100%. Murni lapisan warna/gradien transparan di atas layar.
 */
public class ViewModeOverlayView extends View {

    /** Spesifikasi murni Java agar pemetaan preset dan intensitas dapat diuji langsung di SelfCheck. */
    public static final class Spec {
        public static final String TITLE = "Mode View";
        public static final String BTN_START = "Aktifkan Mode View";
        public static final String BTN_STOP = "Matikan Mode View";

        public static final String PREF_PRESET = "view_mode_preset";
        public static final String PREF_INTENSITY = "view_mode_intensity";
        public static final String PREF_ENABLED = "view_mode_enabled";

        public static final String PRESET_JELAS = "jelas";
        public static final String PRESET_TERANG = "terang";
        public static final String PRESET_VIVID = "vivid";
        public static final String PRESET_MALAM = "malam";

        public static final String[] PRESET_IDS = {
            PRESET_JELAS, PRESET_TERANG, PRESET_VIVID, PRESET_MALAM
        };
        public static final String[] PRESET_LABELS = {
            "Jelas", "Terang", "Vivid", "Malam"
        };
        public static final String[] PRESET_DESCS = {
            "Kontras tepi halus dengan tint dingin tipis",
            "Lapisan cerah lembut untuk layar gelap",
            "Lapisan hangat-emas untuk warna terasa lebih hidup",
            "Redup hangat rendah biru agar mata nyaman di ruangan gelap"
        };

        public static final int MIN_INTENSITY = 0;
        public static final int MAX_INTENSITY = 100;
        public static final int DEFAULT_INTENSITY = 40;

        public static final String HONEST_NOTE =
            "Ini filter visual di atas layar (lapisan warna/gradien transparan), "
            + "bukan pendeteksi lawan dan tidak membuat lawan terlihat menembus tembok.";

        public static String normalizePreset(String raw) {
            if (raw != null) {
                for (String id : PRESET_IDS) {
                    if (id.equalsIgnoreCase(raw.trim())) return id;
                }
            }
            return PRESET_JELAS;
        }

        public static int presetIndex(String presetId) {
            String norm = normalizePreset(presetId);
            for (int i = 0; i < PRESET_IDS.length; i++) {
                if (PRESET_IDS[i].equals(norm)) return i;
            }
            return 0;
        }

        public static String presetLabel(String presetId) {
            return PRESET_LABELS[presetIndex(presetId)];
        }

        public static String presetDesc(String presetId) {
            return PRESET_DESCS[presetIndex(presetId)];
        }

        public static int clampIntensity(int pct) {
            if (pct < MIN_INTENSITY) return MIN_INTENSITY;
            if (pct > MAX_INTENSITY) return MAX_INTENSITY;
            return pct;
        }

        /**
         * Hitung 3 warna gradien vertikal (atas, tengah, bawah) dengan alpha aman agar layar
         * tidak pernah tertutup buram. Intensitas 0 selalu menghasilkan alpha 0 (transparan penuh).
         */
        public static int[] computeOverlayColors(String presetId, int intensityPct) {
            String p = normalizePreset(presetId);
            int pct = clampIntensity(intensityPct);
            if (pct <= 0) {
                return new int[] { 0x00000000, 0x00000000, 0x00000000 };
            }
            float f = pct / 100f;
            if (PRESET_TERANG.equals(p)) {
                int aEdge = Math.round(0x2C * f);
                int aMid = Math.round(0x3C * f);
                return new int[] {
                    (aEdge << 24) | 0xF5F3EE,
                    (aMid << 24) | 0xFFFFFF,
                    (aEdge << 24) | 0xF5F3EE
                };
            }
            if (PRESET_VIVID.equals(p)) {
                int aTop = Math.round(0x30 * f);
                int aMid = Math.round(0x22 * f);
                int aBot = Math.round(0x36 * f);
                return new int[] {
                    (aTop << 24) | 0xE8B968,
                    (aMid << 24) | 0xD99A4E,
                    (aBot << 24) | 0xC68A4A
                };
            }
            if (PRESET_MALAM.equals(p)) {
                int aEdge = Math.round(0x64 * f);
                int aMid = Math.round(0x52 * f);
                return new int[] {
                    (aEdge << 24) | 0x3A1E08,
                    (aMid << 24) | 0x522A0A,
                    (aEdge << 24) | 0x2A1404
                };
            }
            // PRESET_JELAS: kontras tepi halus + tint dingin tipis di tengah
            int aEdge = Math.round(0x3C * f);
            int aMid = Math.round(0x16 * f);
            return new int[] {
                (aEdge << 24) | 0x101820,
                (aMid << 24) | 0xD8E4EE,
                (aEdge << 24) | 0x101820
            };
        }

        public static String formatStatus(boolean active, String presetId, int intensityPct) {
            String lbl = presetLabel(presetId);
            int pct = clampIntensity(intensityPct);
            return (active ? "Aktif" : "Nonaktif") + " · Preset " + lbl + " (" + pct + "%)";
        }
    }

    private final Paint fillPaint = new Paint();
    private String presetId = Spec.PRESET_JELAS;
    private int intensityPct = Spec.DEFAULT_INTENSITY;
    private int lastH = 0;

    public ViewModeOverlayView(Context context) {
        super(context);
    }

    public void loadFromPrefs(SharedPreferences prefs) {
        if (prefs == null) return;
        applyConfig(
            prefs.getString(Spec.PREF_PRESET, Spec.PRESET_JELAS),
            prefs.getInt(Spec.PREF_INTENSITY, Spec.DEFAULT_INTENSITY)
        );
    }

    public void applyConfig(String preset, int intensity) {
        this.presetId = Spec.normalizePreset(preset);
        this.intensityPct = Spec.clampIntensity(intensity);
        rebuildShader(getHeight());
        invalidate();
    }

    private void rebuildShader(int h) {
        if (h <= 0) return;
        lastH = h;
        int[] cols = Spec.computeOverlayColors(presetId, intensityPct);
        fillPaint.setShader(new LinearGradient(
            0f, 0f, 0f, h,
            cols,
            new float[] { 0f, 0.5f, 1f },
            Shader.TileMode.CLAMP));
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        if (h > 0 && h != lastH) {
            rebuildShader(h);
        }
    }

    @Override
    protected void onDraw(Canvas canvas) {
        int w = getWidth();
        int h = getHeight();
        if (w <= 0 || h <= 0 || intensityPct <= 0) return;
        if (lastH != h) rebuildShader(h);
        canvas.drawRect(0f, 0f, w, h, fillPaint);
    }
}
