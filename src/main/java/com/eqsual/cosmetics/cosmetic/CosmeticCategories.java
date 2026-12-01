package com.eqsual.cosmetics.cosmetic;

import net.minecraft.client.resource.language.I18n;
import net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/** Category filter handling. Unknown categories from resource packs show up automatically. */
public final class CosmeticCategories {
    public static final String ALL = "all";
    public static final String OG = "og";

    private static final List<String> PREFERRED_ORDER =
            List.of("crowns", "hats", "seasonal", "animal", "fantasy", "masks");

    private CosmeticCategories() {
    }

    /** Filter ids in display order: All, OG 16, then every category that has cosmetics. */
    public static List<String> filters() {
        Set<String> present = new LinkedHashSet<>();
        for (Cosmetic c : CosmeticRegistry.all()) {
            present.add(c.definition().category());
        }
        List<String> out = new ArrayList<>();
        out.add(ALL);
        out.add(OG);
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
}
