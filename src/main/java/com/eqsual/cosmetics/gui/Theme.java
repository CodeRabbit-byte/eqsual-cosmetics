package com.eqsual.cosmetics.gui;

import com.eqsual.cosmetics.state.CosmeticConfig;

/**
 * A complete colour/shape palette. Every piece of UI reads {@link #current()} when it draws, so
 * switching themes updates the whole interface on the next frame with no mixed colours.
 */
public final class Theme {
    public final String id;
    public final String nameKey;
    public final boolean kitty;
    public final int radius;
    public final int panel, panelAlt, card, cardHover, cardSelected;
    public final int border, borderStrong;
    public final int text, muted, dim;
    public final int accent, accentHover, onAccent, accentSoft;
    public final int track, overlay;

    private Theme(String id, boolean kitty, int radius,
                  int panel, int panelAlt, int card, int cardHover, int cardSelected,
                  int border, int borderStrong, int text, int muted, int dim,
                  int accent, int accentHover, int onAccent, int accentSoft, int track, int overlay) {
        this.id = id;
        this.nameKey = "eqsual_cosmetics.theme." + id;
        this.kitty = kitty;
        this.radius = radius;
        this.panel = panel;
        this.panelAlt = panelAlt;
        this.card = card;
        this.cardHover = cardHover;
        this.cardSelected = cardSelected;
        this.border = border;
        this.borderStrong = borderStrong;
        this.text = text;
        this.muted = muted;
        this.dim = dim;
        this.accent = accent;
        this.accentHover = accentHover;
        this.onAccent = onAccent;
        this.accentSoft = accentSoft;
        this.track = track;
        this.overlay = overlay;
    }

    /** Dark gray, white and red. Minimal, flat, small radius. */
    public static final Theme CLASSIC = new Theme("classic", false, 3,
            0xFF1E1F23, 0xFF17181B, 0xFF2A2B31, 0xFF34353C, 0xFF3A2327,
            0xFF3A3C44, 0xFF55575F, 0xFFF4F4F6, 0xFFA6A8B3, 0xFF6C6F7B,
            0xFFE5383B, 0xFFFF5558, 0xFFFFFFFF, 0xFF3B2024, 0xFF303238, 0x99000000);

    /** Pink and white, rounded, with original kitty-inspired decorations. */
    public static final Theme KITTY = new Theme("kitty", true, 6,
            0xFFFFF5F9, 0xFFFFE6EF, 0xFFFFFFFF, 0xFFFFEEF4, 0xFFFFD9E6,
            0xFFFFC9DC, 0xFFFF9DBD, 0xFF5A3A4A, 0xFF9C7A8C, 0xFFC9AFBC,
            0xFFFF6FA5, 0xFFFF8FBA, 0xFFFFFFFF, 0xFFFFE0EB, 0xFFFFD6E4, 0x66FFD6E6);

    /** The earlier black, white and light-blue look. */
    public static final Theme MIDNIGHT = new Theme("midnight", false, 2,
            0xFF0A0B10, 0xFF07080C, 0xFF12151D, 0xFF1A2130, 0xFF12232F,
            0xFF2A303C, 0xFF3C4A5E, 0xFFF2F6FA, 0xFF8793A3, 0xFF4A5362,
            0xFF8FD8FF, 0xFFB9E7FF, 0xFF05070A, 0xFF16303F, 0xFF1E2430, 0x99000000);

    public static final Theme[] ALL = {CLASSIC, KITTY, MIDNIGHT};

    public static Theme byId(String id) {
        for (Theme t : ALL) {
            if (t.id.equals(id)) {
                return t;
            }
        }
        return CLASSIC;
    }

    public static Theme current() {
        return byId(CosmeticConfig.theme);
    }

    /** Switch theme and persist it. Remembers the last non-Hello-Kitty theme for the ON/OFF toggle. */
    public static void set(Theme t) {
        CosmeticConfig.theme = t.id;
        if (!t.kitty) {
            CosmeticConfig.baseTheme = t.id;
        }
        CosmeticConfig.save();
    }

    public int buttonRadius(int height) {
        return kitty ? Math.min(height / 2, 7) : radius;
    }

    public static int lerp(int a, int b, float t) {
        t = Math.max(0f, Math.min(1f, t));
        int aa = a >>> 24, ar = a >> 16 & 255, ag = a >> 8 & 255, ab = a & 255;
        int ba = b >>> 24, br = b >> 16 & 255, bg = b >> 8 & 255, bb = b & 255;
        return (int) (aa + (ba - aa) * t) << 24 | (int) (ar + (br - ar) * t) << 16
                | (int) (ag + (bg - ag) * t) << 8 | (int) (ab + (bb - ab) * t);
    }

    public static int alpha(int rgb, float alpha) {
        return ((int) (Math.max(0f, Math.min(1f, alpha)) * 255) << 24) | (rgb & 0xFFFFFF);
    }
}
