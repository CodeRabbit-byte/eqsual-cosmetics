"""
eqsual Cosmetics - expansion pack (2.0): head, back, floating, shoulder and cape cosmetics.

Called from generate_assets.py via register(globals()). Coordinate rules:

* Root parts: `o` (origin) and `pivot` are absolute, in the attach-space of the slot.
    head / floating : head-model space (origin = neck, Y down, head top = -8, hat layer = -8.5)
    back / shoulder / cape : body space (origin = top-centre of the torso, torso spans y 0..12, z -2..2,
                             back of the player is +Z)
* Child parts (`parent=`): `pivot` is relative to the parent's pivot, `o` is relative to the part's own pivot.
* anim: see A(). Children inherit their parent's motion, so a wing is one animated root plus static feathers.
"""


def register(g):
    cos, P, mirror, hx, shade = g["cos"], g["P"], g["mirror"], g["hx"], g["shade"]
    T = -8.5

    # ------------------------------------------------------------------ helpers
    def A(type, axis="y", amp=0.0, speed=0.1, phase=0.0, offset=0.0, walk=0.0, radius=0.0,
          bob=0.0, bob_speed=0.09, face=False):
        return dict(type=type, axis=axis, amp=amp, speed=speed, phase=phase, offset=offset, walk=walk,
                    radius=radius, bob=bob, bob_speed=bob_speed, face=face)

    def root(name, pivot, anim=None, parent=None, rot=None):
        kw = dict(empty=True, pivot=pivot)
        if anim:
            kw["anim"] = anim
        if parent:
            kw["parent"] = parent
        if rot:
            kw["rot"] = rot
        return P(name, (0, 0, 0), (0, 0, 0), "#ffffff", **kw)

    def sprite(prefix, rows, pal, parent, depth=1, ox=0.0, oy=0.0, oz=None, xdir=1, noise=0.04):
        """Pixel-art sprite built from boxes (horizontal runs merged), parented to an empty part."""
        w = max(len(r) for r in rows)
        out = []
        z = -depth / 2 if oz is None else oz
        for r, row in enumerate(rows):
            assert len(row) == w, (prefix, r, len(row), w)
            x = 0
            while x < w:
                ch = row[x]
                if ch == ".":
                    x += 1
                    continue
                x0 = x
                while x < w and row[x] == ch:
                    x += 1
                ln = x - x0
                bx = ox + (x0 if xdir > 0 else -(x0 + ln))
                out.append(P(f"{prefix}{r}_{x0}", (bx, oy + r, z), (ln, 1, depth), pal[ch],
                             parent=parent, noise=noise))
        return out

    def front(fn):
        return lambda face, x, y, w, h, p: fn(x, y, w, h, p) if face == "front" else None

    def backface(fn):
        return lambda face, x, y, w, h, p: fn(x, y, w, h, p) if face == "back" else None

    def around(cells, x, y):
        return any(((x + dx, y + dy) in cells) for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)))

    # ------------------------------------------------------------------ shared patterns
    def spots(face, x, y, w, h, p):
        if face != "bottom" and (x * 5 + y * 3) % 7 == 0:
            return hx("#3f8f2a")

    frog_eye = front(lambda x, y, w, h, p: (12, 12, 12) if (x, y) == (1, 1) else (255, 255, 255))

    def shark_pat(face, x, y, w, h, p):
        base = hx(p["color"])
        if face in ("front", "left", "right", "back"):
            if y == h - 1:
                return (232, 240, 246)
            if face in ("left", "right") and x % 3 == 0:
                return shade(base, 0.78)

    def loop_pat(face, x, y, w, h, p):
        base = hx(p["color"])
        if face in ("front", "back"):
            if x in (0, w - 1) or y in (0, h - 1):
                return shade(base, 1.12)
            if p.get("dots") and (x + y) % 3 == 0:
                return (255, 255, 255)
            return shade(base, 0.86)

    knot_cat = front(lambda x, y, w, h, p: (255, 214, 70) if y == 0 else (255, 150, 175))

    def cup_pat(face, x, y, w, h, p):
        if face in ("left", "right") and w >= 4 and h >= 4:
            if x in (0, w - 1) or y in (0, h - 1):
                return (255, 96, 168)
            return (28, 28, 34)

    MASK_HOLES = {(1, 3), (2, 3), (5, 3), (6, 3), (1, 4), (2, 4), (5, 4), (6, 4)}
    MASK_INK = {(1, 2), (2, 2), (5, 2), (6, 2), (3, 6), (4, 6), (0, 5), (7, 5)}

    def mask_pat(face, x, y, w, h, p):
        base = hx(p["color"])
        if face == "front":
            if (x, y) in MASK_HOLES:
                return "hole"
            if (x, y) in MASK_INK:
                return (35, 26, 20)
            if (x, y) in {(3, 5), (4, 5)}:
                return (240, 130, 160)
            if (x, y) in {(0, 4), (7, 4)}:
                return (240, 150, 160)
            if around(MASK_HOLES, x, y):
                return shade(base, 0.55)
        if y % 3 == 0:
            return shade(base, 0.94)
        if (x * 7 + y * 3) % 11 == 0:
            return shade(base, 1.08)

    def stripes_h(face, x, y, w, h, p):
        if face in ("front", "back", "left", "right") and (y % 4) < 2:
            return hx(p["c2"])

    def feather(face, x, y, w, h, p):
        base = hx(p["color"])
        return shade(base, 1.0 if x % 2 == 0 else 0.95)

    # ================================================================== HEAD (12)
    cos("frog_hat", "Frog Hat", "animal", 19, [
        P("dome", (-4.5, -11, -4.5), (9, 3, 9), "#5fbf3c", inflate=0.25, pattern=spots),
        P("crown", (-3.5, -12, -3.5), (7, 1, 7), "#74d24a"),
        P("eye_l", (0.5, -14.5, -3), (3, 3, 3), "#ffffff", pattern=frog_eye),
        P("eye_r", (-3.5, -14.5, -3), (3, 3, 3), "#ffffff", pattern=frog_eye),
        P("lid_l", (0.5, -15.5, -3), (3, 1, 3), "#4aa832"),
        P("lid_r", (-3.5, -15.5, -3), (3, 1, 3), "#4aa832"),
        P("cheek_l", (2, -9.5, -5), (2, 1, 1), "#ff8fb0"),
        P("cheek_r", (-4, -9.5, -5), (2, 1, 1), "#ff8fb0"),
        P("mouth", (-3, -9, -4.9), (6, 1, 1), "#2d6a1c"),
    ], tags=["frog", "toad", "green", "cute", "animal", "hat"])

    cos("shark_hat", "Shark Hat", "animal", 20, [
        P("hood", (-4.5, -11, -4.5), (9, 3, 9), "#6f8fa8", inflate=0.25, pattern=shark_pat),
        P("top", (-3.5, -12, -3.5), (7, 1, 7), "#7d9db6"),
        P("fin1", (-0.5, -14, -1.5), (1, 3, 4), "#5f7f98"),
        P("fin2", (-0.5, -16, 0), (1, 2, 3), "#5f7f98"),
        P("fin3", (-0.5, -17, 1.5), (1, 1, 2), "#4f6f88"),
        P("tail", (-0.5, -12.5, 4.5), (1, 4, 2), "#5f7f98"),
        P("eye_l", (2, -10, -5), (1, 1, 1), "#101820"),
        P("eye_r", (-3, -10, -5), (1, 1, 1), "#101820"),
        *[P(f"tooth{i}", (x, -7.75, -4.9), (1, 2, 1), "#ffffff") for i, x in enumerate((-3.5, -2, -0.5, 1, 2.5))],
    ], tags=["shark", "ocean", "sea", "hood", "animal", "hat", "teeth"])

    _bear = [
        P("outer", (1.5, -11.5, -1), (3, 3, 2), "#8a5a34", noise=0.1),
        P("round", (2, -12.5, -0.5), (2, 1, 1), "#8a5a34", noise=0.1),
        P("inner", (2, -11, -1.5), (2, 2, 1), "#d9a878"),
    ]
    cos("bear_ears", "Bear Ears", "animal", 21, _bear + mirror(_bear),
        tags=["bear", "teddy", "brown", "cute", "animal", "ears"])

    cos("cat_hair_bow", "Cat Hair Bow", "accessories", 22, [
        P("loop_l", (-4, -11.5, -2.5), (3, 3, 1), "#b79cf2", pattern=loop_pat, dots=True),
        P("loop_r", (1, -11.5, -2.5), (3, 3, 1), "#b79cf2", pattern=loop_pat, dots=True),
        P("knot", (-1, -11, -3), (2, 2, 2), "#1c1c22", pattern=knot_cat),
        P("ear_l", (-1, -12, -3), (1, 1, 1), "#1c1c22"),
        P("ear_r", (0, -12, -3), (1, 1, 1), "#1c1c22"),
        P("bell", (-0.5, -9, -3.5), (1, 1, 1), "#ffd23a", pattern="gem"),
    ], tags=["cat", "bow", "ribbon", "cute", "kitty", "hair"])

    _tail_bow = [
        P("loop", (-6.5, -14.5, 3.5), (5, 5, 2), "#ff7eb3", pattern=loop_pat,
          pivot=(-1.5, -10.5, 4.5), rot=(0, 0, -10)),
        P("tail", (-2.5, -9.5, 5.2), (2, 6, 1), "#ff5f9e", pivot=(-1.5, -9.5, 5.5), rot=(6, 0, 12)),
    ]
    cos("large_pink_bow", "Large Pink Bow", "accessories", 23, [
        P("knot", (-1.5, -12, 3), (3, 3, 3), "#e8508f"),
        *_tail_bow, *mirror(_tail_bow),
    ], tags=["bow", "pink", "ribbon", "big", "cute", "hair"])

    _phone = [
        P("post", (5, -9.5, -1), (1, 4, 2), "#1b1b1f"),
        P("cup", (4.75, -6, -2.5), (2, 5, 5), "#2a2a30"),
        P("disc", (6.75, -5.5, -2), (1, 4, 4), "#3a3a44", pattern=cup_pat),
    ]
    cos("headphones", "Headphones", "accessories", 24, [
        P("band", (-6, -9.5, -1), (12, 1, 2), "#1b1b1f"),
        *_phone, *mirror(_phone),
    ], tags=["music", "audio", "gaming", "headset", "ears"])

    cos("flower_hair_clips", "Flower Hair Clips", "accessories", 25, [
        # right: pink blossom clip
        P("r_bar", (4.5, -6.5, -3.5), (1, 1, 5), "#c0c0c8"),
        P("r_c", (4.75, -6.5, -1.5), (1, 1, 1), "#ffd23a"),
        P("r_u", (4.75, -7.5, -1.5), (1, 1, 1), "#ff8fb8"),
        P("r_d", (4.75, -5.5, -1.5), (1, 1, 1), "#ff8fb8"),
        P("r_f", (4.75, -6.5, -2.5), (1, 1, 1), "#ff8fb8"),
        P("r_b", (4.75, -6.5, -0.5), (1, 1, 1), "#ff8fb8"),
        P("r_uf", (4.75, -7.5, -2.5), (1, 1, 1), "#ffc1d8"),
        P("r_ub", (4.75, -7.5, -0.5), (1, 1, 1), "#ffc1d8"),
        P("r_df", (4.75, -5.5, -2.5), (1, 1, 1), "#ffc1d8"),
        P("r_db", (4.75, -5.5, -0.5), (1, 1, 1), "#ffc1d8"),
        # left: white daisy with a tiny blue bud
        P("l_c", (-5.75, -7.5, 0.5), (1, 2, 2), "#ffd23a"),
        P("l_u", (-5.75, -8.5, 0.5), (1, 1, 2), "#ffffff"),
        P("l_d", (-5.75, -5.5, 0.5), (1, 1, 2), "#ffffff"),
        P("l_f", (-5.75, -7.5, -0.5), (1, 2, 1), "#ffffff"),
        P("l_b", (-5.75, -7.5, 2.5), (1, 2, 1), "#ffffff"),
        P("l_bud", (-5.75, -3.5, 0.5), (1, 1, 1), "#6aa8ff"),
        P("l_bud2", (-5.75, -3.5, 1.5), (1, 1, 1), "#9ac4ff"),
    ], tags=["flower", "spring", "clip", "daisy", "sakura", "hair", "cute"])

    _devil_clip = [
        P("bar", (2, -9.5, -4), (2, 1, 2), "#18181c"),
        P("horn", (2.5, -11.5, -3.5), (1, 2, 1), "#e0182a"),
        P("tip", (2.5, -12.5, -3.5), (1, 1, 1), "#8a0f1c"),
        P("gem", (3, -9.5, -4.25), (1, 1, 1), "#ff2a4a", pattern="gem"),
        P("wing", (3.5, -11, -3.5), (2, 1, 1), "#5a0a16", pivot=(3.5, -10.5, -3), rot=(0, 0, -25)),
    ]
    cos("devil_hair_clips", "Devil Hair Clips", "fantasy", 26, _devil_clip + mirror(_devil_clip),
        tags=["devil", "demon", "clip", "bat", "heart", "hair", "red"])

    _halo_anim = lambda ph=0.0, amp=0.7, sp=0.12: A("bob", amp=amp, speed=sp, phase=ph)
    cos("angel_halo", "Angel Halo", "fantasy", 27, [
        P("r1f", (-3.5, -13.5, -3.5), (7, 1, 1), "#fff0a8", pattern="halo", anim=_halo_anim()),
        P("r1b", (-3.5, -13.5, 2.5), (7, 1, 1), "#fff0a8", pattern="halo", anim=_halo_anim()),
        P("r1l", (-3.5, -13.5, -2.5), (1, 1, 5), "#fff0a8", pattern="halo", anim=_halo_anim()),
        P("r1r", (2.5, -13.5, -2.5), (1, 1, 5), "#fff0a8", pattern="halo", anim=_halo_anim()),
        P("r2f", (-2.5, -14.5, -2.5), (5, 1, 1), "#ffffff", anim=_halo_anim()),
        P("r2b", (-2.5, -14.5, 1.5), (5, 1, 1), "#ffffff", anim=_halo_anim()),
        P("r2l", (-2.5, -14.5, -1.5), (1, 1, 3), "#ffffff", anim=_halo_anim()),
        P("r2r", (1.5, -14.5, -1.5), (1, 1, 3), "#ffffff", anim=_halo_anim()),
        P("wing_r1", (4, -14, -1), (3, 1, 2), "#ffffff", anim=_halo_anim()),
        P("wing_r2", (4, -13, -1), (2, 1, 2), "#dfe8ff", anim=_halo_anim()),
        P("wing_r3", (6, -15, -1), (1, 1, 2), "#ffffff", anim=_halo_anim()),
        P("wing_l1", (-7, -14, -1), (3, 1, 2), "#ffffff", anim=_halo_anim()),
        P("wing_l2", (-6, -13, -1), (2, 1, 2), "#dfe8ff", anim=_halo_anim()),
        P("wing_l3", (-7, -15, -1), (1, 1, 2), "#ffffff", anim=_halo_anim()),
        P("sp1", (4.5, -17, 0), (1, 1, 1), "#fffbd0", anim=A("bob", amp=1.4, speed=0.2, phase=0.0)),
        P("sp2", (-5, -16.5, -1), (1, 1, 1), "#fffbd0", anim=A("bob", amp=1.4, speed=0.2, phase=2.1)),
        P("sp3", (0, -18, -3), (1, 1, 1), "#ffffff", anim=A("bob", amp=1.4, speed=0.2, phase=4.2)),
    ], tags=["angel", "holy", "heaven", "glow", "wings", "sparkle"], fullbright=True)

    _crown = dict(pivot=(2, T, -1), rot=(0, 0, 12))
    mini = [
        P("band", (-0.5, -9.5, -3.5), (5, 1, 5), "#ffd23a", pattern="gold", **_crown),
        P("gem", (1.5, -9.75, -3.75), (1, 1, 1), "#ff5fa0", pattern="gem", **_crown),
    ]
    for i, (x, z) in enumerate(((-0.5, -3.5), (3.5, -3.5), (-0.5, 0.5), (3.5, 0.5))):
        mini.append(P(f"pt{i}", (x, -11.5, z), (1, 2, 1), "#ffd23a", pattern="gold", **_crown))
        mini.append(P(f"pearl{i}", (x, -12.5, z), (1, 1, 1), "#ffffff", pattern="gem", **_crown))
    for i, (x, z) in enumerate(((1.5, -3.5), (1.5, 0.5), (-0.5, -1.5), (3.5, -1.5))):
        mini.append(P(f"mid{i}", (x, -10.5, z), (1, 1, 1), "#ffc21a", **_crown))
    cos("mini_crown", "Mini Crown", "crowns", 28, mini,
        tags=["crown", "princess", "tiny", "gold", "pink", "royal"])

    _flap = lambda x: [
        P(f"flap{x}", (4.6 * x if x > 0 else -5.6, -8, -2.5), (1, 4, 5), "#d63a3a", pattern=stripes_h, c2="#f6efe0"),
    ]
    cos("earflap_beanie", "Earflap Beanie", "hats", 29, [
        P("cap", (-4.5, -12, -4.5), (9, 4, 9), "#d63a3a", inflate=0.25, pattern=stripes_h, c2="#f6efe0"),
        P("cuff", (-4.5, -9, -4.5), (9, 2, 9), "#f6efe0", inflate=0.35, pattern="ribs"),
        P("flap_r", (4.6, -8, -2.5), (1, 4, 5), "#d63a3a", pattern=stripes_h, c2="#f6efe0"),
        P("flap_l", (-5.6, -8, -2.5), (1, 4, 5), "#d63a3a", pattern=stripes_h, c2="#f6efe0"),
        P("braid_r", (4.7, -4, -0.5), (1, 3, 1), "#f6efe0", pattern="ribs"),
        P("braid_l", (-5.7, -4, -0.5), (1, 3, 1), "#f6efe0", pattern="ribs"),
        P("tassel_r", (4.7, -1, -1), (2, 2, 2), "#d63a3a", pattern="fluff"),
        P("tassel_l", (-6.7, -1, -1), (2, 2, 2), "#d63a3a", pattern="fluff"),
        P("pom", (-1.5, -15.5, -1.5), (3, 3, 3), "#f6efe0", pattern="fluff", noise=0.05),
    ], tags=["winter", "beanie", "knit", "cozy", "red", "stripes", "earflap"])

    cos("cardboard_face_mask", "Cardboard Face Mask", "masks", 30, [
        P("plate", (-4, -7, -5.5), (8, 7, 1), "#c19a62", pattern=mask_pat),
        P("strap", (-4.5, -6.5, -4.5), (9, 1, 9), "#2a2a2e", inflate=0.3, noise=0.03),
        P("ear_l", (2, -9, -5.5), (2, 2, 1), "#a8814c"),
        P("ear_r", (-4, -9, -5.5), (2, 2, 1), "#a8814c"),
    ], tags=["mask", "box", "paper", "kitty", "face", "cardboard", "diy"])

    # ================================================================== BACK (6)
    def tail_chain(prefix, base_pivot, base_o, cols, pitches, size=(2, 2, 3), amp=9, speed=0.13, step=0.6):
        out = []
        for i, (c, pitch) in enumerate(zip(cols, pitches)):
            an = A("rot", "y", amp=amp, speed=speed, phase=i * step, walk=0.5)
            if i == 0:
                out.append(P(f"{prefix}0", base_o, size, c, pivot=base_pivot, rot=(pitch, 0, 0), anim=an))
            else:
                s = size if i < len(cols) - 1 else (size[0], size[1], size[2] - 1)
                out.append(P(f"{prefix}{i}", (-size[0] / 2, -size[1] / 2, 0), s, c, parent=f"{prefix}{i - 1}",
                             pivot=(0, 0, size[2]), rot=(pitch, 0, 0), anim=an))
        return out

    cos("cat_tail", "Cat Tail", "animal", 31, tail_chain(
        "t", (0, 10.5, 2.5), (-1, 9.5, 2.5),
        ["#17171c", "#22222a", "#17171c", "#22222a", "#17171c", "#ffffff"], [18, 22, 22, 22, 22, 15]),
        slot="back", tags=["cat", "tail", "kitty", "black", "animal", "fluffy"])

    ANGEL = [
        "..........ww",
        "........wwww",
        "....wwwwwwww",
        "..wwwwwwwwww",
        "wwwwwwwwwwww",
        "ssssssssss..",
        "ssssssss....",
        ".ssssss.....",
        "..ssss......",
    ]
    apal = {"w": "#ffffff", "s": "#cfd8f0"}
    wl = [root("wl", (2, 3, 2.8), A("rot", "z", amp=14, speed=0.2, walk=1.0)),
          P("wl_fluff", (0, -1, -0.5), (2, 2, 2), "#ffffff", parent="wl", pattern="fluff")]
    wl += sprite("wl_", ANGEL, apal, "wl", oy=-5, oz=0.0)
    wr = [root("wr", (-2, 3, 2.8), A("rot", "z", amp=-14, speed=0.2, walk=1.0)),
          P("wr_fluff", (-2, -1, -0.5), (2, 2, 2), "#ffffff", parent="wr", pattern="fluff")]
    wr += sprite("wr_", ANGEL, apal, "wr", oy=-5, oz=0.0, xdir=-1)
    cos("angel_wings", "Angel Wings", "wings", 32, wl + wr, slot="back",
        tags=["angel", "wings", "white", "feather", "heaven", "holy"])

    DEVIL = [
        "..........kk",
        "........kkmm",
        "......kkmmmm",
        "....kkmmdmmm",
        "kkkkmmmdmmm.",
        "kmmmmdmmmm..",
        "kmmdmmmd.m..",
        ".mm.mm.d.m..",
        "..m..m......",
    ]
    dpal = {"k": "#3a0a12", "m": "#c4162a", "d": "#8a0f1c"}
    dl = [root("dl", (2, 3, 2.8), A("rot", "z", amp=20, speed=0.3, walk=1.2))]
    dl += sprite("dl_", DEVIL, dpal, "dl", oy=-5, oz=0.0)
    dr_ = [root("dr", (-2, 3, 2.8), A("rot", "z", amp=-20, speed=0.3, walk=1.2))]
    dr_ += sprite("dr_", DEVIL, dpal, "dr", oy=-5, oz=0.0, xdir=-1)
    cos("devil_wings", "Devil Wings", "wings", 33, dl + dr_, slot="back",
        tags=["devil", "demon", "bat", "wings", "red", "evil"])

    def straps(color, c2=None):
        out = []
        for side, x in (("l", 2), ("r", -3)):
            out.append(P(f"strap_f{side}", (x, -0.75, -2.75), (1, 8, 1), color, pattern="ribs"))
            out.append(P(f"strap_t{side}", (x, -0.75, -2.75), (1, 1, 6), color))
        return out

    BACKPACK_TEAL = "#2fa7a0"
    cos("small_backpack", "Small Backpack", "backpacks", 34, [
        P("main", (-4, 1, 2.5), (8, 9, 3), BACKPACK_TEAL, pattern="ribs", noise=0.05),
        P("flap", (-4, 0.5, 2.5), (8, 3, 4), "#1f8a84"),
        P("pocket", (-3, 6, 5.5), (6, 3, 1), "#4cc9c0"),
        P("zip", (-3, 6, 6.4), (6, 1, 1), "#ffd23a"),
        P("buckle", (-1, 2.5, 6.5), (2, 2, 1), "#ffd23a", pattern="buckle"),
        P("bottle_l", (4, 5, 3), (1, 4, 2), "#8fe0d8"),
        P("bottle_r", (-5, 5, 3), (1, 4, 2), "#8fe0d8"),
        *straps("#1b6f6a"),
    ], slot="back", motion="bounce", tags=["backpack", "bag", "school", "teal", "travel"])

    bear_face = backface(lambda x, y, w, h, p: (
        (30, 20, 14) if (x, y) in ((1, 1), (3, 1)) else
        (40, 28, 20) if (x, y) == (2, 2) else
        (240, 210, 170) if 1 <= x <= 3 and y >= 2 else None))
    belly_back = backface(lambda x, y, w, h, p: (240, 210, 170) if 1 <= x <= w - 2 and 1 <= y <= h - 2 else None)
    cos("teddy_bear_backpack", "Teddy Bear Backpack", "backpacks", 35, [
        P("torso", (-3, 2, 2.5), (6, 6, 3), "#b27a46", pattern=belly_back, noise=0.08),
        P("head", (-2.5, -1.5, 2.5), (5, 4, 3), "#b27a46", pattern=bear_face, noise=0.08),
        P("ear_l", (2, -2.5, 3), (2, 2, 1), "#b27a46", noise=0.08),
        P("ear_r", (-4, -2.5, 3), (2, 2, 1), "#b27a46", noise=0.08),
        P("arm_l", (3, 2.5, 3), (2, 4, 2), "#a06c3c", noise=0.08),
        P("arm_r", (-5, 2.5, 3), (2, 4, 2), "#a06c3c", noise=0.08),
        P("leg_l", (1, 8, 3.5), (2, 2, 3), "#a06c3c", noise=0.08),
        P("leg_r", (-3, 8, 3.5), (2, 2, 3), "#a06c3c", noise=0.08),
        P("bowtie", (-1.5, 1.5, 5.5), (3, 1, 1), "#d63a3a", pattern="gem"),
        *straps("#f0d9b5"),
    ], slot="back", motion="bounce", tags=["teddy", "bear", "plush", "backpack", "cute", "brown"])

    dragon_face = front(lambda x, y, w, h, p: (255, 214, 60) if (x, y) in ((0, 1), (2, 1)) else None)
    dragon_chain = [P("dt0", (-4, 3, 3.5), (2, 3, 2), "#2f8f78", pivot=(-3, 3, 4.5), rot=(0, 0, 8),
                      anim=A("rot", "z", amp=10, speed=0.12, walk=0.6))]
    for i in range(1, 5):
        dragon_chain.append(P(f"dt{i}", (-1, 0, -1), (2, 3 if i < 4 else 2, 2), "#2a8570" if i % 2 else "#2f8f78",
                              parent=f"dt{i - 1}", pivot=(0, 3, 0), rot=(0, 0, 8),
                              anim=A("rot", "z", amp=10, speed=0.12, phase=i * 0.55, walk=0.6)))
    sd_wing = lambda n, x, amp, xd: [
        root(n, (x, 1.5, 3.2), A("rot", "z", amp=amp, speed=0.28, walk=1.0)),
        *sprite(n + "_", ["...kk", "..kmm", ".kmmm", "kmmm.", "km..."], {"k": "#1f5f4f", "m": "#3fb394"},
                n, oy=-3, oz=0.0, xdir=xd),
    ]
    cos("shoulder_dragon", "Shoulder Dragon", "fantasy", 36, [
        P("body", (-5, 0, 2.5), (10, 3, 3), "#2f8f78", pattern=lambda f, x, y, w, h, p:
          hx("#37a58a") if f in ("front", "back") and (x + y) % 3 == 0 else None),
        *[P(f"spine{i}", (x, -1, 3.5), (1, 1, 1), "#ffd23a") for i, x in enumerate((-4, -2, 0, 2, 4))],
        P("neck", (3, -1, 0.5), (3, 3, 3), "#2f8f78"),
        P("head", (4, -3.5, -3), (3, 3, 4), "#37a58a", pattern=dragon_face),
        P("snout", (4.5, -2.5, -5), (2, 1, 2), "#2f8f78"),
        P("horn_a", (4, -5.5, -0.5), (1, 2, 1), "#ffd23a"),
        P("horn_b", (6, -5.5, -0.5), (1, 2, 1), "#ffd23a"),
        *dragon_chain,
        *sd_wing("sdwl", 3, 12, 1), *sd_wing("sdwr", -3, -12, -1),
    ], slot="back", motion="bounce", tags=["dragon", "green", "pet", "fantasy", "wings", "scales"])

    # ================================================================== FLOATING (5)
    def orbit(name, y, radius, speed, phase, bob, face=False, bob_speed=0.09):
        return root(name, (0, y, 0), A("orbit", radius=radius, speed=speed, phase=phase, bob=bob,
                                       bob_speed=bob_speed, face=face))

    HEART_A = [".pp.pp.", "pwppppp", "ppppppd", ".ppppd.", "..ppd..", "...d..."]
    HEART_B = [".r.r.", "rwrrr", "rrrrd", ".rrd.", "..d.."]
    HEART_C = ["l.l", "lll", ".l."]
    fh = []
    fh += [orbit("hA", 4, 9, 0.035, 0.0, 1.6, face=True)]
    fh += sprite("hA_", HEART_A, {"p": "#ff7eb3", "w": "#ffe0ee", "d": "#d6407f"}, "hA", depth=2, ox=-3.5, oy=-3)
    fh += [orbit("hB", 12, 8, 0.045, 2.1, 1.2, face=True, bob_speed=0.12)]
    fh += sprite("hB_", HEART_B, {"r": "#e8283c", "w": "#ffb0b8", "d": "#a01428"}, "hB", depth=2, ox=-2.5, oy=-2.5)
    fh += [orbit("hC", 8, 10, 0.03, 4.2, 2.0, face=True, bob_speed=0.07)]
    fh += sprite("hC_", HEART_C, {"l": "#e6d4ff"}, "hC", depth=1, ox=-1.5, oy=-1.5)
    cos("floating_hearts", "Floating Hearts", "cute", 37, fh, slot="floating",
        tags=["heart", "love", "pink", "cute", "valentine", "orbit"], fullbright=True)

    STAR5 = ["..y..", ".yyy.", "wyyyy", ".yyy.", ".y.y."]
    SPARK = ["..c..", "..c..", "ccwcc", "..c..", "..c.."]
    fs = []
    for i, (y, r, sp, ph) in enumerate(((3, 9, 0.03, 0.0), (14, 8, 0.04, 3.1))):
        fs += [orbit(f"s{i}", y, r, sp, ph, 1.5), root(f"s{i}_spin", (0, 0, 0), A("spin", "y", speed=0.08), parent=f"s{i}")]
        fs += sprite(f"s{i}_", STAR5, {"y": "#ffd23a", "w": "#fff7c2"}, f"s{i}_spin", depth=2, ox=-2.5, oy=-2.5)
    for i, (y, r, sp, ph) in enumerate(((9, 10, 0.05, 1.6), (18, 7, 0.06, 4.6))):
        fs += [orbit(f"k{i}", y, r, sp, ph, 2.0, bob_speed=0.15),
               root(f"k{i}_spin", (0, 0, 0), A("spin", "y", speed=-0.1), parent=f"k{i}")]
        fs += sprite(f"k{i}_", SPARK, {"c": "#8fe4ff", "w": "#ffffff"}, f"k{i}_spin", depth=1, ox=-2.5, oy=-2.5)
    cos("floating_stars", "Floating Stars", "magic", 38, fs, slot="floating",
        tags=["star", "sparkle", "night", "magic", "gold", "orbit"], fullbright=True)

    def butterfly(n, y, r, sp, ph, rows, pal, wing_amp=50, flap=0.9):
        wing_r = n + "wr"
        wing_l = n + "wl"
        out = [orbit(n, y, r, sp, ph, 1.8, face=False, bob_speed=0.1),
               P(n + "body", (-0.5, -1.5, -0.5), (1, 3, 1), "#2a1f1a", parent=n),
               P(n + "ant_l", (-1.5, -2.5, -0.5), (1, 1, 1), "#2a1f1a", parent=n),
               P(n + "ant_r", (0.5, -2.5, -0.5), (1, 1, 1), "#2a1f1a", parent=n),
               root(wing_r, (0.5, 0, 0), A("rot", "y", amp=wing_amp, speed=flap, phase=ph), parent=n),
               root(wing_l, (-0.5, 0, 0), A("rot", "y", amp=-wing_amp, speed=flap, phase=ph), parent=n)]
        out += sprite(n + "r_", rows, pal, wing_r, oy=-2.5, oz=-0.5, xdir=1, noise=0.03)
        out += sprite(n + "l_", rows, pal, wing_l, oy=-2.5, oz=-0.5, xdir=-1, noise=0.03)
        return out

    MONARCH = [".bbbb.", "boooob", "bwoo.b", "boooob", "..bbb."]
    MORPHO = ["kkkk..", "kbbbk.", "kbllbk", ".kbbbk", "..kkk."]
    SWALLOW = [".wwww.", "wpppw.", "wppppw", ".wpppw", ".w.w.."]
    fb = []
    fb += butterfly("m", 5, 9, 0.04, 0.0, MONARCH, {"b": "#1a1210", "o": "#ff8a1f", "w": "#ffffff"})
    fb += butterfly("b", 13, 8, 0.05, 2.2, MORPHO, {"k": "#101830", "b": "#2e6bff", "l": "#8fd2ff"}, flap=0.7)
    fb += butterfly("p", 9, 10, 0.035, 4.3, SWALLOW, {"w": "#ffffff", "p": "#ff9ec8"}, wing_amp=40, flap=1.1)
    cos("floating_butterflies", "Floating Butterflies", "nature", 39, fb, slot="floating",
        tags=["butterfly", "insect", "nature", "garden", "wings", "orbit"])

    GHOST = [".wwwww.", "wwwwwww", "wkwwwkw", "wkwwwkw", "pwwwwwp", "wwwmwww", "wwwwwww", "ww.w.ww"]
    fg = [orbit("g", 10, 9, 0.025, 0.8, 1.8, bob_speed=0.08)]
    fg += sprite("g_", GHOST, {"w": "#d8ecff", "k": "#1a1a2a", "p": "#ffb0c4", "m": "#6a6a8a"}, "g",
                 depth=3, ox=-3.5, oy=-4)
    fg += [P("g_cap", (-2.5, -6, -1.5), (5, 2, 3), "#4a6fe0", parent="g"),
           P("g_cap2", (-1.5, -8, -1), (3, 2, 2), "#4a6fe0", parent="g"),
           P("g_pom", (-0.5, -9, -0.5), (1, 1, 1), "#ffffff", parent="g")]
    cos("floating_ghost", "Mini Floating Ghost", "spooky", 40, fg, slot="floating",
        tags=["ghost", "boo", "spooky", "halloween", "glow", "sleepy"], fullbright=True)

    BLOSSOM = ["p.p.p", ".ppp.", "ppypp", ".ppp.", "p.p.p"]
    fc = []
    for i, (y, r, sp, ph) in enumerate(((4, 8, 0.03, 0.0), (11, 10, 0.04, 2.2), (17, 7, 0.035, 4.4))):
        fc += [orbit(f"b{i}", y, r, sp, ph, 2.2),
               root(f"b{i}_spin", (0, 0, 0), A("spin", "z", speed=0.05 + 0.02 * i), parent=f"b{i}")]
        fc += sprite(f"b{i}_", BLOSSOM, {"p": ["#ffb7d0", "#ffa6c4", "#ffc9dc"][i], "y": "#ffd966"},
                     f"b{i}_spin", depth=1, ox=-2.5, oy=-2.5, noise=0.03)
    for i in range(5):
        fc += [orbit(f"q{i}", 2 + i * 4, 6 + (i % 3) * 2, 0.05 + 0.01 * i, i * 1.3, 2.6, bob_speed=0.1 + 0.02 * i),
               root(f"q{i}_spin", (0, 0, 0), A("spin", "x", speed=0.09 + 0.02 * i), parent=f"q{i}"),
               P(f"q{i}_petal", (-1, -0.5, -0.5), (2, 1, 1), "#ffc4d8", parent=f"q{i}_spin", noise=0.03)]
    cos("floating_blossoms", "Floating Cherry Blossoms", "nature", 41, fc, slot="floating",
        tags=["cherry", "blossom", "sakura", "petals", "spring", "pink", "orbit"])

    # ================================================================== SHOULDER (5)
    def tabby(face, x, y, w, h, p):
        base = hx(p["color"])
        if (x + y * 2) % 4 == 0:
            return shade(base, 0.82)

    cat_face = front(lambda x, y, w, h, p: (60, 200, 90) if (x, y) in ((0, 1), (2, 1)) else
                     (255, 140, 165) if (x, y) == (1, 2) else None)
    cat_chain = [P("ct0", (5.5, -1.5, 1.5), (1, 1, 2), "#e8903a", pivot=(6, -1, 1.5), rot=(0, 0, 0),
                   anim=A("rot", "y", amp=12, speed=0.16, walk=0.8))]
    for i, (pitch, col) in enumerate(((35, "#e8903a"), (35, "#e8903a"), (30, "#fff0dc")), start=1):
        cat_chain.append(P(f"ct{i}", (-0.5, -0.5, 0), (1, 1, 2), col, parent=f"ct{i - 1}", pivot=(0, 0, 2),
                           rot=(pitch, 0, 0), anim=A("rot", "y", amp=12, speed=0.16, phase=i * 0.7, walk=0.8)))
    cos("mini_cat", "Mini Cat", "pets", 42, [
        P("body", (4.5, -3, -1.5), (3, 3, 3), "#e8903a", pattern=tabby),
        P("head", (4.5, -6, -2), (3, 3, 3), "#e8903a", pattern=cat_face),
        P("ear_l", (6.5, -7, -1.5), (1, 1, 1), "#e8903a"),
        P("ear_r", (4.5, -7, -1.5), (1, 1, 1), "#e8903a"),
        P("paw_l", (6.25, -1, -2.5), (1, 1, 1), "#fff0dc"),
        P("paw_r", (4.75, -1, -2.5), (1, 1, 1), "#fff0dc"),
        *cat_chain,
    ], slot="shoulder", tags=["cat", "kitten", "orange", "tabby", "pet", "buddy"])

    dog_face = front(lambda x, y, w, h, p: (30, 22, 16) if (x, y) in ((0, 1), (2, 1)) else None)
    cos("mini_dog", "Mini Dog", "pets", 43, [
        P("body", (4.5, -3, -1.5), (3, 3, 3), "#d9a05b"),
        P("belly", (5, -2.5, -2), (2, 2, 1), "#fff3df"),
        P("head", (4.25, -6.5, -2), (3, 3, 3), "#d9a05b", pattern=dog_face),
        P("snout", (5.25, -4.5, -3), (1, 1, 1), "#fff3df"),
        P("nose", (5.25, -5, -3), (1, 1, 1), "#1a1410"),
        P("tongue", (5.25, -3.5, -3), (1, 1, 1), "#ff7a8a"),
        P("ear_l", (7.25, -6, -1.5), (1, 2, 1), "#8a5a2a", pivot=(7.25, -6, -1), rot=(0, 0, -15)),
        P("ear_r", (3.5, -6, -1.5), (1, 2, 1), "#8a5a2a", pivot=(4.5, -6, -1), rot=(0, 0, 15)),
        P("paw_l", (6.25, -1, -2.5), (1, 1, 1), "#fff3df"),
        P("paw_r", (4.75, -1, -2.5), (1, 1, 1), "#fff3df"),
        P("tail", (5.5, -2, 1.5), (1, 1, 2), "#d9a05b", pivot=(6, -1.5, 1.5), rot=(-40, 0, 0),
          anim=A("rot", "y", amp=32, speed=0.75)),
    ], slot="shoulder", tags=["dog", "puppy", "shiba", "pet", "buddy", "wag"])

    dragon_head = front(lambda x, y, w, h, p: (255, 220, 60) if (x, y) in ((0, 1), (3, 1)) else None)
    md_chain = [P("mt0", (5.5, -2, 1.5), (1, 1, 2), "#d9382c", pivot=(6, -1.5, 1.5),
                  anim=A("rot", "y", amp=14, speed=0.14, walk=0.6))]
    for i, (pitch, col) in enumerate(((30, "#d9382c"), (30, "#c42f25"), (25, "#ffb02a")), start=1):
        md_chain.append(P(f"mt{i}", (-0.5, -0.5, 0), (1, 1, 2), col, parent=f"mt{i - 1}", pivot=(0, 0, 2),
                          rot=(pitch, 0, 0), anim=A("rot", "y", amp=14, speed=0.14, phase=i * 0.6, walk=0.6)))
    mdw = lambda n, x, amp, xd: [
        root(n, (x, -2.5, 1.5), A("rot", "z", amp=amp, speed=0.4)),
        *sprite(n + "_", ["..m", ".mm", "mmm"], {"m": "#ff7a5a"}, n, oy=-2, oz=0.0, xdir=xd),
    ]
    cos("mini_dragon", "Mini Dragon", "fantasy", 44, [
        P("body", (4.5, -3, -1.5), (3, 3, 3), "#d9382c"),
        P("belly", (5, -2.5, -2), (2, 2, 1), "#ffb02a"),
        P("head", (4, -7, -2.5), (4, 4, 4), "#e8483a", pattern=dragon_head),
        P("snout", (5, -5, -3.5), (2, 1, 1), "#ffb7a0"),
        P("horn_l", (7, -9, -1), (1, 2, 1), "#ffd23a"),
        P("horn_r", (4, -9, -1), (1, 2, 1), "#ffd23a"),
        P("spike1", (5.5, -4, 1.5), (1, 1, 1), "#ffb02a"),
        P("spike2", (5.5, -3, 1.5), (1, 1, 1), "#ffb02a"),
        *mdw("mwl", 7.5, 22, 1), *mdw("mwr", 4.5, -22, -1),
        *md_chain,
    ], slot="shoulder", tags=["dragon", "red", "baby", "fire", "pet", "fantasy"])

    SGHOST = [".wwww.", "wwwwww", "wkwwkw", "wwwwww", "wwmmww", "rrrrrr", "wwwwww", "w.ww.w"]
    cos("mini_ghost", "Mini Ghost", "spooky", 45, [
        root("sg", (6, 0, 0), A("bob", amp=0.5, speed=0.1)),
        *sprite("sg_", SGHOST, {"w": "#ffffff", "k": "#1a1a2a", "m": "#7a5a8a", "r": "#d63a3a"}, "sg",
                depth=3, ox=-3, oy=-8),
        root("sga", (3.5, -4, 0), A("rot", "z", amp=25, speed=0.3), parent="sg"),
        P("sga_arm", (-1, -2, -0.5), (1, 2, 1), "#ffffff", parent="sga"),
        root("sgb", (8.5, -4, 0), A("rot", "z", amp=-25, speed=0.3, phase=1.5), parent="sg"),
        P("sgb_arm", (0, -2, -0.5), (1, 2, 1), "#ffffff", parent="sgb"),
    ], slot="shoulder", tags=["ghost", "boo", "scarf", "spooky", "halloween", "friendly"])

    bear_mini = front(lambda x, y, w, h, p: (30, 20, 14) if (x, y) in ((0, 1), (2, 1)) else
                      (40, 28, 20) if (x, y) == (1, 2) else None)
    MINIHEART = [".r.r.", "rrrrr", ".rrr.", "..r.."]
    cos("mini_teddy", "Mini Teddy Bear", "cute", 46, [
        P("body", (4.5, -3, -1.5), (3, 3, 3), "#8a5230", noise=0.08),
        P("belly", (5, -2.5, -2), (2, 2, 1), "#e8c9a0"),
        P("head", (4.5, -6, -2), (3, 3, 3), "#8a5230", pattern=bear_mini, noise=0.08),
        P("muzzle", (5, -4.5, -3), (1, 1, 1), "#e8c9a0"),
        P("ear_l", (6.5, -7, -1.5), (1, 1, 1), "#8a5230"),
        P("ear_r", (4.5, -7, -1.5), (1, 1, 1), "#8a5230"),
        P("bow", (4.5, -3.5, -2.25), (3, 1, 1), "#d63a3a", pattern="gem"),
        P("leg_l", (6, -1, -3.5), (1, 1, 2), "#7a4628"),
        P("leg_r", (5, -1, -3.5), (1, 1, 2), "#7a4628"),
        P("arm_l", (7.5, -3, -1), (1, 2, 1), "#7a4628"),
        P("arm_r", (3.5, -3, -1), (1, 2, 1), "#7a4628"),
        root("heart", (6, -2, -3.8), A("bob", amp=0.4, speed=0.12)),
        *sprite("heart_", MINIHEART, {"r": "#ff4a6a"}, "heart", depth=1, ox=-2.5, oy=-2),
    ], slot="shoulder", tags=["teddy", "bear", "plush", "heart", "bowtie", "cute", "brown"])

    # ================================================================== CAPES (14)
    def sprite_on(canvas, rows, pal, x0, y0):
        w = max(len(r) for r in rows)
        for r, row in enumerate(rows):
            assert len(row) == w, (row, len(row), w)
            for c, ch in enumerate(row):
                if ch == "." or ch not in pal:
                    continue
                x, y = x0 + c, y0 + r
                if 0 <= x < 10 and 0 <= y < 16:
                    canvas[y][x] = pal[ch]

    def lerp(a, b, t):
        return tuple(int(a[i] + (b[i] - a[i]) * t) for i in range(3))

    def gradient(canvas, top, bottom):
        for y in range(16):
            for x in range(10):
                canvas[y][x] = lerp(top, bottom, y / 15)

    def finish(canvas, trim, hem=None):
        for x in range(10):
            canvas[0][x] = canvas[1][x] = trim
            canvas[14][x] = hem(x) if hem else trim
            canvas[15][x] = (hem(x) if hem else trim) if x % 2 == 0 else None

    def cape(cid, name, order, cat, builder, lining, trim, tags, hem=None):
        canvas = [[None] * 10 for _ in range(16)]
        builder(canvas)
        finish(canvas, trim, hem)
        lin = lining

        def painter(face, x, y, w, h, p):
            if face == "back":
                c = canvas[y][x]
                return (0, 0, 0, 0) if c is None else tuple(c) + (255,)
            if face == "front":
                c = canvas[y][x]
                return (0, 0, 0, 0) if c is None else lin + (255,)
            return trim + (255,)

        cos(cid, name, cat, order, [P("cape", (-5, 0, 2.4), (10, 16, 1), "#ffffff", pattern=painter)],
            slot="cape", motion="cape", tags=tags)

    rgb = hx
    W = (255, 255, 255)

    def c_hearts(cv):
        gradient(cv, rgb("#ffc2dc"), rgb("#ff8fbd"))
        for (x, y) in ((0, 3), (5, 7), (1, 10)):
            sprite_on(cv, [".h.h.", "hhhhh", ".hhh.", "..h.."], {"h": W}, x, y)
        for (x, y) in ((6, 3), (2, 7), (6, 11)):
            sprite_on(cv, ["r.r", "rrr", ".r."], {"r": rgb("#e8284e")}, x, y)

    cape("cape_hearts", "Pink Hearts Cape", 47, "cute", c_hearts, rgb("#ff9ec8"), rgb("#ff6fa8"),
         ["pink", "hearts", "love", "cute", "cape"])

    def c_stars(cv):
        gradient(cv, rgb("#161f5c"), rgb("#3b5bd9"))
        for (x, y) in ((1, 3), (6, 6), (2, 10)):
            sprite_on(cv, ["..y..", ".yyy.", "yyyyy", ".yyy.", ".y.y."], {"y": rgb("#ffd84a")}, x, y)
        for (x, y) in ((7, 3), (0, 8), (8, 11), (5, 2), (4, 12)):
            cv[y][x] = W
        sprite_on(cv, ["yy.", "y..", "yy."], {"y": rgb("#fff3a0")}, 6, 9)

    cape("cape_stars", "Blue Stars Cape", 48, "cute", c_stars, rgb("#2a3fa0"), rgb("#ffd84a"),
         ["blue", "stars", "night", "sparkle", "cape"])

    def c_clouds(cv):
        gradient(cv, rgb("#78c8ff"), rgb("#cdeeff"))
        cloud = [".ww.ww.", "wwwwwww", ".sssss."]
        for (x, y) in ((1, 3), (3, 7), (0, 11)):
            sprite_on(cv, cloud, {"w": W, "s": rgb("#bfe4ff")}, x, y)
        cv[5][8] = cv[9][1] = W

    cape("cape_clouds", "Cute Clouds Cape", 49, "cute", c_clouds, rgb("#a8dcff"), rgb("#ffffff"),
         ["cloud", "sky", "blue", "soft", "cute", "cape"])

    def c_straw(cv):
        for y in range(16):
            for x in range(10):
                cv[y][x] = rgb("#fff0f3") if (x + y) % 5 else rgb("#ffe0e8")
        berry = [".ggg.", "rrrrr", "ryryr", ".rrr.", "..r.."]
        pal = {"g": rgb("#4aa832"), "r": rgb("#e8283c"), "y": rgb("#ffe9a0")}
        for (x, y) in ((0, 3), (5, 5), (1, 9), (5, 11)):
            sprite_on(cv, berry, pal, x, y)

    cape("cape_strawberries", "Strawberry Cape", 50, "cute", c_straw, rgb("#ffc9d6"), rgb("#e8283c"),
         ["strawberry", "fruit", "red", "sweet", "cute", "cape"],
         hem=lambda x: rgb("#e8283c") if (x // 2) % 2 == 0 else W)

    def c_blossom(cv):
        gradient(cv, rgb("#ffe0ec"), rgb("#ffc6dd"))
        for i in range(9):
            cv[2 + i][i] = rgb("#7a4a30")
            if i < 8:
                cv[2 + i][i + 1] = rgb("#7a4a30")
        flower = ["p.p.p", ".ppp.", "ppypp", ".ppp.", "p.p.p"]
        pal = {"p": rgb("#ff9fc2"), "y": rgb("#ffe27a")}
        for (x, y) in ((4, 4), (0, 9), (5, 10)):
            sprite_on(cv, flower, pal, x, y)
        for (x, y) in ((8, 3), (2, 7), (8, 8), (3, 12), (7, 13)):
            cv[y][x] = rgb("#ffb7d0")

    cape("cape_blossoms", "Cherry Blossom Cape", 51, "cute", c_blossom, rgb("#ffb7d0"), rgb("#e0709a"),
         ["cherry", "blossom", "sakura", "spring", "pink", "cape"])

    def c_blackcat(cv):
        gradient(cv, rgb("#2a1747"), rgb("#4a2a7a"))
        for y in range(3, 13):
            for x in range(10):
                if (x - 4.5) ** 2 + (y - 8) ** 2 <= 17:
                    cv[y][x] = rgb("#ffd84a")
        sprite_on(cv, ["kk....kk", "kpk..kpk", "kkkkkkkk", "keekkeek", "kkkkkkkk", "lkknnkkl", "kkkmmkkk", ".kkkkkk."],
                  {"k": rgb("#0d0d12"), "p": rgb("#ff8fb0"), "e": rgb("#ffd23a"), "l": rgb("#5a5a6a"),
                   "n": rgb("#ff8fb0"), "m": rgb("#3a3a4a")}, 1, 5)
        for (x, y) in ((8, 3), (0, 4), (9, 12), (0, 12)):
            cv[y][x] = W

    cape("cape_black_cat", "Black Cat Cape", 52, "cats", c_blackcat, rgb("#1e1136"), rgb("#6a3fb0"),
         ["black", "cat", "moon", "witch", "spooky", "cape"])

    def c_orangecat(cv):
        gradient(cv, rgb("#fff1dc"), rgb("#ffd9a8"))
        for (x, y) in ((0, 3), (8, 4), (9, 12), (0, 13)):
            cv[y][x] = rgb("#e8b080")
            if x < 9:
                cv[y][x + 1] = rgb("#e8b080")
        sprite_on(cv, ["oo....oo", "opo..opo", "ooddddoo", "oeeooeeo", "olloollo", "ooonnooo", "ollmmllo", ".oooooo."],
                  {"o": rgb("#f09a3e"), "d": rgb("#c9701f"), "p": rgb("#ffb0b0"), "e": rgb("#2e8b4a"),
                   "l": rgb("#fff0dc"), "n": rgb("#ff8fa3"), "m": rgb("#8a4a2a")}, 1, 4)
        sprite_on(cv, ["f.f", "fff", ".f."], {"f": rgb("#7a9ab0")}, 3, 12)

    cape("cape_orange_cat", "Orange Cat Cape", 53, "cats", c_orangecat, rgb("#ffcf94"), rgb("#f09a3e"),
         ["orange", "cat", "tabby", "ginger", "fish", "cape"])

    def c_whitecat(cv):
        gradient(cv, rgb("#a8b8f0"), rgb("#8aa0e8"))
        for (x, y) in ((0, 3), (9, 5), (8, 12), (1, 12), (4, 3)):
            cv[y][x] = W
        sprite_on(cv, ["ww....ww", "wpw..wpw", "wwwwwwww", "wbbwwbbw", "wwwwwwww", "swwnnwws", "wwwmmwww", ".wwwwww."],
                  {"w": rgb("#fbfbff"), "p": rgb("#ffb0c4"), "b": rgb("#5aa0ff"), "s": rgb("#b8b8c8"),
                   "n": rgb("#ff9fb5"), "m": rgb("#9a8a9a")}, 1, 4)
        sprite_on(cv, ["rr.", "rrr", ".rr"], {"r": rgb("#ff78a8")}, 6, 3)

    cape("cape_white_cat", "White Cat Cape", 54, "cats", c_whitecat, rgb("#7a90e0"), rgb("#fbfbff"),
         ["white", "cat", "snow", "kitty", "blue", "cape"])

    def c_corgi(cv):
        gradient(cv, rgb("#ffe9b8"), rgb("#ffd890"))
        for (x, y) in ((0, 3), (6, 3), (2, 13), (7, 13)):
            sprite_on(cv, ["b.b", ".b.", "b.b"], {"b": rgb("#fffaf0")}, x, y)
        sprite_on(cv, ["oo.....oo", "ooo...ooo", "ooooooooo", "oeoooooeo", "ooolllooo", "olllnlllo",
                       "ollmmmllo", "..lltll.."],
                  {"o": rgb("#e8a24e"), "l": rgb("#fff6e6"), "e": rgb("#1a1a1a"), "n": rgb("#1a1a1a"),
                   "m": rgb("#5a3a2a"), "t": rgb("#ff7a8a")}, 0, 5)

    cape("cape_corgi", "Corgi Cape", 55, "dogs", c_corgi, rgb("#ffcf70"), rgb("#e8a24e"),
         ["corgi", "dog", "puppy", "fluffy", "butt", "cape"])

    def c_shiba(cv):
        gradient(cv, rgb("#d8f0d0"), rgb("#b8e0b0"))
        for (x, y) in ((1, 3), (7, 4), (8, 13), (1, 12)):
            sprite_on(cv, [".r.", "rrr", ".r."], {"r": rgb("#d9632a")}, x, y)
        sprite_on(cv, ["oo.....oo", "opo...opo", "ooooooooo", "obooooobo", "oeoooooeo", "olllnlllo",
                       "ollmmmllo", "..lllll..", "..rrrrr.."],
                  {"o": rgb("#d68a3c"), "l": rgb("#fff3df"), "b": rgb("#fff3df"), "e": rgb("#1a1a1a"),
                   "n": rgb("#1a1a1a"), "m": rgb("#6a3a2a"), "p": rgb("#ffb0a0"), "r": rgb("#d93a3a")}, 0, 4)

    cape("cape_shiba", "Shiba Inu Cape", 56, "dogs", c_shiba, rgb("#98cf90"), rgb("#d93a3a"),
         ["shiba", "inu", "dog", "japan", "doge", "cape"])

    def c_golden(cv):
        gradient(cv, rgb("#fff3c4"), rgb("#ffe08a"))
        for y in range(11, 15):
            for x in range(10):
                pass
        ball = ["gggg", "gwwg", "gwwg", "gggg"]
        sprite_on(cv, [".gg.", "gwwg", "gwwg", ".gg."], {"g": rgb("#9ad63a"), "w": rgb("#e8ff9a")}, 5, 12)
        sprite_on(cv, ["..gggggg..", ".gggggggg.", "dggggggggd", "dgeggggegd", "dgggllgggd", "dgglnnlggd",
                       "dgglmmlggd", ".d.gltlg.d"],
                  {"g": rgb("#f2c05a"), "d": rgb("#c98a2e"), "e": rgb("#3a2410"), "l": rgb("#fbe3a8"),
                   "n": rgb("#1a1a1a"), "m": rgb("#5a3a1a"), "t": rgb("#ff7a8a")}, 0, 3)

    cape("cape_golden_retriever", "Golden Retriever Cape", 57, "dogs", c_golden, rgb("#ffd060"), rgb("#c98a2e"),
         ["golden", "retriever", "dog", "puppy", "ball", "cape"])

    def c_panda(cv):
        gradient(cv, rgb("#bfe8b0"), rgb("#98d68a"))
        for x in (1, 8):
            for y in range(2, 14):
                cv[y][x] = rgb("#4a9a3a") if y % 4 else rgb("#2f7a2a")
        sprite_on(cv, ["kk....kk", "kkwwwwkk", "wwwwwwww", "wkewwekw", "wkkwwkkw", "wwwnnwww", "wwwmmwww", ".wwwwww."],
                  {"k": rgb("#1a1a1a"), "w": rgb("#fdfdfd"), "e": W, "n": rgb("#1a1a1a"), "m": rgb("#5a5a5a")}, 1, 4)

    cape("cape_panda", "Panda Cape", 58, "animals", c_panda, rgb("#78c068"), rgb("#1a1a1a"),
         ["panda", "bamboo", "bear", "china", "black", "white", "cape"])

    def c_fox(cv):
        gradient(cv, rgb("#ffd9a8"), rgb("#ffb36b"))
        for (x, y) in ((0, 3), (9, 4), (1, 13), (8, 12), (5, 3)):
            cv[y][x] = rgb("#d93a2a") if (x + y) % 2 else rgb("#f07a2a")
        sprite_on(cv, ["d.......d", "oo.....oo", "opo...opo", "ooooooooo", "oeoooooeo", "oll" + "ooo" + "llo",
                       "olllnlllo", ".llmmmll.", "..lllll.."],
                  {"o": rgb("#f07a2a"), "d": rgb("#2a1a10"), "l": rgb("#fff4e8"), "p": rgb("#3a2a20"),
                   "e": rgb("#1a1a1a"), "n": rgb("#1a1a1a"), "m": rgb("#5a3a2a")}, 0, 3)

    cape("cape_fox", "Fox Cape", 59, "animals", c_fox, rgb("#ff9a4a"), rgb("#f07a2a"),
         ["fox", "orange", "autumn", "forest", "wild", "cape"])

    def c_bunny(cv):
        gradient(cv, rgb("#e8dcff"), rgb("#cdb8ff"))
        for (x, y) in ((0, 3), (9, 5), (0, 12), (9, 13)):
            sprite_on(cv, ["p.", ".p"] if False else ["g"], {"g": rgb("#ffb0c8")}, x, y)
        for (x, y) in ((8, 3), (1, 3), (8, 12)):
            cv[y][x] = rgb("#ff9a3a")
            cv[y + 1][x] = rgb("#ff9a3a")
            cv[y - 1][x] = rgb("#5ac040")
        sprite_on(cv, [".ww..ww.", ".wp..pw.", ".wp..pw.", ".wp..pw.", ".ww..ww.", "wwwwwwww", "wewwwwew",
                       "wwwwwwww", "wwwnnwww", "wwwmmwww", ".wwwwww."],
                  {"w": rgb("#fffaf5"), "p": rgb("#ffb0c8"), "e": rgb("#3a2a4a"), "n": rgb("#ff8fb0"),
                   "m": rgb("#b08a9a")}, 1, 2)

    cape("cape_bunny", "Bunny Cape", 60, "animals", c_bunny, rgb("#b8a0f0"), rgb("#fffaf5"),
         ["bunny", "rabbit", "easter", "carrot", "lavender", "cape"])
