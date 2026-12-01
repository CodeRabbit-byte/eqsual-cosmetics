package com.eqsual.cosmetics.cosmetic;

import net.minecraft.client.model.Dilation;
import net.minecraft.client.model.ModelData;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.model.ModelPartBuilder;
import net.minecraft.client.model.ModelPartData;
import net.minecraft.client.model.ModelTransform;
import net.minecraft.client.model.TexturedModelData;

/** Turns a {@link CosmeticDefinition} into a vanilla {@link ModelPart} tree (model system). */
public final class CosmeticModelBuilder {
    private CosmeticModelBuilder() {
    }

    public static ModelPart build(CosmeticDefinition def) {
        ModelData data = new ModelData();
        ModelPartData root = data.getRoot();
        int i = 0;
        for (PartSpec p : def.parts()) {
            // cuboid offset is relative to the part's own pivot
            ModelPartBuilder box = ModelPartBuilder.create()
                    .uv(p.u(), p.v())
                    .cuboid(p.ox() - p.px(), p.oy() - p.py(), p.oz() - p.pz(),
                            p.w(), p.h(), p.d(), new Dilation(p.inflate()));
            root.addChild("p" + (i++) + "_" + p.name(), box,
                    ModelTransform.of(p.px(), p.py(), p.pz(),
                            (float) Math.toRadians(p.rx()),
                            (float) Math.toRadians(p.ry()),
                            (float) Math.toRadians(p.rz())));
        }
        return TexturedModelData.of(data, def.texWidth(), def.texHeight()).createModel();
    }
}
