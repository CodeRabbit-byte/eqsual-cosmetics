package com.eqsual.cosmetics.gui;

/** Colours for the cosmetic menu (ARGB). */
final class MenuTheme {
    static final int PANEL = 0xF0101018;
    static final int PANEL_BORDER = 0xFF2B2F45;
    static final int INSET = 0xFF14141F;
    static final int CELL = 0xFF1B1B2B;
    static final int CELL_HOVER = 0xFF26263D;
    static final int CELL_SELECTED = 0xFF2C2650;
    static final int ACCENT = 0xFF7C5CFF;
    static final int ACCENT_2 = 0xFF3DE0FF;
    static final int TEXT = 0xFFEDEFFA;
    static final int MUTED = 0xFF8A8FA8;
    static final int GREEN = 0xFF47E08A;
    static final int GOLD = 0xFFFFC94A;
    static final int PILL = 0xFF1E1F31;
    static final int PILL_ACTIVE = 0xFF4A3AA8;

    private MenuTheme() {
    }

    static int lerp(int a, int b, float t) {
        int ar = a >> 16 & 255, ag = a >> 8 & 255, ab = a & 255;
        int br = b >> 16 & 255, bg = b >> 8 & 255, bb = b & 255;
        int r = (int) (ar + (br - ar) * t), g = (int) (ag + (bg - ag) * t), bl = (int) (ab + (bb - ab) * t);
        return 0xFF000000 | r << 16 | g << 8 | bl;
    }
}
