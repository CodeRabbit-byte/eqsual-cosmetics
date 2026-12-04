package com.eqsual.cosmetics.cosmetic;

import com.google.gson.JsonObject;

/**
 * Per-part animation, evaluated every frame by {@link CosmeticAnimator}.
 * <ul>
 *   <li>{@code rot}   swing around an axis: offset + amp * sin(t*speed + phase), amplitude boosted by walking</li>
 *   <li>{@code spin}  continuous rotation around an axis</li>
 *   <li>{@code bob}   vertical bobbing</li>
 *   <li>{@code orbit} circle around the vertical axis (radius, speed, phase) with a vertical bob</li>
 * </ul>
 * Angles are degrees in JSON; speed is radians per tick.
 */
public record AnimSpec(String type, int axis, float amp, float speed, float phase, float offset, float walk,
                       float radius, float bob, float bobSpeed, boolean face) {

    public static AnimSpec fromJson(JsonObject o) {
        String axis = o.has("axis") ? o.get("axis").getAsString() : "y";
        return new AnimSpec(
                o.has("type") ? o.get("type").getAsString() : "rot",
                axis.equals("x") ? 0 : axis.equals("z") ? 2 : 1,
                f(o, "amp", 0f), f(o, "speed", 0.1f), f(o, "phase", 0f), f(o, "offset", 0f), f(o, "walk", 0f),
                f(o, "radius", 0f), f(o, "bob", 0f), f(o, "bob_speed", 0.09f),
                o.has("face") && o.get("face").getAsBoolean());
    }

    private static float f(JsonObject o, String key, float fallback) {
        return o.has(key) ? o.get(key).getAsFloat() : fallback;
    }
}
