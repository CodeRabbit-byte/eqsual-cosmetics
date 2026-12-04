package com.eqsual.cosmetics.render;

import com.eqsual.cosmetics.cosmetic.Cosmetic;
import com.eqsual.cosmetics.cosmetic.CosmeticAnimator;
import com.eqsual.cosmetics.cosmetic.Slot;
import com.eqsual.cosmetics.state.CosmeticConfig;
import com.eqsual.cosmetics.state.CosmeticState;
import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.entity.feature.FeatureRenderer;
import net.minecraft.client.render.entity.feature.FeatureRendererContext;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.client.render.entity.state.PlayerEntityRenderState;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.RotationAxis;

/**
 * Draws every equipped cosmetic on the local player. Head items attach to the head part; back, cape and
 * shoulder items attach to the body part (so they follow sneaking and leaning); floating items are
 * anchored to the player model itself. Cosmetics are independent of the player's skin.
 */
public class CosmeticFeatureRenderer extends FeatureRenderer<PlayerEntityRenderState, PlayerEntityModel> {

    public CosmeticFeatureRenderer(FeatureRendererContext<PlayerEntityRenderState, PlayerEntityModel> context) {
        super(context);
    }

    @Override
    public void render(MatrixStack matrices, OrderedRenderCommandQueue queue, int light,
                       PlayerEntityRenderState state, float limbAngle, float limbDistance) {
        if (state.invisible || !LocalPlayerResolver.isLocal(state)) {
            return;
        }
        for (Slot slot : Slot.values()) {
            Cosmetic cosmetic = CosmeticState.localCosmetic(slot);
            if (cosmetic != null) {
                renderOne(matrices, queue, light, cosmetic, limbAngle, limbDistance);
            }
        }
    }

    private void renderOne(MatrixStack matrices, OrderedRenderCommandQueue queue, int light,
                           Cosmetic cosmetic, float limbAngle, float limbDistance) {
        Slot slot = cosmetic.slot();
        CosmeticConfig.Custom custom = CosmeticConfig.peek(cosmetic.key());
        boolean animated = CosmeticConfig.animations && custom.animated;

        CosmeticAnimator.apply(cosmetic, animated, limbDistance);

        matrices.push();
        switch (slot) {
            case HEAD -> this.getContextModel().head.applyTransform(matrices);
            case FLOATING -> {
            }
            default -> this.getContextModel().body.applyTransform(matrices);
        }

        // per-cosmetic customization: height offset, then size scaled around the slot's centre point
        matrices.translate(0.0f, -custom.yOffset / 16.0f, 0.0f);
        if (custom.scale != 1.0f) {
            matrices.translate(slot.cx, slot.cy, slot.cz);
            matrices.scale(custom.scale, custom.scale, custom.scale);
            matrices.translate(-slot.cx, -slot.cy, -slot.cz);
        }

        switch (cosmetic.definition().motion()) {
            case "cape" -> {
                // hangs from the shoulders and swings with walking speed
                double t = CosmeticAnimator.clock();
                float pitch = 5.0f + (animated ? limbDistance * 38.0f + 1.8f * (float) Math.sin(t * 0.09) : 0.0f);
                float roll = animated ? 2.0f * (float) Math.sin(t * 0.065) : 0.0f;
                matrices.translate(0.0f, 0.0f, 0.15f);
                matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(pitch));
                matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(roll));
                matrices.translate(0.0f, 0.0f, -0.15f);
            }
            case "bounce" -> {
                if (animated) {
                    matrices.translate(0.0f, (float) Math.sin(limbAngle * 1.3f) * limbDistance * 0.04f, 0.0f);
                }
            }
            default -> {
            }
        }

        RenderLayer layer = RenderLayers.entityCutoutNoCull(cosmetic.definition().texture());
        int lightCoords = cosmetic.definition().fullbright() ? LightmapTextureManager.MAX_LIGHT_COORDINATE : light;
        queue.submitModelPart(cosmetic.model(), matrices, layer, lightCoords, OverlayTexture.DEFAULT_UV, null);
        matrices.pop();
    }
}
