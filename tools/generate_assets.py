#!/usr/bin/env python3
"""
eqsual Cosmetics - asset generator.

Single source of truth for every built-in cosmetic. Running this script writes, per cosmetic:
  assets/eqsual_cosmetics/cosmetics/<id>.json        geometry (boxes in head-space pixels)
  assets/eqsual_cosmetics/textures/cosmetic/<id>.png pixel-art texture (Minecraft box UV layout)
  assets/eqsual_cosmetics/textures/icon/<id>.png     32x32 menu icon
plus the mod icon.

Coordinates are Minecraft head-model units (1 unit = 1 pixel = 1/16 block), origin at the head
pivot (the neck). Y points DOWN, so the top of the head is y=-8 and the skin hat layer reaches
y=-8.5. The front of the face is -Z.

Adding a cosmetic: call cos(...) below, or hand-write a JSON + PNG pair (see README).
Requires: Pillow.   Usage: python3 tools/generate_assets.py
"""
import json
import math
import os
import random

from PIL import Image, ImageDraw, ImageFont

HERE = os.path.dirname(os.path.abspath(__file__))
RES = os.path.normpath(os.path.join(HERE, "..", "src", "main", "resources", "assets", "eqsual_cosmetics"))


# ----------------------------------------------------------------------------- colour helpers
def hx(h):
    h = h.lstrip("#")
    return tuple(int(h[i:i + 2], 16) for i in (0, 2, 4))


def shade(c, f):
    return tuple(max(0, min(255, int(round(v * f)))) for v in c[:3])


# ----------------------------------------------------------------------------- spec helpers
COSMETICS = []


def P(name, o, s, color, **kw):
    d = dict(name=name, o=tuple(o), s=tuple(s), color=color)
    d.update(kw)
    return d


def cos(cid, name, category, order, parts, og=False, tags=(), fullbright=False, slot="head", motion="none"):
    COSMETICS.append(dict(id=cid, name=name, category=category, order=order, parts=parts,
                          og=og, tags=list(tags), fullbright=fullbright, slot=slot, motion=motion))


def mirror(parts):
    """Mirror parts across the X axis (for left/right pairs)."""
    out = []
    for p in parts:
        q = dict(p)
        ox, oy, oz = p["o"]
        w, _, _ = p["s"]
        q["o"] = (-(ox + w), oy, oz)
        if "pivot" in p:
            px, py, pz = p["pivot"]
            q["pivot"] = (-px, py, pz)
        if "rot" in p:
            rx, ry, rz = p["rot"]
            q["rot"] = (rx, -ry, -rz)
        q["name"] = p["name"] + "_r"
        if p.get("parent"):
            q["parent"] = p["parent"] + "_r"
        a = p.get("anim")
        if a and a.get("type") == "rot" and a.get("axis") in ("y", "z"):
            q["anim"] = dict(a, amp=-a["amp"])
        out.append(q)
    return out


def spikes(prefix, color, base_top, hc, hm, pearl=None, pattern=None, c2=None):
    """Eight crown points around a band: four corners (height hc) and four mids (height hm)."""
    parts = []
    for sx in (-1, 1):
        for sz in (-1, 1):
            x0 = -4.75 if sx < 0 else 2.75
            z0 = -4.75 if sz < 0 else 2.75
            parts.append(P(f"{prefix}_c{sx}{sz}", (x0, base_top - hc, z0), (2, hc, 2), color,
                           pattern=pattern, c2=c2))
            if pearl:
                parts.append(P(f"{prefix}_pearl{sx}{sz}", (x0 + 0.5, base_top - hc - 1, z0 + 0.5),
                               (1, 1, 1), pearl, pattern="gem"))
    for name, o in (("f", (-1, base_top - hm, -4.75)), ("b", (-1, base_top - hm, 2.75)),
                    ("l", (-4.75, base_top - hm, -1)), ("r", (2.75, base_top - hm, -1))):
        parts.append(P(f"{prefix}_m{name}", o, (2, hm, 2), color, pattern=pattern, c2=c2))
    return parts


# ----------------------------------------------------------------------------- patterns
# A pattern receives (face, x, y, w, h, part) and returns an RGB tuple, None (use base) or "hole".
BAG_HOLES = {(2, 7), (3, 7), (1, 8), (2, 8), (3, 8), (2, 9), (3, 9),
             (6, 7), (7, 7), (6, 8), (7, 8), (8, 8), (6, 9), (7, 9)}
BAG_MOUTH = {(1, 10), (8, 10), (2, 11), (3, 11), (4, 11), (5, 11), (6, 11), (7, 11)}


def pat_cardboard(face, x, y, w, h, p):
    """Crumpled brown paper bag: ragged eye holes, marker smile, creases, dirty hem."""
    base = hx(p["color"])
    if face == "front":
        if (x, y) in BAG_HOLES:
            return "hole"
        if (x, y) in BAG_MOUTH:
            return (28, 20, 14)
        if any(((x + dx, y + dy) in BAG_HOLES) for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1))):
            return shade(base, 0.5)
    if (x * 2 + y) % 9 == 0:
        return shade(base, 0.84)
    if face == "back" and x == w // 2:
        return shade(base, 0.82)
    if y == h - 1:
        return shade(base, 0.8)
    if y % 4 == 0:
        return shade(base, 0.95)
    if (x * 7 + y * 3) % 11 == 0:
        return shade(base, 1.08)
    return None


