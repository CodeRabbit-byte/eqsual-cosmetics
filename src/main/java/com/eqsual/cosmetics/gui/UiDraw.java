package com.eqsual.cosmetics.gui;

import net.minecraft.client.gui.DrawContext;

import java.util.Map;

/** Small drawing helpers: rounded rectangles and pixel art, built from plain fills (cheap and portable). */
final class UiDraw {
    private UiDraw() {
    }

    static void rrect(DrawContext c, int x, int y, int w, int h, int r, int color) {
        if (w <= 0 || h <= 0 || (color >>> 24) == 0) {
            return;
        }
        r = Math.max(0, Math.min(r, Math.min(w, h) / 2));
        if (r == 0) {
            c.fill(x, y, x + w, y + h, color);
            return;
        }
        c.fill(x, y + r, x + w, y + h - r, color);
        for (int i = 0; i < r; i++) {
            double dy = r - i - 0.5;
            int inset = r - (int) Math.round(Math.sqrt(r * r - dy * dy));
            c.fill(x + inset, y + i, x + w - inset, y + i + 1, color);
            c.fill(x + inset, y + h - 1 - i, x + w - inset, y + h - i, color);
        }
    }

    /** Rounded rectangle with a 1px border. */
    static void card(DrawContext c, int x, int y, int w, int h, int r, int border, int fill) {
        rrect(c, x, y, w, h, r, border);
        rrect(c, x + 1, y + 1, w - 2, h - 2, Math.max(0, r - 1), fill);
    }

    /** Pixel art from rows of characters; '.' is transparent. */
    static void art(DrawContext c, String[] rows, Map<Character, Integer> palette, int x, int y) {
        for (int r = 0; r < rows.length; r++) {
            for (int col = 0; col < rows[r].length(); col++) {
                Integer color = palette.get(rows[r].charAt(col));
                if (color != null) {
                    c.fill(x + col, y + r, x + col + 1, y + r + 1, color);
                }
            }
        }
    }

    /** Single-colour pixel art ('#' pixels). */
    static void mono(DrawContext c, String[] rows, int x, int y, int color) {
        for (int r = 0; r < rows.length; r++) {
            for (int col = 0; col < rows[r].length(); col++) {
                if (rows[r].charAt(col) == '#') {
                    c.fill(x + col, y + r, x + col + 1, y + r + 1, color);
                }
            }
        }
    }
}
