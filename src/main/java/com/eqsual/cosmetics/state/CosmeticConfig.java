package com.eqsual.cosmetics.state;

import com.eqsual.cosmetics.EqsualCosmetics;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonNull;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.fabricmc.loader.api.FabricLoader;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;

/** Persists the equipped cosmetic in {@code config/eqsual_cosmetics.json}. Default: nothing equipped. */
public final class CosmeticConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().serializeNulls().create();

    private CosmeticConfig() {
    }

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("eqsual_cosmetics.json");
    }

    /** @return the saved equipped key, or null when nothing is equipped / no config exists yet. */
    @Nullable
    public static String load() {
        Path file = file();
        if (!Files.exists(file)) {
            return null;
        }
        try (Reader reader = Files.newBufferedReader(file)) {
            JsonObject json = JsonParser.parseReader(reader).getAsJsonObject();
            if (json.has("equipped") && !json.get("equipped").isJsonNull()) {
                return json.get("equipped").getAsString();
            }
        } catch (Exception e) {
            EqsualCosmetics.LOGGER.warn("Could not read config, starting with nothing equipped: {}", e.toString());
        }
        return null;
    }

    public static void save(@Nullable String equipped) {
        JsonObject json = new JsonObject();
        json.addProperty("version", 1);
        json.add("equipped", equipped == null ? JsonNull.INSTANCE : GSON.toJsonTree(equipped));
        try {
            Files.createDirectories(file().getParent());
            try (Writer writer = Files.newBufferedWriter(file())) {
                GSON.toJson(json, writer);
            }
        } catch (IOException e) {
            EqsualCosmetics.LOGGER.warn("Could not save config: {}", e.toString());
        }
    }
}
