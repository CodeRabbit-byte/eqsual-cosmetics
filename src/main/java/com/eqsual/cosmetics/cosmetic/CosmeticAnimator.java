package com.eqsual.cosmetics.cosmetic;

import net.minecraft.client.model.ModelPart;

/** Evaluates part animations (wing flaps, tail sway, orbiting, bobbing). Uses real time so it also runs in menus. */
public final class CosmeticAnimator {
    private CosmeticAnimator() {
    }

    /** Current animation clock in ticks, independent of the game's pause state. */
    public static double clock() {
        return (System.currentTimeMillis() % 7_200_000L) / 50.0;
    }

    /**
     * @param animated false freezes everything at its start pose (used when animations are off)
     * @param limb     walk speed (0 standing, ~1 sprinting); amplifies wing/tail motion
     */
    public static void apply(Cosmetic cosmetic, boolean animated, float limb) {
        double t = animated ? clock() : 0.0;
        float walk = animated ? limb : 0f;
        for (Cosmetic.AnimPart ap : cosmetic.animParts()) {
            AnimSpec a = ap.anim();
            ModelPart m = ap.part();
            float th = (float) (t * a.speed() + a.phase());
            float[] r = {ap.rx(), ap.ry(), ap.rz()};
            float x = ap.px(), y = ap.py(), z = ap.pz();

            switch (a.type()) {
                case "rot" -> r[a.axis()] += (float) Math.toRadians(
                        a.offset() + a.amp() * (1f + a.walk() * walk * 3f) * Math.sin(th));
                case "spin" -> r[a.axis()] += th;
                case "bob" -> y += (float) (a.amp() * Math.sin(th));
                case "orbit" -> {
                    x += (float) (a.radius() * Math.cos(th));
                    z += (float) (a.radius() * Math.sin(th));
                    y += (float) (a.bob() * Math.sin(t * a.bobSpeed() + a.phase()));
                    if (a.face()) {
                        r[1] += -th - (float) (Math.PI / 2);
                    }
                }
                default -> {
                }
            }
            m.setOrigin(x, y, z);
            m.setAngles(r[0], r[1], r[2]);
        }
    }
}