PUMPKIN_FACE = [
    "..........",
    "..........",
    "..#....#..",
    ".###..###.",
    ".###..###.",
    "....##....",
    ".#......#.",
    ".########.",
    "..#.##.#..",
    "..........",
]


def pat_pumpkin(face, x, y, w, h, p):
    base = hx(p["color"])
    if face == "front":
        carved = PUMPKIN_FACE[y][x] == "#"
        if carved:
            above = y > 0 and PUMPKIN_FACE[y - 1][x] == "#"
            return (255, 200, 70) if above else (205, 120, 30)
    if x % 3 == 0:
        return shade(base, 0.86)
    return None


def pat_gem(face, x, y, w, h, p):
    base = hx(p["color"])
    if x == 0 and y == 0:
        return shade(base, 1.55)
    if x == w - 1 and y == h - 1:
        return shade(base, 0.7)
    return None


def pat_gold(face, x, y, w, h, p):
    base = hx(p["color"])
    if face in ("front", "back", "left", "right"):
        if y == 0:
            return shade(base, 1.14)
        if y == h - 1:
            return shade(base, 0.82)
        if x % 3 == 0 and 0 < y < h - 1:
            return shade(base, 0.9)
    return None


def pat_ember(face, x, y, w, h, p):
    if (x * 7 + y * 13) % 5 == 0:
        return (255, 140, 30)
    if (x * 3 + y * 5) % 7 == 0:
        return (40, 10, 5)
    return None


def pat_ice(face, x, y, w, h, p):
    base = hx(p["color"])
    if (x + y) % 4 == 0:
        return shade(base, 1.18)
    if (x - y) % 5 == 0:
        return shade(base, 0.88)
    return None


def pat_wool(face, x, y, w, h, p):
    base = hx(p["color"])
    return shade(base, 1.04 if (x + y) % 2 == 0 else 0.95)


def pat_knit(face, x, y, w, h, p):
    base = hx(p["color"])
    c2 = hx(p.get("c2", "#ffffff"))
    if face in ("front", "back", "left", "right"):
        if y % 6 in (2, 3):
            return c2 if (x + y) % 2 == 0 else base
        return shade(base, 1.05 if x % 2 == 0 else 0.93)
    return shade(base, 1.05 if (x + y) % 2 == 0 else 0.93)


def pat_ribs(face, x, y, w, h, p):
    base = hx(p["color"])
    return shade(base, 0.88 if x % 2 == 0 else 1.0)


def pat_inner(face, x, y, w, h, p):
    """Pink inner ear on the front face."""
    if face == "front" and w >= 3 and 0 < x < w - 1:
        return hx(p.get("c2", "#f7a8c4"))
    return None


def pat_buckle(face, x, y, w, h, p):
    if face == "front" and w >= 3 and h >= 3 and 0 < x < w - 1 and 0 < y < h - 1:
        return (30, 20, 12)
    base = hx(p["color"])
    if x == 0 or y == 0:
        return shade(base, 1.2)
    return None


def pat_leaves(face, x, y, w, h, p):
    base = hx(p["color"])
    if (x * 3 + y * 5) % 7 < 2:
        return shade(base, 0.78)
    if (x * 5 + y * 3) % 9 == 0:
        return shade(base, 1.25)
    return None


def pat_dots(face, x, y, w, h, p):
    if x % 4 == 1 and y % 4 == 1:
        return (255, 255, 255)
    return None


def pat_confetti(face, x, y, w, h, p):
    palette = [hx("#ff3d8b"), hx("#ffd23a"), hx("#3db6ff"), hx("#6cff7a"), hx("#ffffff")]
    if (x * 5 + y * 11) % 3 == 0:
        return palette[(x * 3 + y) % len(palette)]
    return None


def pat_iron(face, x, y, w, h, p):
    base = hx(p["color"])
    if face in ("front", "back", "left", "right"):
        if y == 1 and x % 3 == 1:
            return shade(base, 1.35)
        if x % 4 == 0:
            return shade(base, 0.86)
    return None


def pat_sheen(face, x, y, w, h, p):
    base = hx(p["color"])
    if face in ("front", "back", "left", "right") and x == 1:
        return shade(base, 1.7)
    return None


def pat_bark(face, x, y, w, h, p):
    base = hx(p["color"])
    if (x + y * 2) % 3 == 0:
        return shade(base, 0.82)
    return None


def pat_halo(face, x, y, w, h, p):
    base = hx(p["color"])
    if face == "top":
        return shade(base, 1.0 + 0.0)
    return None


def pat_fluff(face, x, y, w, h, p):
    base = hx(p["color"])
    return shade(base, 0.9 + 0.12 * (((x * 5 + y * 7) % 4) / 3))


