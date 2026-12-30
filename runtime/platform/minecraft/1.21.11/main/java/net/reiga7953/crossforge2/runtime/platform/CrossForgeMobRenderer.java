package net.reiga7953.crossforge2.runtime.platform;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.CameraRenderState;
import net.reiga7953.crossforge2.spi.MobFactory;

/** クライアント専用。26.1 で、CameraRenderState のパッケージが変わった。 */
final class CrossForgeMobRenderer extends StatedMobRenderer {
    CrossForgeMobRenderer(EntityRendererProvider.Context context, MobFactory factory) {
        super(context, factory);
    }

    @Override
    public void submit(State state, PoseStack stack, SubmitNodeCollector collector, CameraRenderState camera) {
        if (!state.isInvisible) {
            stack.pushPose();
            stack.scale(state.scale, state.scale, state.scale);
            collector.submitCustomGeometry(stack, RenderTypes.entityCutoutNoCull(Locations.of(state.texture)), vertices(state, state.lightCoords)::accept);
            stack.popPose();
        }
        super.submit(state, stack, collector, camera);
    }
}
