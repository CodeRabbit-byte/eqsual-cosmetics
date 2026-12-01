package com.eqsual.cosmetics.render;

import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityFeatureRendererRegistrationCallback;
import net.minecraft.client.render.entity.PlayerEntityRenderer;
import net.minecraft.client.render.entity.feature.FeatureRendererContext;

/** Registers the cosmetic feature renderer on the player renderer (rendering system). */
public final class CosmeticRendering {
    private CosmeticRendering() {
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    public static void register() {
        LivingEntityFeatureRendererRegistrationCallback.EVENT.register((entityType, entityRenderer, helper, context) -> {
            if (entityRenderer instanceof PlayerEntityRenderer playerRenderer) {
                helper.register(new CosmeticFeatureRenderer((FeatureRendererContext) playerRenderer));
            }
        });
    }
}