PATTERNS = {
    "cardboard": pat_cardboard, "pumpkin": pat_pumpkin, "gem": pat_gem, "gold": pat_gold,
    "ember": pat_ember, "ice": pat_ice, "wool": pat_wool, "knit": pat_knit, "ribs": pat_ribs,
    "inner": pat_inner, "buckle": pat_buckle, "leaves": pat_leaves, "dots": pat_dots,
    "confetti": pat_confetti, "iron": pat_iron, "sheen": pat_sheen, "bark": pat_bark,
    "halo": pat_halo, "fluff": pat_fluff,
}

FACE_LIGHT = {"top": 1.12, "front": 1.0, "left": 0.92, "right": 0.84, "back": 0.88, "bottom": 0.68}


# ----------------------------------------------------------------------------- the cosmetics
T = -8.5  # top of the head's hat layer

# 1. Santa Hat
cos("santa_hat", "Santa Hat", "seasonal", 1, [
    P("fur", (-4.5, -10.5, -4.5), (9, 2, 9), "#f4f6fa", inflate=0.25, pattern="fluff", noise=0.05),
    P("red1", (-4, -12.75, -4), (8, 2, 8), "#c8202a", pattern="wool"),
    P("red2", (-3, -14.75, -3), (6, 2, 6), "#c8202a", pattern="wool"),
    P("red3", (-1, -16.75, -2), (4, 2, 4), "#d02830", pattern="wool"),
    P("tip", (2.5, -16.5, -1), (2, 3, 2), "#d02830", pattern="wool"),
    P("pom", (3, -14, -1.5), (3, 3, 3), "#ffffff", pattern="fluff", noise=0.05),
], og=True, tags=["christmas", "winter", "hat", "holiday"])

# 2. Royal Crown
cos("royal_crown", "Royal Crown", "crowns", 2, [
    P("band", (-4.5, -10.5, -4.5), (9, 2, 9), "#d9a521", inflate=0.25, pattern="gold"),
    P("velvet", (-4, -11, -4), (8, 2, 8), "#8c1230", pattern="wool"),
    P("dome", (-3, -12, -3), (6, 1, 6), "#a3173a", pattern="wool"),
    *spikes("sp", "#e0b02a", -10.75, 3, 2, pearl="#fff4e0", pattern="gold"),
    P("gem_f", (-1, -10.5, -5), (2, 2, 1), "#2b5fe0", pattern="gem"),
    P("gem_b", (-1, -10.5, 4), (2, 2, 1), "#2b5fe0", pattern="gem"),
], og=True, tags=["king", "queen", "royal", "gold"])

# 3. Golden Crown
cos("golden_crown", "Golden Crown", "crowns", 3, [
    P("band", (-4.5, -11.5, -4.5), (9, 3, 9), "#ffd23a", inflate=0.25, pattern="gold"),
    *spikes("sp", "#ffdc50", -11.75, 4, 3, pearl="#bff6ff", pattern="gold"),
    P("gem_f", (-1, -10.5, -5), (2, 2, 1), "#25c46a", pattern="gem"),
    P("gem_b", (-1, -10.5, 4), (2, 2, 1), "#25c46a", pattern="gem"),
], og=True, tags=["gold", "shiny", "king"])

# 4. Fire Crown
def flame(prefix, cx, cz, tall):
    base = [
        P(f"{prefix}_a", (cx - 1, -12.75, cz - 1), (2, 2, 2), "#e0261a"),
        P(f"{prefix}_b", (cx - 1, -14.75, cz - 1), (2, 2, 2), "#ff7a1a"),
        P(f"{prefix}_c", (cx - 0.5, -16.5, cz - 0.5), (1, 2, 1), "#ffd23a"),
    ]
    if tall:
        base.append(P(f"{prefix}_d", (cx - 0.5, -17.5, cz - 0.5), (1, 1, 1), "#fff4b0"))
    return base


fire_parts = [
    P("band", (-4.5, -10.5, -4.5), (9, 2, 9), "#7a1a05", inflate=0.25, pattern="ember"),
    P("ember_cap", (-4, -11, -4), (8, 2, 8), "#3a0d05", pattern="ember"),
    P("core_a", (-2, -13, -2), (4, 2, 4), "#e0261a"),
    P("core_b", (-1.5, -15, -1.5), (3, 2, 3), "#ff7a1a"),
    P("core_c", (-1, -17, -1), (2, 2, 2), "#ffd23a"),
    P("core_d", (-0.5, -18, -0.5), (1, 1, 1), "#fff4b0"),
]
for sx in (-1, 1):
    for sz in (-1, 1):
        fire_parts += flame(f"fc{sx}{sz}", 3.75 * sx, 3.75 * sz, True)
for name, (cx, cz) in (("f", (0, -3.75)), ("b", (0, 3.75)), ("l", (-3.75, 0)), ("r", (3.75, 0))):
    fire_parts += flame(f"fm{name}", cx, cz, False)
cos("fire_crown", "Fire Crown", "crowns", 4, fire_parts, og=True,
    tags=["flame", "burning", "hot", "glow"], fullbright=True)

