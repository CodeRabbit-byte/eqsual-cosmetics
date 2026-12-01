package com.eqsual.cosmetics.cosmetic;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

/**
 * One textured box of a cosmetic. Coordinates are head-model units (1 unit = 1/16 block),
 * relative to the head pivot, Y pointing down. Rotation is in degrees around {@code pivot}.
 */
public record PartSpec(String name, float ox, float oy, float oz, float w, float h, float d,
                       int u, int v, float inflate,
                       float px, float py, float pz, float rx, float ry, float rz) {

    public static PartSpec fromJson(JsonObject o, int index) {
        float[] origin = vec(o, "origin", null);
        float[] size = vec(o, "size", null);
        float[] uv = vec(o, "uv", new float[]{0, 0});
        float[] pivot = vec(o, "pivot", new float[]{0, 0, 0});
        float[] rot = vec(o, "rotation", new float[]{0, 0, 0});
        String name = o.has("name") ? o.get("name").getAsString() : "part" + index;
        float inflate = o.has("inflate") ? o.get("inflate").getAsFloat() : 0f;
        return new PartSpec(name, origin[0], origin[1], origin[2], size[0], size[1], size[2],
                (int) uv[0], (int) uv[1], inflate,
                pivot[0], pivot[1], pivot[2], rot[0], rot[1], rot[2]);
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
