package com.eqsual.cosmetics.render;

import com.eqsual.cosmetics.cosmetic.Cosmetic;
import com.eqsual.cosmetics.state.CosmeticState;
import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.entity.feature.FeatureRenderer;
import net.minecraft.client.render.entity.feature.FeatureRendererContext;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.client.render.entity.state.PlayerEntityRenderState;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.util.math.MatrixStack;

/**
 * Draws the equipped cosmetic attached to the player's head. Because the transform comes from the
 * head model part, the cosmetic follows head rotation, sneaking and any pose automatically, and
 * it is independent of the player's skin.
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
        Cosmetic cosmetic = CosmeticState.localCosmetic();
        if (cosmetic == null) {
            return;
        }

        matrices.push();
        this.getContextModel().head.applyTransform(matrices);

        RenderLayer layer = RenderLayers.entityCutoutNoCull(cosmetic.definition().texture());
        int lightCoords = cosmetic.definition().fullbright() ? LightmapTextureManager.MAX_LIGHT_COORDINATE : light;
        queue.submitModelPart(cosmetic.model(), matrices, layer, lightCoords, OverlayTexture.DEFAULT_UV, null);

        matrices.pop();
    }
}