# 5. Snowflake Crown
cos("snowflake_crown", "Snowflake Crown", "crowns", 5, [
    P("band", (-4.5, -10.5, -4.5), (9, 2, 9), "#a8d8ff", inflate=0.25, pattern="ice"),
    P("cap", (-4, -11, -4), (8, 2, 8), "#3b6fb6", pattern="ice"),
    *spikes("sp", "#cfeeff", -10.75, 4, 2, pattern="ice"),
    # standing snowflake emblem
    P("fl_c", (-1, -14, -0.5), (2, 2, 1), "#ffffff", pattern="ice"),
    P("fl_u", (-0.5, -16, -0.5), (1, 2, 1), "#e4f6ff"),
    P("fl_d", (-0.5, -12, -0.5), (1, 2, 1), "#e4f6ff"),
    P("fl_l", (-3, -13.5, -0.5), (2, 1, 1), "#e4f6ff"),
    P("fl_r", (1, -13.5, -0.5), (2, 1, 1), "#e4f6ff"),
    P("fl_ul", (-2.5, -15.5, -0.5), (1, 1, 1), "#bfe6ff"),
    P("fl_ur", (1.5, -15.5, -0.5), (1, 1, 1), "#bfe6ff"),
], og=True, tags=["ice", "frost", "winter", "snow", "frozen"])

# 6. Reindeer Antlers
_antler = [
    P("a_base", (2, -10, -1), (2, 2, 2), "#5a3820", pattern="bark", noise=0.1),
    P("a_stem", (2.5, -15, -0.5), (1, 7, 1), "#7a5230", pattern="bark", noise=0.1),
    P("a_top", (2.5, -16.5, -0.5), (1, 2, 1), "#c9a67a"),
    P("a_b1", (3.5, -12.5, -0.5), (2, 1, 1), "#7a5230", pattern="bark"),
    P("a_b1t", (5, -14.5, -0.5), (1, 2, 1), "#c9a67a"),
    P("a_b2", (3.5, -14.5, -0.5), (2, 1, 1), "#7a5230", pattern="bark"),
    P("a_b2t", (5, -16.5, -0.5), (1, 2, 1), "#c9a67a"),
    P("a_brow", (2.5, -11.5, -2.5), (1, 1, 2), "#7a5230", pattern="bark"),
]
for q in _antler:
    q["pivot"] = (3, T, 0)
    q["rot"] = (0, 0, 12)
cos("reindeer_antlers", "Reindeer Antlers", "seasonal", 6, _antler + mirror(_antler), og=True,
    tags=["christmas", "deer", "rudolph", "animal", "winter"])

# 7. Pumpkin Head
cos("pumpkin_head", "Pumpkin Head", "seasonal", 7, [
    P("body", (-5, -9.5, -5), (10, 10, 10), "#e8781a", pattern="pumpkin", noise=0.06),
    P("stem", (-1, -12.5, -1), (2, 3, 2), "#58702a", pattern="bark"),
    P("leaf", (1, -11.5, -1), (2, 1, 1), "#4f9a2a", pattern="leaves"),
], og=True, tags=["halloween", "jack-o-lantern", "spooky", "mask", "autumn"])

# 8. Witch Hat
cos("witch_hat", "Witch Hat", "seasonal", 8, [
    P("brim", (-7, -9.5, -7), (14, 1, 14), "#2b1b3d", noise=0.05),
    P("t1", (-4, -12.5, -4), (8, 3, 8), "#34224a"),
    P("band", (-4, -11.5, -4), (8, 1, 8), "#7a35b8", inflate=0.25),
    P("buckle", (-1.5, -13, -4.75), (3, 3, 1), "#e8b422", pattern="buckle"),
    P("t2", (-3, -15.5, -2.5), (6, 3, 6), "#34224a"),
    P("t3", (-2, -18.5, -1.5), (4, 3, 4), "#3b2755"),
    P("t4", (-1, -21.5, -0.5), (2, 3, 2), "#3b2755"),
    P("tip", (-0.5, -23, 1), (1, 2, 1), "#44305f"),
], og=True, tags=["halloween", "magic", "spooky", "wizard", "hat"])

# 9. Devil Horns
_horn = [
    P("h1", (1.5, -10.5, -1), (2, 2, 2), "#7a0a0a"),
    P("h2", (2, -12.5, -1), (2, 2, 2), "#b01218"),
    P("h3", (2.5, -14.5, -0.5), (2, 2, 1), "#d81c24"),
    P("h4", (3.5, -16, -0.5), (1, 2, 1), "#ff3b2f"),
]
cos("devil_horns", "Devil Horns", "fantasy", 9, _horn + mirror(_horn), og=True,
    tags=["demon", "red", "evil", "spooky"])

# 10. Bunny Ears
_ear = [
    P("ear", (0.5, -18.5, -0.5), (3, 10, 1), "#ffffff", pattern="inner", c2="#f7a8c4", noise=0.04),
    P("fluff", (0, -10, -1), (4, 2, 2), "#ffffff", pattern="fluff", noise=0.04),
]
_ear[0]["pivot"] = (2, T, 0)
_ear[0]["rot"] = (-6, 0, 8)
cos("bunny_ears", "Bunny Ears", "animal", 10, _ear + mirror(_ear), og=True,
    tags=["rabbit", "easter", "cute", "animal"])

