package com.eqsual.cosmetics.cosmetic;

import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Holds every loaded cosmetic. Rebuilt on each resource reload. */
public final class CosmeticRegistry {
    private static volatile Map<String, Cosmetic> byKey = Map.of();
    private static volatile List<Cosmetic> sorted = List.of();

    private CosmeticRegistry() {
    }

    static void replace(List<Cosmetic> loaded) {
        List<Cosmetic> list = new ArrayList<>(loaded);
        list.sort(Comparator.comparingInt((Cosmetic c) -> c.definition().order())
                .thenComparing(Cosmetic::name));
        Map<String, Cosmetic> map = new LinkedHashMap<>();
        for (Cosmetic c : list) {
            map.put(c.key(), c);
        }
        byKey = map;
        sorted = List.copyOf(list);
    }

    public static List<Cosmetic> all() {
        return sorted;
    }

    public static List<Cosmetic> inSlot(Slot slot) {
        List<Cosmetic> out = new ArrayList<>();
        for (Cosmetic c : sorted) {
            if (c.slot() == slot) {
                out.add(c);
            }
        }
        return out;
    }

    @Nullable
    public static Cosmetic get(@Nullable String key) {
        return key == null ? null : byKey.get(key);
    }
}
