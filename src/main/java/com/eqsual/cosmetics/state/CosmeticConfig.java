package com.eqsual.cosmetics.state;

import com.eqsual.cosmetics.EqsualCosmetics;
import com.eqsual.cosmetics.cosmetic.Slot;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.fabricmc.loader.api.FabricLoader;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

/**
 * Everything that persists, in {@code config/eqsual_cosmetics.json}: equipped cosmetic per slot,
 * favorites, per-cosmetic customization, display options, sort order and the selected theme.
 * Defaults: nothing equipped, no favorites, Classic theme.
 */
public final class CosmeticConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    public static final float MIN_SCALE = 0.5f;
    public static final float MAX_SCALE = 1.5f;
    public static final float MAX_OFFSET = 4f;
    public static final int SORT_MODES = 4; // 0 default, 1 A-Z, 2 Z-A, 3 favorites first

    /** Per-cosmetic customization. */
    public static final class Custom {
        public float scale = 1.0f;
        public float yOffset = 0.0f;
        public boolean animated = true;

        boolean isDefault() {
            return scale == 1.0f && yOffset == 0.0f && animated;
        }
    }

    private static final Custom DEFAULT = new Custom();

    public static final Map<Slot, String> equipped = new EnumMap<>(Slot.class);
    public static final Set<String> favorites = new LinkedHashSet<>();
    private static final Map<String, Custom> custom = new HashMap<>();

    public static boolean visible = true;
    public static boolean animations = true;
    public static int sort = 0;
    public static String theme = "classic";
    public static String baseTheme = "classic"; // last non-Hello-Kitty theme, restored when Hello Kitty is turned off

    private CosmeticConfig() {
    }

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("eqsual_cosmetics.json");
    }

    // ------------------------------------------------------------------ accessors

    public static boolean isFavorite(String key) {
        return favorites.contains(key);
    }

    public static void toggleFavorite(String key) {
        if (!favorites.remove(key)) {
            favorites.add(key);
        }
        save();
    }

    /** Read-only view; never creates an entry. */
    public static Custom peek(String key) {
        Custom c = custom.get(key);
        return c == null ? DEFAULT : c;
    }

    /** Editable entry for a cosmetic, created on demand. */
    public static Custom custom(String key) {
        return custom.computeIfAbsent(key, k -> new Custom());
    }

    public static void resetSettings() {
        custom.clear();
        visible = true;
        animations = true;
        sort = 0;
        save();
    }

    // ------------------------------------------------------------------ persistence

    public static void load() {
        Path file = file();
        if (!Files.exists(file)) {
            return;
        }
        try (Reader reader = Files.newBufferedReader(file)) {
            JsonObject json = JsonParser.parseReader(reader).getAsJsonObject();

            equipped.clear();
            if (json.has("equipped")) {
                JsonElement e = json.get("equipped");
                if (e.isJsonObject()) {
                    for (Map.Entry<String, JsonElement> en : e.getAsJsonObject().entrySet()) {
                        if (!en.getValue().isJsonNull()) {
                            equipped.put(Slot.byId(en.getKey()), en.getValue().getAsString());
                        }
                    }
                } else if (e.isJsonPrimitive()) {      // version 1 configs stored a single head cosmetic
                    equipped.put(Slot.HEAD, e.getAsString());
                }
            }

            favorites.clear();
            if (json.has("favorites")) {
                for (JsonElement e : json.getAsJsonArray("favorites")) {
                    favorites.add(e.getAsString());
                }
            }

            custom.clear();
            if (json.has("custom")) {
                for (Map.Entry<String, JsonElement> en : json.getAsJsonObject("custom").entrySet()) {
                    JsonObject o = en.getValue().getAsJsonObject();
                    Custom c = new Custom();
                    if (o.has("scale")) {
                        c.scale = Math.max(MIN_SCALE, Math.min(MAX_SCALE, o.get("scale").getAsFloat()));
                    }
                    if (o.has("height_offset")) {
                        c.yOffset = Math.max(-MAX_OFFSET, Math.min(MAX_OFFSET, o.get("height_offset").getAsFloat()));
                    }
                    if (o.has("animated")) {
                        c.animated = o.get("animated").getAsBoolean();
                    }
                    custom.put(en.getKey(), c);
                }
            }

            if (json.has("visible")) {
                visible = json.get("visible").getAsBoolean();
            }
            if (json.has("animations")) {
                animations = json.get("animations").getAsBoolean();
            }
            if (json.has("sort")) {
                sort = Math.floorMod(json.get("sort").getAsInt(), SORT_MODES);
            }
            if (json.has("theme")) {
                theme = json.get("theme").getAsString();
            }
            if (json.has("base_theme")) {
                baseTheme = json.get("base_theme").getAsString();
            }
        } catch (Exception e) {
            EqsualCosmetics.LOGGER.warn("Could not read config, using defaults: {}", e.toString());
            equipped.clear();
        }
    }

    public static void save() {
        JsonObject json = new JsonObject();
        json.addProperty("version", 3);

        JsonObject eq = new JsonObject();
        for (Map.Entry<Slot, String> en : equipped.entrySet()) {
            eq.addProperty(en.getKey().id, en.getValue());
        }
        json.add("equipped", eq);

        JsonArray favs = new JsonArray();
        favorites.forEach(favs::add);
        json.add("favorites", favs);

        JsonObject cu = new JsonObject();
        for (Map.Entry<String, Custom> en : custom.entrySet()) {
            Custom c = en.getValue();
            if (c.isDefault()) {
                continue;
            }
            JsonObject o = new JsonObject();
            o.addProperty("scale", c.scale);
            o.addProperty("height_offset", c.yOffset);
            o.addProperty("animated", c.animated);
            cu.add(en.getKey(), o);
        }
        json.add("custom", cu);

        json.addProperty("visible", visible);
        json.addProperty("animations", animations);
        json.addProperty("sort", sort);
        json.addProperty("theme", theme);
        json.addProperty("base_theme", baseTheme);

        try {
            Files.createDirectories(file().getParent());
            try (Writer writer = Files.newBufferedWriter(file())) {
                GSON.toJson(json, writer);
            }
        } catch (IOException e) {
            EqsualCosmetics.LOGGER.warn("Could not save config: {}", e.toString());
        }
    }

    @Nullable
    public static String equippedKey(Slot slot) {
        return equipped.get(slot);
    }
}
