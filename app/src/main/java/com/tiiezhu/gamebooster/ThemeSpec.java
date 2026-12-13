package com.tiiezhu.gamebooster;

/**
 * Single-palette LingXuan design tokens + 9-pass AI Unslop geometry, 4dp grid, nested radii, and motion specs.
 * Pure Java (no android.* imports) so SelfCheck verifies palette, spacing, radii, and WCAG contrast directly.
 */
public final class ThemeSpec {

    private ThemeSpec() {}

    // Core LingXuan Palette (unchanged)
    public static final int OBSIDIAN = 0xFF111111;
    public static final int CHARCOAL = 0xFF252525;
    public static final int SMOKE = 0xFF777777;
    public static final int ASH_WHITE = 0xFFD6D3CE;
    public static final int ANTIQUE_GOLD = 0xFFC6A46A;
    public static final int SOFT_GOLD_GLOW = 0xFFE8CC91;
    public static final int DEEP_SHADOW = 0xFF090909;

    // Semantic Surfaces & Three Text Roles (single LingXuan neutral ramp + one gold accent, contrast >= 4.5:1)
    public static final int BG = OBSIDIAN;
    public static final int BG_DEEP = DEEP_SHADOW;
    public static final int SIDEBAR_BG = 0xFF0E0E0E;
    public static final int CARD = CHARCOAL;
    public static final int CARD_OPAQUE = CHARCOAL;
    public static final int SURFACE_RAISED = 0xFF2D2D2D;
    public static final int SURFACE_QUIET = 0xFF1C1C1C;
    public static final int SUB_ROW = 0xFF1A1A1A;
    public static final int SUB_ROW_OPAQUE = 0xFF1A1A1A;
    public static final int SUB_ROW_ACTIVE = SURFACE_RAISED;
    public static final int HAIRLINE = 0x1AD6D3CE;      // ~10% Ash White quiet hairline
    public static final int BORDER = 0x1FD6D3CE;        // ~12% Ash White quiet border
    public static final int BORDER_STRONG = ANTIQUE_GOLD;
    public static final int TEXT = ASH_WHITE;           // Role 1: Primary
    public static final int TEXT_SECONDARY = 0xFFB5B0A7;// Role 2: Secondary
    public static final int TEXT_MUTED = 0xFFA8A39A;    // Role 3: Muted (>= 5.8:1 on charcoal)
    public static final int ACCENT = ANTIQUE_GOLD;
    public static final int ACCENT_GLOW = SOFT_GOLD_GLOW;
    public static final int ACCENT_DARK = 0xFF9E7D46;
    public static final int ON_ACCENT = DEEP_SHADOW;
    public static final int STATUS_OK = 0xFF8CC493;
    public static final int STATUS_DANGER = 0xFFE08E86;
    public static final int DANGER_BG = 0xFF3A1D1D;
    public static final int DANGER_BORDER = 0x66E08E86;
    public static final int DISABLED_BG = 0xFF1B1B1B;
    public static final int DISABLED_BORDER = 0x1AD6D3CE;
    public static final int DISABLED_TEXT = 0xFF9A968F;
    public static final int OUTLINE_BTN_BG = 0xFF1C1C1C;
    public static final int RIPPLE_GOLD = 0x26C6A46A;
    public static final int RIPPLE_ON_GOLD = 0x26090909;

    // 4dp Spacing Grid & App Proportions (Pass 1 & Pass 6)
    public static final int SPACE_GRID_DP = 4;
    public static final int SPACE_UNIT_DP = 8;
    public static final int SPACE_ITEM_DP = 8;
    public static final int SPACE_CARD_PAD_DP = 12;
    public static final int SPACE_GROUP_DP = 16;
    public static final int SPACE_SECTION_DP = 24;
    public static final int SPACE_GUTTER_DP = 16;
    public static final int SIDEBAR_WIDTH_DP = 240;
    public static final int TOUCH_TARGET_MIN_DP = 48;
    public static final int ACCENT_STRIP_DP = 3;
    public static final int ICON_SIZE_DP = 16;
    public static final float ICON_STROKE_DP = 1.5f;

