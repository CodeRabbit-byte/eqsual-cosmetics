package com.eqsual.cosmetics.cosmetic;

/**
 * Where a cosmetic is worn. Each slot holds at most one cosmetic and slots are independent, so a
 * player can wear a head item, back item, floating item, shoulder pet and cape at the same time.
 * (cx, cy, cz) is the point, in blocks and in the slot's attach space, that size scaling pivots around.
 */
public enum Slot {
    HEAD("head", 0.0f, -0.25f, 0.0f),
    BACK("back", 0.0f, 0.40f, 0.20f),
    FLOATING("floating", 0.0f, 0.50f, 0.0f),
    SHOULDER("shoulder", 0.375f, 0.0f, 0.0f),
    CAPE("cape", 0.0f, 0.0f, 0.15f);

    public final String id;
    public final float cx, cy, cz;

    Slot(String id, float cx, float cy, float cz) {
        this.id = id;
        this.cx = cx;
        this.cy = cy;
        this.cz = cz;
    }

    public String langKey() {
        return "eqsual_cosmetics.slot." + id;
    }

    public static Slot byId(String id) {
        for (Slot s : values()) {
            if (s.id.equals(id)) {
                return s;
            }
        }
        return HEAD;
    }
}