# 11. Flower Crown
cos("flower_crown", "Flower Crown", "crowns", 11, [
    P("vines", (-4.5, -9.5, -4.5), (9, 2, 9), "#3f8a2a", inflate=0.25, pattern="leaves"),
    P("f_front", (-1.5, -10, -5.5), (3, 3, 1), "#ff7aa8"),
    P("f_front_c", (-0.5, -9, -6), (1, 1, 1), "#ffd93a"),
    P("f_right", (4.5, -10, -1.5), (1, 3, 3), "#fff6f0"),
    P("f_right_c", (5, -9, -0.5), (1, 1, 1), "#ffd93a"),
    P("f_left", (-5.5, -10, -1.5), (1, 3, 3), "#ffd93a"),
    P("f_left_c", (-6, -9, -0.5), (1, 1, 1), "#ff8a2a"),
    P("f_back", (-1.5, -10, 4.5), (3, 3, 1), "#b06cff"),
    P("f_back_c", (-0.5, -9, 5), (1, 1, 1), "#ffd93a"),
    P("d_fl", (-5.5, -9.5, -5.5), (2, 2, 2), "#ff4a5a", pivot=(-4.5, T, -4.5), rot=(0, 45, 0)),
    P("d_fr", (3.5, -9.5, -5.5), (2, 2, 2), "#5aa8ff", pivot=(4.5, T, -4.5), rot=(0, 45, 0)),
    P("d_bl", (-5.5, -9.5, 3.5), (2, 2, 2), "#5aa8ff", pivot=(-4.5, T, 4.5), rot=(0, 45, 0)),
    P("d_br", (3.5, -9.5, 3.5), (2, 2, 2), "#ff4a5a", pivot=(4.5, T, 4.5), rot=(0, 45, 0)),
], og=True, tags=["spring", "nature", "floral", "garden", "cute"])

# 12. Halo
_halo = [
    P("h_f", (-4, -12.5, -4), (8, 1, 2), "#ffe27a", pattern="halo"),
    P("h_b", (-4, -12.5, 2), (8, 1, 2), "#ffe27a", pattern="halo"),
    P("h_l", (-4, -12.5, -2), (2, 1, 4), "#ffe27a", pattern="halo"),
    P("h_r", (2, -12.5, -2), (2, 1, 4), "#ffe27a", pattern="halo"),
]
for q in _halo:
    q["pivot"] = (0, -12, 0)
    q["rot"] = (5, 0, 0)
cos("halo", "Halo", "fantasy", 12, _halo, og=True, tags=["angel", "holy", "glow", "heaven"],
    fullbright=True)

# 13. Viking Helmet
_vhorn = [
    P("v1", (4.5, -11, -1.5), (2, 3, 3), "#e8dcc0"),
    P("v2", (5.5, -13, -1), (2, 3, 2), "#e8dcc0"),
    P("v3", (6.5, -15.5, -0.5), (2, 3, 1), "#f2e8cc"),
    P("v4", (7.5, -17, -0.5), (1, 2, 1), "#fff6e0"),
]
cos("viking_helmet", "Viking Helmet", "hats", 13, [
    P("rim", (-4.5, -8.5, -4.5), (9, 1, 9), "#5a3a22", inflate=0.35, pattern="bark"),
    P("base", (-4.5, -11.5, -4.5), (9, 3, 9), "#8f98a3", inflate=0.25, pattern="iron"),
    P("dome", (-4, -13, -4), (8, 2, 8), "#9aa3ae", pattern="iron"),
    P("dome_top", (-2, -14, -2), (4, 1, 4), "#a5aeb9"),
    P("spike", (-0.5, -15.5, -0.5), (1, 2, 1), "#c4ccd6"),
    P("nose", (-0.5, -8.5, -5), (1, 3, 1), "#8f98a3"),
    *_vhorn, *mirror(_vhorn),
], og=True, tags=["warrior", "norse", "iron", "horns", "hat"])

# 14. Top Hat
cos("top_hat", "Top Hat", "hats", 14, [
    P("brim", (-5.5, -9.5, -5.5), (11, 1, 11), "#14141a", noise=0.04),
    P("body", (-4, -16.5, -4), (8, 7, 8), "#1b1b22", pattern="sheen", noise=0.03),
    P("top", (-4, -17.5, -4), (8, 1, 8), "#25252d", inflate=0.25),
    P("ribbon", (-4, -11.5, -4), (8, 2, 8), "#a31224", inflate=0.25),
    P("buckle", (-1.5, -12, -4.75), (3, 3, 1), "#e8b422", pattern="buckle"),
], og=True, tags=["formal", "fancy", "gentleman", "magic", "hat"])

# 15. Winter Beanie
cos("winter_beanie", "Winter Beanie", "hats", 15, [
    P("cuff", (-4.5, -9, -4.5), (9, 2, 9), "#e8eef5", inflate=0.3, pattern="ribs"),
    P("b1", (-4.5, -11, -4.5), (9, 2, 9), "#2a4a8a", inflate=0.15, pattern="knit", c2="#ffffff"),
    P("b2", (-4, -12.5, -4), (8, 2, 8), "#2a4a8a", pattern="knit", c2="#ffffff"),
    P("b3", (-3, -13.5, -3), (6, 1, 6), "#2f5299", pattern="wool"),
    P("pom", (-2, -16.5, -2), (4, 3, 4), "#ffffff", pattern="fluff", noise=0.05),
], og=True, tags=["winter", "cold", "knit", "snow", "hat", "cozy"])

