package com.eqsual.cosmetics.state;

import com.eqsual.cosmetics.cosmetic.Cosmetic;
import com.eqsual.cosmetics.cosmetic.CosmeticRegistry;
import com.eqsual.cosmetics.cosmetic.Slot;
import org.jetbrains.annotations.Nullable;

import java.util.EnumMap;
import java.util.Map;

/**
 * What the local player has equipped in each slot, plus the temporary "try-on" preview used by the menu.
 * Every slot starts empty and each can be equipped or removed independently.
 *
 * <p>This is the single seam for future multiplayer sync: a networking layer would feed other
 * players' choices in here and the feature renderer would look them up by player.
 */
public final class CosmeticState {
    private static final Map<Slot, String> preview = new EnumMap<>(Slot.class);

    private CosmeticState() {
    }

    @Nullable
    public static String equippedKey(Slot slot) {
        return CosmeticConfig.equipped.get(slot);
    }

    public static boolean isEquipped(@Nullable String key) {
        if (key == null) {
            return false;
        }
        Cosmetic c = CosmeticRegistry.get(key);
        return c != null && key.equals(CosmeticConfig.equipped.get(c.slot()));
    }

    public static int equippedCount() {
        int n = 0;
        for (Slot s : Slot.values()) {
            if (CosmeticRegistry.get(CosmeticConfig.equipped.get(s)) != null) {
                n++;
            }
        }
        return n;
    }

    public static void equip(String key) {
        Cosmetic c = CosmeticRegistry.get(key);
        if (c == null) {
            return;
        }
        CosmeticConfig.equipped.put(c.slot(), key);
        CosmeticConfig.save();
    }

    public static void unequip(Slot slot) {
        CosmeticConfig.equipped.remove(slot);
        CosmeticConfig.save();
    }

    public static void unequipAll() {
        CosmeticConfig.equipped.clear();
        CosmeticConfig.save();
    }

    /** Menu try-on: shows one cosmetic in its slot without equipping it. Pass null to clear. */
    public static void setPreview(@Nullable String key) {
        preview.clear();
        Cosmetic c = CosmeticRegistry.get(key);
        if (c != null) {
            preview.put(c.slot(), key);
        }
    }

    /** The cosmetic to draw in a slot on the local player right now (try-on first, then equipped if shown). */
    @Nullable
    public static Cosmetic localCosmetic(Slot slot) {
        String over = preview.get(slot);
        if (over != null) {
            return CosmeticRegistry.get(over);
        }
        return CosmeticConfig.visible ? CosmeticRegistry.get(CosmeticConfig.equipped.get(slot)) : null;
    }
}
