package com.eqsual.cosmetics.render;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.entity.state.PlayerEntityRenderState;

/**
 * Decides whether a render state belongs to the local player. Isolated here because it is one of
 * the spots most sensitive to Minecraft's render-state API; if {@code state.id} ever changes,
 * this is the only line to adjust.
 */
final class LocalPlayerResolver {
    private LocalPlayerResolver() {
    }

    static boolean isLocal(PlayerEntityRenderState state) {
        MinecraftClient client = MinecraftClient.getInstance();
        return client.player != null && state.id == client.player.getId();
    }
}
