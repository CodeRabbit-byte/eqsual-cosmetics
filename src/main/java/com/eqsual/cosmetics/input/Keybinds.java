package com.eqsual.cosmetics.input;

import com.eqsual.cosmetics.EqsualCosmetics;
import com.eqsual.cosmetics.gui.CosmeticMenuScreen;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import org.lwjgl.glfw.GLFW;

/** The menu keybind. Default K, rebindable in Options > Controls > Key Binds. */
public final class Keybinds {
    public static KeyBinding openMenu;

    private Keybinds() {
    }

    public static void register() {
        KeyBinding.Category category = KeyBinding.Category.create(EqsualCosmetics.id("main"));
        openMenu = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.eqsual_cosmetics.open_menu", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_K, category));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (openMenu.wasPressed()) {
                if (client.player != null && client.currentScreen == null) {
                    client.setScreen(new CosmeticMenuScreen());
                }
            }
        });
    }
}
