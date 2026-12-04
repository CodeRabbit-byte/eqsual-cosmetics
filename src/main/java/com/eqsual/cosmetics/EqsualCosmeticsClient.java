package com.eqsual.cosmetics;

import com.eqsual.cosmetics.cosmetic.CosmeticReloadListener;
import com.eqsual.cosmetics.input.Keybinds;
import com.eqsual.cosmetics.render.CosmeticRendering;
import com.eqsual.cosmetics.state.CosmeticConfig;
import net.fabricmc.api.ClientModInitializer;

/** Client entrypoint. The mod is purely client-side. */
public class EqsualCosmeticsClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        CosmeticConfig.load();               // first launch: nothing equipped, default settings
        CosmeticReloadListener.register();   // model + texture data (resource-pack friendly)
        CosmeticRendering.register();        // attaches cosmetics to the player model
        Keybinds.register();                 // configurable menu keybind
        EqsualCosmetics.LOGGER.info("{} initialised", EqsualCosmetics.MOD_NAME);
    }
}
