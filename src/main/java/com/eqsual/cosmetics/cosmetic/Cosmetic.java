package com.eqsual.cosmetics.cosmetic;

import net.minecraft.client.model.ModelPart;

import java.util.List;

/** A loaded cosmetic: its definition, the ready-to-render model and the parts that animate. */
public record Cosmetic(CosmeticDefinition definition, ModelPart model, List<AnimPart> animParts) {

    /** An animated model part with the pose it was built with (rotations in radians). */
    public record AnimPart(ModelPart part, AnimSpec anim, float px, float py, float pz,
                           float rx, float ry, float rz) {
    }

    public String key() {
        return definition.key();
    }

    public String name() {
        return definition.name();
    }

    public Slot slot() {
        return definition.slot();
    }
}
