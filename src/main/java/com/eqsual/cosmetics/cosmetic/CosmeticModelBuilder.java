package com.eqsual.cosmetics.cosmetic;

import net.minecraft.client.model.Dilation;
import net.minecraft.client.model.ModelData;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.model.ModelPartBuilder;
import net.minecraft.client.model.ModelPartData;
import net.minecraft.client.model.ModelTransform;
import net.minecraft.client.model.TexturedModelData;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Turns a {@link CosmeticDefinition} into a vanilla {@link ModelPart} tree (model system). */
public final class CosmeticModelBuilder {
    private CosmeticModelBuilder() {
    }

    public static Cosmetic build(CosmeticDefinition def) {
        ModelData data = new ModelData();
        ModelPartData rootData = data.getRoot();

        Map<String, ModelPartData> dataByName = new HashMap<>();
        Map<String, String> childNames = new HashMap<>();
        Map<String, PartSpec> specs = new HashMap<>();

        int i = 0;
        for (PartSpec p : def.parts()) {
            String childName = "p" + (i++) + "_" + p.name();
            childNames.put(p.name(), childName);
            specs.put(p.name(), p);

            ModelPartData parent = rootData;
            boolean hasParent = p.parent() != null;
            if (hasParent) {
                parent = dataByName.get(p.parent());
                if (parent == null) {
                    throw new IllegalArgumentException("part '" + p.name() + "' references unknown parent '" + p.parent() + "'");
                }
            }

            ModelPartBuilder box = ModelPartBuilder.create();
            if (!p.empty()) {
                // root parts: origin is absolute, so offset it from the pivot. Child parts: already relative.
                float cx = hasParent ? p.ox() : p.ox() - p.px();
                float cy = hasParent ? p.oy() : p.oy() - p.py();
                float cz = hasParent ? p.oz() : p.oz() - p.pz();
                box.uv(p.u(), p.v()).cuboid(cx, cy, cz, p.w(), p.h(), p.d(), new Dilation(p.inflate()));
            }
            ModelPartData created = parent.addChild(childName, box,
                    ModelTransform.of(p.px(), p.py(), p.pz(),
                            (float) Math.toRadians(p.rx()), (float) Math.toRadians(p.ry()), (float) Math.toRadians(p.rz())));
            dataByName.put(p.name(), created);
        }

        ModelPart root = TexturedModelData.of(data, def.texWidth(), def.texHeight()).createModel();

        List<Cosmetic.AnimPart> anims = new ArrayList<>();
        for (PartSpec p : def.parts()) {
            if (p.anim() == null) {
                continue;
            }
            // walk the chain root -> ... -> part to find the live ModelPart
            List<String> chain = new ArrayList<>();
            for (PartSpec cur = p; cur != null; cur = cur.parent() == null ? null : specs.get(cur.parent())) {
                chain.add(0, childNames.get(cur.name()));
            }
            ModelPart part = root;
            for (String n : chain) {
                part = part.getChild(n);
            }
            anims.add(new Cosmetic.AnimPart(part, p.anim(), p.px(), p.py(), p.pz(),
                    (float) Math.toRadians(p.rx()), (float) Math.toRadians(p.ry()), (float) Math.toRadians(p.rz())));
        }
        return new Cosmetic(def, root, List.copyOf(anims));
    }
}