# 16. Party Hat
cos("party_hat", "Party Hat", "hats", 16, [
    P("t1", (-4, -10.5, -4), (8, 2, 8), "#ff3d8b", pattern="dots"),
    P("t2", (-3, -12.5, -3), (6, 2, 6), "#ffd23a", pattern="dots"),
    P("t3", (-2, -14.5, -2), (4, 2, 4), "#3db6ff", pattern="dots"),
    P("t4", (-1, -16.5, -1), (2, 2, 2), "#6cff7a"),
    P("pom", (-1.5, -19.5, -1.5), (3, 3, 3), "#ffb0d8", pattern="confetti", noise=0.04),
], og=True, tags=["birthday", "celebration", "fun", "confetti", "hat"])

# 17. Cat Ears
_cat = [
    P("c1", (0.5, -10.5, -1), (4, 2, 2), "#1e1e24", pattern="inner", c2="#f08ab0"),
    P("c2", (1, -12.5, -1), (3, 2, 2), "#1e1e24", pattern="inner", c2="#f08ab0"),
    P("c3", (1.5, -14.5, -1), (2, 2, 2), "#1e1e24"),
    P("c4", (2, -15.5, -1), (1, 1, 2), "#2a2a32"),
]
for q in _cat:
    q["pivot"] = (2.5, T, 0)
    q["rot"] = (0, 0, 10)
cos("cat_ears", "Cat Ears", "animal", 17, [
    P("headband", (-4, -9.5, -0.5), (8, 1, 1), "#2a2a30"),
    *_cat, *mirror(_cat),
], tags=["cat", "kitty", "neko", "cute", "animal"])

# 18. Cardboard Bag Mask (GTA-style crumpled paper bag)
cos("cardboard_bag_mask", "Cardboard Bag Mask", "masks", 18, [
    P("bag", (-5, -11.5, -5), (10, 12, 10), "#b8864e", pattern="cardboard", noise=0.06),
    P("lip", (-5, -12.5, -5), (10, 1, 10), "#a37540", noise=0.08),
    P("neck", (-4, -13.5, -4), (8, 2, 8), "#a97a44", noise=0.08),
    P("c1", (-3, -15.5, -3), (6, 2, 6), "#a37540", noise=0.08, pivot=(0, -13.5, 0), rot=(0, 0, 8)),
    P("c2", (-2, -17, -2), (4, 2, 4), "#9c6e3b", noise=0.08, pivot=(0, -15.5, 0), rot=(0, 0, -12)),
    P("c3", (-1, -18.5, -1), (2, 2, 2), "#946737", noise=0.08, pivot=(0, -17, 0), rot=(0, 0, 25)),
    P("flapA", (2, -16, -1), (3, 1, 2), "#b8864e", noise=0.08, pivot=(2, -15.5, 0), rot=(0, 0, -25)),
    P("flapB", (-5, -15.5, -1), (3, 1, 2), "#b8864e", noise=0.08, pivot=(-2, -15, 0), rot=(0, 0, 25)),
], tags=["bag", "paper", "box", "mask", "anonymous", "cardboard", "gta", "heist"])


# ----------------------------------------------------------------------------- expansion pack
import sys
sys.path.insert(0, HERE)
import cosmetics_v2  # noqa: E402

cosmetics_v2.register(globals())


# ----------------------------------------------------------------------------- packing
def is_empty(p):
    return p.get("empty", False)


def footprint(p):
    w, h, d = p["s"]
    return 2 * d + 2 * w, d + h


def pack(parts):
    solid = [i for i, p in enumerate(parts) if not is_empty(p)]
    for size in (64, 128, 256):
        order = sorted(solid, key=lambda i: -footprint(parts[i])[1])
        x = y = row_h = 0
        placed = {}
        ok = True
        for i in order:
            fw, fh = footprint(parts[i])
            if x + fw > size:
                x, y, row_h = 0, y + row_h, 0
            if y + fh > size or fw > size:
                ok = False
                break
            placed[i] = (x, y)
            x += fw
            row_h = max(row_h, fh)
        if ok:
            for i, uv in placed.items():
                parts[i]["uv"] = uv
            return size
    raise RuntimeError("cosmetic does not fit in 256x256")


def face_rects(u, v, w, h, d):
    return {
        "top": (u + d, v, w, d), "bottom": (u + d + w, v, w, d),
        "left": (u, v + d, d, h), "front": (u + d, v + d, w, h),
        "right": (u + d + w, v + d, d, h), "back": (u + 2 * d + w, v + d, w, h),
    }


