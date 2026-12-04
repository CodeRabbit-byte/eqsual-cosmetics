package com.eqsual.cosmetics.cosmetic;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import org.jetbrains.annotations.Nullable;

/**
 * One part of a cosmetic: a textured box, or an empty pivot that only carries animation/children.
 * Root parts use absolute coordinates for origin and pivot. Parts with a {@code parent} use a pivot
 * relative to the parent's pivot and an origin relative to their own pivot, so they inherit the
 * parent's rotation and animation. Rotation is in degrees. Units are 1/16 block.
 */
public record PartSpec(String name, @Nullable String parent, boolean empty,
                       float ox, float oy, float oz, float w, float h, float d,
                       int u, int v, float inflate,
                       float px, float py, float pz, float rx, float ry, float rz,
                       @Nullable AnimSpec anim) {

    public static PartSpec fromJson(JsonObject o, int index) {
        boolean empty = o.has("empty") && o.get("empty").getAsBoolean();
        float[] origin = empty ? new float[]{0, 0, 0} : vec(o, "origin", null);
        float[] size = empty ? new float[]{0, 0, 0} : vec(o, "size", null);
        float[] uv = vec(o, "uv", new float[]{0, 0});
        float[] pivot = vec(o, "pivot", new float[]{0, 0, 0});
        float[] rot = vec(o, "rotation", new float[]{0, 0, 0});
        String name = o.has("name") ? o.get("name").getAsString() : "part" + index;
        String parent = o.has("parent") ? o.get("parent").getAsString() : null;
        float inflate = o.has("inflate") ? o.get("inflate").getAsFloat() : 0f;
        AnimSpec anim = o.has("anim") ? AnimSpec.fromJson(o.getAsJsonObject("anim")) : null;
        return new PartSpec(name, parent, empty, origin[0], origin[1], origin[2], size[0], size[1], size[2],
                (int) uv[0], (int) uv[1], inflate, pivot[0], pivot[1], pivot[2], rot[0], rot[1], rot[2], anim);
    }

    private static float[] vec(JsonObject o, String key, float[] fallback) {
        if (!o.has(key)) {
            if (fallback == null) {
                throw new IllegalArgumentException("part is missing required field '" + key + "'");
            }
            return fallback;
        }
        JsonArray a = o.getAsJsonArray(key);
        float[] out = new float[a.size()];
        for (int i = 0; i < out.length; i++) {
            out[i] = a.get(i).getAsFloat();
        }
        return out;
    }
}
