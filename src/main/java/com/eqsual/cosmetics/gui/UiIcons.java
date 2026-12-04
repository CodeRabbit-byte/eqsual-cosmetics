package com.eqsual.cosmetics.gui;

import net.minecraft.client.gui.DrawContext;

import java.util.Map;

/** Pixel icons and original decorations (all drawn in code; nothing copied from any official artwork). */
final class UiIcons {
    private UiIcons() {
    }

    static final String[] HOME = {"...#...", "..###..", ".#####.", "#######", ".##.##.", ".##.##.", ".##.##."};
    static final String[] GRID = {"###.###", "###.###", "###.###", ".......", "###.###", "###.###", "###.###"};
    static final String[] HEAD = {"..###..", ".#####.", ".#####.", "..###..", ".#####.", "#######", "#######"};
    static final String[] BACK = {".#####.", "#######", "#.....#", "#.###.#", "#.###.#", "#.....#", ".#####."};
    static final String[] FLOAT = {"...#...", "...#...", "..###..", "#######", "..###..", "...#...", "...#..."};
    static final String[] SHOULDER = {"#.....#", "##...##", "#######", "#.#.#.#", "#######", ".#.#.#.", ".#####."};
    static final String[] CAPE = {"#######", "#######", ".#####.", ".#####.", "..###..", "..###..", "...#..."};
    static final String[] HEART = {".##.##.", "#######", "#######", ".#####.", "..###..", "...#...", "......."};
    static final String[] GEAR = {"...#...", ".#.#.#.", "..###..", "###.###", "..###..", ".#.#.#.", "...#..."};

    static final String[] STAR = {"...#...", "..###..", "#######", ".#####.", "..###..", ".##.##."};
    static final String[] SMALL_HEART = {".#.#.", "#####", ".###.", "..#.."};
    static final String[] CHECK = {"......#", ".....#.", "#...#..", ".#.#...", "..#...."};
    static final String[] PAW = {".#..#.", "#.##.#", "..##..", ".####.", ".#..#."};

    /** Original cat-face logo with a bow: round face, pointed ears, whiskers. 18x13. */
    static void kittyLogo(DrawContext c, int x, int y) {
        int rose = 0xFFE0688F, white = 0xFFFFFFFF, dark = 0xFF5A3A4A, pink = 0xFFFF6FA5, nose = 0xFFFFB347;
        // ears
        c.fill(x + 2, y, x + 4, y + 1, rose);
        c.fill(x + 1, y + 1, x + 5, y + 2, rose);
        c.fill(x + 12, y, x + 14, y + 1, rose);
        c.fill(x + 11, y + 1, x + 15, y + 2, rose);
        c.fill(x + 2, y + 1, x + 4, y + 2, white);
        c.fill(x + 12, y + 1, x + 14, y + 2, white);
        // face
        UiDraw.card(c, x, y + 2, 16, 10, 4, rose, white);
        // eyes, nose, whiskers
        c.fill(x + 4, y + 6, x + 5, y + 8, dark);
        c.fill(x + 11, y + 6, x + 12, y + 8, dark);
        c.fill(x + 7, y + 8, x + 9, y + 9, nose);
        c.fill(x - 2, y + 6, x + 1, y + 7, rose);
        c.fill(x - 2, y + 9, x + 1, y + 10, rose);
        c.fill(x + 15, y + 6, x + 18, y + 7, rose);
        c.fill(x + 15, y + 9, x + 18, y + 10, rose);
        // bow on the right ear
        c.fill(x + 10, y, x + 12, y + 3, pink);
        c.fill(x + 15, y, x + 17, y + 3, pink);
        c.fill(x + 12, y + 1, x + 15, y + 2, 0xFFFF4F90);
    }

    /** Tiny bow, used as a corner/selection decoration in the Hello Kitty theme. 7x4. */
    static void bow(DrawContext c, int x, int y, int color) {
        c.fill(x, y, x + 3, y + 4, color);
        c.fill(x + 4, y, x + 7, y + 4, color);
        c.fill(x + 3, y + 1, x + 4, y + 3, Theme.lerp(color, 0xFF000000, 0.25f));
    }

    static void heart(DrawContext c, int x, int y, int color) {
        UiDraw.mono(c, SMALL_HEART, x, y, color);
    }

    static final Map<Character, Integer> NONE = Map.of();
}
