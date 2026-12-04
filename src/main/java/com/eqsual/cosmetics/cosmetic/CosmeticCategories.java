package com.eqsual.cosmetics.cosmetic;

import com.eqsual.cosmetics.state.CosmeticConfig;
import net.minecraft.client.resource.language.I18n;
import net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/** Category filters. Unknown categories (from resource packs) show up automatically. */
public final class CosmeticCategories {
    public static final String ALL = "all";
    public static final String OG = "og";

    private static final List<String> PREFERRED_ORDER = List.of(
            "crowns", "hats", "accessories", "animal", "masks", "wings", "backpacks", "pets", "cats", "dogs",
            "animals", "cute", "magic", "nature", "spooky", "seasonal", "fantasy");

    private CosmeticCategories() {
    }

    /** Filters for a page: All, OG 16 (if any OG cosmetic is in scope), then each category in scope. */
    public static List<String> filtersFor(List<Cosmetic> scope) {
        Set<String> present = new LinkedHashSet<>();
        boolean og = false;
        for (Cosmetic c : scope) {
            present.add(c.definition().category());
            og |= c.definition().og();
        }
        List<String> out = new ArrayList<>();
        out.add(ALL);
        if (og) {
            out.add(OG);
        }
        for (String id : PREFERRED_ORDER) {
            if (present.remove(id)) {
                out.add(id);
            }
        }
        out.addAll(present);
        return out;
    }

    public static Text label(String filter) {
        String key = "eqsual_cosmetics.filter." + filter;
        if (I18n.hasTranslation(key)) {
            return Text.translatable(key);
        }
        String pretty = filter.isEmpty() ? filter
                : filter.substring(0, 1).toUpperCase(Locale.ROOT) + filter.substring(1);
        return Text.literal(pretty);
    }

    public static boolean matches(Cosmetic c, String filter) {
        return switch (filter) {
            case ALL -> true;
            case OG -> c.definition().og();
            default -> c.definition().category().equals(filter);
        };
    }

    public static boolean isFavorite(Cosmetic c) {
        return CosmeticConfig.isFavorite(c.key());
    }
}
