package com.eqsual.cosmetics.state;

import com.eqsual.cosmetics.cosmetic.Cosmetic;
import com.eqsual.cosmetics.cosmetic.CosmeticRegistry;
import org.jetbrains.annotations.Nullable;

/**
 * What the local player has equipped, plus the temporary "try-on" preview used by the menu.
 * Nothing is equipped until the player chooses something.
 *
 * <p>This is the single seam for future multiplayer sync: a networking layer would feed
 * other players' choices in here and {@link com.eqsual.cosmetics.render.CosmeticFeatureRenderer}
 * would look them up by player.
 */
public final class CosmeticState {
    @Nullable
    private static String equipped = null;
    @Nullable
    private static String previewOverride = null;

    private CosmeticState() {
    }

    public static void setEquippedFromConfig(@Nullable String key) {
        equipped = key;
    }

    @Nullable
    public static String equippedKey() {
        return equipped;
    }

    public static boolean isEquipped(@Nullable String key) {
        return key != null && key.equals(equipped);
    }

    public static void equip(String key) {
        if (CosmeticRegistry.get(key) == null) {
            return;
        }
        equipped = key;
        CosmeticConfig.save(equipped);
    }

    public static void unequip() {
        equipped = null;
        CosmeticConfig.save(null);
    }

    /** Menu try-on: shown on the player without equipping. Pass null to clear. */
    public static void setPreview(@Nullable String key) {
        previewOverride = key;
    }

    /** The cosmetic to draw on the local player right now (try-on first, then equipped). */
    @Nullable
    public static Cosmetic localCosmetic() {
        String key = previewOverride != null ? previewOverride : equipped;
        return CosmeticRegistry.get(key);
    }
}