def paint(cosmetic, size):
    img = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    for idx, p in enumerate(cosmetic["parts"]):
        if is_empty(p):
            continue
        base = hx(p["color"])
        rng = random.Random(f'{cosmetic["id"]}:{idx}')
        noise = p.get("noise", 0.07)
        pat = p.get("pattern")
        if isinstance(pat, str):
            pat = PATTERNS.get(pat)
        flat = p.get("flat", False)
        w, h, d = p["s"]
        u, v = p["uv"]
        for face, (fx, fy, fw, fh) in face_rects(u, v, w, h, d).items():
            for y in range(fh):
                for x in range(fw):
                    col = base
                    if pat:
                        r = pat(face, x, y, fw, fh, p)
                        if r == "hole":
                            img.putpixel((fx + x, fy + y), (0, 0, 0, 0))
                            continue
                        if isinstance(r, tuple) and len(r) == 4:      # exact RGBA
                            img.putpixel((fx + x, fy + y), r)
                            continue
                        if r is not None:
                            if flat:
                                img.putpixel((fx + x, fy + y), tuple(r) + (255,))
                                continue
                            col = r
                    f = FACE_LIGHT[face]
                    if fw >= 3 and fh >= 3:
                        if x == 0 or y == 0:
                            f *= 1.05
                        elif x == fw - 1 or y == fh - 1:
                            f *= 0.92
                    f *= 1 + rng.uniform(-noise, noise)
                    img.putpixel((fx + x, fy + y), shade(col, f) + (255,))
    return img


# ----------------------------------------------------------------------------- icons
def icon_frames(parts):
    """2D (x, y, accumulated z-rotation, z) frame for every part, ignoring animation except orbit start."""
    byname = {p["name"]: p for p in parts}
    cache = {}

    def frame(p):
        n = p["name"]
        if n in cache:
            return cache[n]
        rz = p.get("rot", (0, 0, 0))[2]
        pv = p.get("pivot", (0, 0, 0))
        if p.get("parent"):
            px_, py_, prz, pz_ = frame(byname[p["parent"]])
            a = math.radians(prz)
            f = [px_ + pv[0] * math.cos(a) - pv[1] * math.sin(a),
                 py_ + pv[0] * math.sin(a) + pv[1] * math.cos(a), prz + rz, pz_ + pv[2]]
        else:
            f = [pv[0], pv[1], rz, pv[2]]
        an = p.get("anim")
        if an and an.get("type") == "orbit":
            f[0] += an["radius"] * math.cos(an["phase"])
            f[3] += an["radius"] * math.sin(an["phase"])
        cache[n] = tuple(f)
        return cache[n]

    return frame


