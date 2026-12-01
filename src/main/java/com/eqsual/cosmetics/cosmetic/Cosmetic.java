package com.eqsual.cosmetics.cosmetic;

import net.minecraft.client.model.ModelPart;

/** A loaded cosmetic: its definition plus the ready-to-render model. */
public record Cosmetic(CosmeticDefinition definition, ModelPart model) {
    public String key() {
        return definition.key();
    }

    public String name() {
        return definition.name();
    }
}