    // Nested Radii (Pass 7: controls 8-10dp, cards 12-16dp, outer - inner >= 4dp)
    public static final int CORNER_CARD_DP = 16;
    public static final int CORNER_BTN_DP = 8;
    public static final int CORNER_PILL_DP = 8;
    public static final int CORNER_SMALL_DP = 6;

    // Typography Hierarchy (Pass 5: 20 / 16 / 13 / 11sp, sentence case, zero wide tracking)
    public static final int TEXT_APP_TITLE_SP = 20;
    public static final int TEXT_SECTION_TITLE_SP = 16;
    public static final int TEXT_BODY_SP = 13;
    public static final int TEXT_SMALL_SP = 11;
    public static final float HEADING_LETTER_SPACING = 0.0f;

    // Motion (Pass 9 + v2.16: single ease-out curve cubic-bezier(0.22, 1, 0.36, 1) + short durations)
    public static final float EASE_X1 = 0.22f;
    public static final float EASE_Y1 = 1.0f;
    public static final float EASE_X2 = 0.36f;
    public static final float EASE_Y2 = 1.0f;
    public static final long MOTION_SHORT_MS = 160L;
    public static final long MOTION_MEDIUM_MS = 220L;
    public static final long MOTION_STAGGER_MS = 38L;
    public static final int MOTION_STAGGER_MAX_ITEMS = 6;
    public static final float PRESS_SCALE = 0.975f;

    // Variasi visual kartu dalam sistem yang sama (bukan template seragam)
    public static final int CARD_STYLE_HERO = 0;
    public static final int CARD_STYLE_STANDARD = 1;
    public static final int CARD_STYLE_QUIET = 2;

    /**
     * Gerbang gerak murni Java (v2.16):
     * Reduced Motion sistem ATAU profil Kompetisi (animasi 0.0x) mematikan semua animasi total.
     */
    public static final class MotionGate {
        public static boolean isMotionDisabled(boolean reducedMotion, String activeProfileId) {
            if (reducedMotion) return true;
            return "kompetisi".equalsIgnoreCase(activeProfileId);
        }

        public static boolean shouldAnimate(boolean reducedMotion, String activeProfileId, boolean viewVisible) {
            return viewVisible && !isMotionDisabled(reducedMotion, activeProfileId);
        }

        public static long effectiveDurationMs(long baseMs, boolean reducedMotion, String activeProfileId) {
            return isMotionDisabled(reducedMotion, activeProfileId) ? 0L : Math.max(0L, baseMs);
        }
    }

    public static final double MIN_CONTRAST_NORMAL = 4.5;

    public static int withAlpha(int argb, int alpha) {
        int a = alpha < 0 ? 0 : (alpha > 255 ? 255 : alpha);
        return (a << 24) | (argb & 0x00FFFFFF);
    }

    private static double linearChannel(int c8) {
        double c = c8 / 255.0;
        return (c <= 0.03928) ? (c / 12.92) : Math.pow((c + 0.055) / 1.055, 2.4);
    }

    public static double relativeLuminance(int argb) {
        double r = linearChannel((argb >> 16) & 0xFF);
        double g = linearChannel((argb >> 8) & 0xFF);
        double b = linearChannel(argb & 0xFF);
        return 0.2126 * r + 0.7152 * g + 0.0722 * b;
    }

    /** WCAG 2.1 contrast ratio between two opaque RGB colors (1.0 .. 21.0). */
    public static double contrastRatio(int fg, int bg) {
        double l1 = relativeLuminance(fg);
        double l2 = relativeLuminance(bg);
        double lighter = Math.max(l1, l2);
        double darker = Math.min(l1, l2);
        return (lighter + 0.05) / (darker + 0.05);
    }
}