def render_icon(cosmetic, tex):
    S = 4
    parts = cosmetic["parts"]
    slot = cosmetic["slot"]
    view_back = slot in ("back", "cape")
    frame = icon_frames(parts)
    ops = []
    for p in parts:
        if is_empty(p):
            continue
        fx, fy, frz, fz = frame(p)
        w, h, d = p["s"]
        ox, oy, oz = p["o"]
        if not p.get("parent"):
            pv = p.get("pivot", (0, 0, 0))
            ox, oy, oz = ox - pv[0], oy - pv[1], oz - pv[2]
        infl = p.get("inflate", 0)
        a = math.radians(frz)
        corners = []
        for (cx, cy) in ((ox - infl, oy - infl), (ox + w + infl, oy - infl),
                         (ox + w + infl, oy + h + infl), (ox - infl, oy + h + infl)):
            corners.append((fx + cx * math.cos(a) - cy * math.sin(a), fy + cx * math.sin(a) + cy * math.cos(a)))
        ops.append(dict(p=p, corners=corners, z=fz + oz + d / 2, rot=abs(frz) > 0.01,
                        local=(ox, oy, w, h, infl, fx, fy)))

    # silhouette so the item reads as "worn"
    if slot == "head":
        sil = [(-4, -8, 4, 0)]
    else:
        sil = [(-4, -8, 4, 0), (-4, 0, 4, 12), (-8, 0, -4, 12), (4, 0, 8, 12), (-4, 12, 0, 24), (0, 12, 4, 24)]
    xs = [c[0] for o in ops for c in o["corners"]]
    ys = [c[1] for o in ops for c in o["corners"]]
    if slot == "head":
        xs += [-4, 4]
        ys += [-8, 0]
    minx, maxx, miny, maxy = min(xs) - 2, max(xs) + 2, min(ys) - 2, max(ys) + 2
    if maxx - minx < 14:      # keep tiny items from being blown up out of context
        mid = (minx + maxx) / 2
        minx, maxx = mid - 7, mid + 7
    if maxy - miny < 14:
        mid = (miny + maxy) / 2
        miny, maxy = mid - 7, mid + 7
    canvas = Image.new("RGBA", (max(1, int((maxx - minx) * S)), max(1, int((maxy - miny) * S))), (0, 0, 0, 0))
    dr = ImageDraw.Draw(canvas)

    def px(x, y):
        return ((x - minx) * S, (y - miny) * S)

    for k, (a, b, c, d_) in enumerate(sil):
        x0, y0 = px(a, b)
        x1, y1 = px(c, d_)
        dr.rectangle([x0, y0, x1 - 1, y1 - 1], fill=(72, 78, 102, 255) if k == 0 or True else None)
    if not view_back:
        for ex in (-3, 1):
            a, b = px(ex, -4)
            c, d_ = px(ex + 2, -2)
            dr.rectangle([a, b, c - 1, d_ - 1], fill=(40, 44, 62, 255))

    face = "back" if view_back else "front"
    ops.sort(key=lambda o: o["z"], reverse=not view_back)
    for o in ops:
        p = o["p"]
        w, h, d = p["s"]
        fxr, fyr, fw, fh = face_rects(p["uv"][0], p["uv"][1], w, h, d)[face]
        ox, oy, lw, lh, infl, fx, fy = o["local"]
        if not o["rot"]:
            for yy in range(fh):
                for xx in range(fw):
                    c = tex.getpixel((fxr + xx, fyr + yy))
                    if c[3] == 0:
                        continue
                    ax, ay = px(fx + ox - infl + xx * (lw + 2 * infl) / fw, fy + oy - infl + yy * (lh + 2 * infl) / fh)
                    dr.rectangle([ax, ay, ax + (lw + 2 * infl) / fw * S - 1, ay + (lh + 2 * infl) / fh * S - 1], fill=c)
        else:
            cols = [tex.getpixel((fxr + i, fyr + j)) for i in range(fw) for j in range(fh)]
            cols = [c for c in cols if c[3]]
            if not cols:
                continue
            avg = tuple(sum(c[k] for c in cols) // len(cols) for k in range(3)) + (255,)
            dr.polygon([px(*c) for c in o["corners"]], fill=avg)

    scale = min(30 / canvas.width, 30 / canvas.height)
    canvas = canvas.resize((max(1, round(canvas.width * scale)), max(1, round(canvas.height * scale))), Image.NEAREST)
    icon = Image.new("RGBA", (32, 32), (0, 0, 0, 0))
    icon.paste(canvas, ((32 - canvas.width) // 2, (32 - canvas.height) // 2), canvas)
    return icon


def make_mod_icon(icons):
    size = 128
    img = Image.new("RGBA", (size, size))
    px_ = img.load()
    c1, c2 = hx("#0e0f1a"), hx("#3a1f6e")
    for y in range(size):
        for x in range(size):
            t = (x + y) / (2 * size)
            px_[x, y] = tuple(int(c1[i] + (c2[i] - c1[i]) * t) for i in range(3)) + (255,)
    crown = icons["golden_crown"].resize((96, 96), Image.NEAREST)
    img.paste(crown, (16, 6), crown)
    d = ImageDraw.Draw(img)
    font = None
    for path in ("/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf",):
        if os.path.exists(path):
            font = ImageFont.truetype(path, 17)
    text = "eqsual"
    tw = d.textlength(text, font=font) if font else 40
    d.text(((size - tw) / 2, 100), text, fill=(120, 235, 255), font=font)
    d.rectangle([0, 0, size - 1, size - 1], outline=(124, 92, 255, 255))
    return img


# ----------------------------------------------------------------------------- main
def main():
    for sub in ("cosmetics", "textures/cosmetic", "textures/icon"):
        os.makedirs(os.path.join(RES, sub), exist_ok=True)
    icons = {}
    ordered = sorted(COSMETICS, key=lambda c: c["order"])
    for c in ordered:
        size = pack(c["parts"])
        tex = paint(c, size)
        tex.save(os.path.join(RES, "textures", "cosmetic", c["id"] + ".png"))
        icon = render_icon(c, tex)
        icon.save(os.path.join(RES, "textures", "icon", c["id"] + ".png"))
        icons[c["id"]] = icon

        parts_json = []
        for p in c["parts"]:
            e = {"name": p["name"]}
            if p.get("parent"):
                e["parent"] = p["parent"]
            if is_empty(p):
                e["empty"] = True
            else:
                e.update({"origin": list(p["o"]), "size": list(p["s"]), "uv": list(p["uv"])})
            if p.get("inflate"):
                e["inflate"] = p["inflate"]
            if "pivot" in p:
                e["pivot"] = list(p["pivot"])
            if "rot" in p:
                e["rotation"] = list(p["rot"])
            if p.get("anim"):
                e["anim"] = p["anim"]
            parts_json.append(e)
        doc = {
            "name": c["name"], "slot": c["slot"], "category": c["category"], "order": c["order"], "og": c["og"],
            "tags": c["tags"], "fullbright": c["fullbright"], "motion": c["motion"],
            "texture_size": [size, size], "parts": parts_json,
        }
        with open(os.path.join(RES, "cosmetics", c["id"] + ".json"), "w") as f:
            json.dump(doc, f, indent=1)
        print(f'{c["order"]:>2} {c["id"]:<24} {c["slot"]:<9} {len([q for q in c["parts"] if not is_empty(q)]):>3} boxes  tex {size}')

    make_mod_icon(icons).save(os.path.join(RES, "icon.png"))

    docs = os.path.normpath(os.path.join(HERE, "..", "docs"))
    os.makedirs(docs, exist_ok=True)
    cols = 10
    rows = (len(ordered) + cols - 1) // cols
    sheet = Image.new("RGBA", (cols * 80, rows * 80), (16, 16, 26, 255))
    for i, c in enumerate(ordered):
        ic = icons[c["id"]].resize((76, 76), Image.NEAREST)
        sheet.paste(ic, ((i % cols) * 80 + 2, (i // cols) * 80 + 2), ic)
    sheet.save(os.path.join(docs, "cosmetics_overview.png"))


if __name__ == "__main__":
    main()
