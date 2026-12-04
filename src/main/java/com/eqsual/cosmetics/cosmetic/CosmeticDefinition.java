package com.eqsual.cosmetics.cosmetic;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.minecraft.util.Identifier;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Data-driven description of a cosmetic, parsed from {@code assets/<namespace>/cosmetics/<name>.json}.
 * Texture and icon default to {@code textures/cosmetic/<name>.png} and {@code textures/icon/<name>.png}.
 * {@code slot} defaults to head so cosmetics from before slots existed keep working.
 * {@code motion} is a whole-model behaviour: none, cape (swings with movement) or bounce (backpack bob).
 */
public record CosmeticDefinition(Identifier id, String name, Slot slot, String category, List<String> tags,
                                 int order, boolean og, boolean fullbright, String motion,
                                 int texWidth, int texHeight, List<PartSpec> parts,
                                 Identifier texture, Identifier icon) {

    public static CosmeticDefinition fromJson(Identifier id, JsonObject json) {
        String name = json.has("name") ? json.get("name").getAsString() : id.getPath();
        Slot slot = json.has("slot") ? Slot.byId(json.get("slot").getAsString()) : Slot.HEAD;
        String category = json.has("category") ? json.get("category").getAsString() : "misc";
        int order = json.has("order") ? json.get("order").getAsInt() : 1000;
        boolean og = json.has("og") && json.get("og").getAsBoolean();
        boolean fullbright = json.has("fullbright") && json.get("fullbright").getAsBoolean();
        String motion = json.has("motion") ? json.get("motion").getAsString() : "none";

        List<String> tags = new ArrayList<>();
        if (json.has("tags")) {
            for (JsonElement e : json.getAsJsonArray("tags")) {
                tags.add(e.getAsString().toLowerCase(Locale.ROOT));
            }
        }

        int texW = 64;
        int texH = 64;
        if (json.has("texture_size")) {
            texW = json.getAsJsonArray("texture_size").get(0).getAsInt();
            texH = json.getAsJsonArray("texture_size").get(1).getAsInt();
        }

        List<PartSpec> parts = new ArrayList<>();
        int i = 0;
        for (JsonElement e : json.getAsJsonArray("parts")) {
            parts.add(PartSpec.fromJson(e.getAsJsonObject(), i++));
        }
        if (parts.isEmpty()) {
            throw new IllegalArgumentException("cosmetic has no parts");
        }

        Identifier texture = json.has("texture")
                ? Identifier.of(json.get("texture").getAsString())
                : Identifier.of(id.getNamespace(), "textures/cosmetic/" + id.getPath() + ".png");
        Identifier icon = json.has("icon")
                ? Identifier.of(json.get("icon").getAsString())
                : Identifier.of(id.getNamespace(), "textures/icon/" + id.getPath() + ".png");

        return new CosmeticDefinition(id, name, slot, category, List.copyOf(tags), order, og, fullbright, motion,
                texW, texH, List.copyOf(parts), texture, icon);
    }

    /** Key used for equipping and saving, e.g. {@code eqsual_cosmetics:santa_hat}. */
    public String key() {
        return id.toString();
    }
}
