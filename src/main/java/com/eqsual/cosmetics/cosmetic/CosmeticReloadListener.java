package com.eqsual.cosmetics.cosmetic;

import com.eqsual.cosmetics.EqsualCosmetics;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.fabricmc.fabric.api.resource.ResourceManagerHelper;
import net.fabricmc.fabric.api.resource.SimpleSynchronousResourceReloadListener;
import net.minecraft.resource.Resource;
import net.minecraft.resource.ResourceManager;
import net.minecraft.resource.ResourceType;
import net.minecraft.util.Identifier;

import java.io.BufferedReader;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Loads every {@code assets/<namespace>/cosmetics/*.json}. Because this runs on resource reload,
 * new cosmetics can be added by the mod, or by any resource pack, without touching code.
 */
public final class CosmeticReloadListener implements SimpleSynchronousResourceReloadListener {
    private static final String FOLDER = "cosmetics";

    public static void register() {
        ResourceManagerHelper.get(ResourceType.CLIENT_RESOURCES).registerReloadListener(new CosmeticReloadListener());
    }

    @Override
    public Identifier getFabricId() {
        return EqsualCosmetics.id("cosmetics");
    }

    @Override
    public void reload(ResourceManager manager) {
        Map<Identifier, Resource> files = manager.findResources(FOLDER, id -> id.getPath().endsWith(".json"));
        List<Cosmetic> loaded = new ArrayList<>();
        for (Map.Entry<Identifier, Resource> entry : files.entrySet()) {
            Identifier file = entry.getKey();
            String path = file.getPath();
            String name = path.substring(FOLDER.length() + 1, path.length() - ".json".length());
            Identifier id = Identifier.of(file.getNamespace(), name);
            try (BufferedReader reader = entry.getValue().getReader()) {
                JsonObject json = JsonParser.parseReader(reader).getAsJsonObject();
                CosmeticDefinition def = CosmeticDefinition.fromJson(id, json);
                loaded.add(new Cosmetic(def, CosmeticModelBuilder.build(def)));
            } catch (Exception e) {
                EqsualCosmetics.LOGGER.error("Skipping cosmetic {}: {}", file, e.toString());
            }
        }
        CosmeticRegistry.replace(loaded);
        EqsualCosmetics.LOGGER.info("Loaded {} cosmetics", loaded.size());
    }
}
