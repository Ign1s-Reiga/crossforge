package net.reiga7953.crossforge2.runtime.platform;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.state.CameraRenderState;
import net.reiga7953.crossforge2.spi.MobFactory;

/** クライアント専用。1.21.11 で、RenderType の作り方が RenderTypes に移った。 */
final class CrossForgeMobRenderer extends StatedMobRenderer {
    CrossForgeMobRenderer(EntityRendererProvider.Context context, MobFactory factory) {
        super(context, factory);
    }

    @Override
    public void submit(State state, PoseStack stack, SubmitNodeCollector collector, CameraRenderState camera) {
        if (!state.isInvisible) {
            stack.pushPose();
            stack.scale(state.scale, state.scale, state.scale);
            collector.submitCustomGeometry(stack, RenderType.entityCutoutNoCull(Locations.of(state.texture)), vertices(state, state.lightCoords)::accept);
            stack.popPose();
        }
        super.submit(state, stack, collector, camera);
    }
}
