package net.reiga7953.crossforge2.runtime.platform;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.reiga7953.crossforge2.spi.MobFactory;

/** クライアント専用。1.21.9 からは、その場で描かず、後で描くものを渡す。 */
final class CrossForgeMobRenderer extends StatedMobRenderer {
    CrossForgeMobRenderer(EntityRendererProvider.Context context, MobFactory factory) {
        super(context, factory);
    }

    @Override
    public void render(State state, PoseStack stack, MultiBufferSource buffers, int light) {
        if (!state.isInvisible) {
            stack.pushPose();
            stack.scale(state.scale, state.scale, state.scale);
            vertices(state, light).accept(stack.last(), buffers.getBuffer(RenderType.entityCutoutNoCull(Locations.of(state.texture))));
            stack.popPose();
        }
        super.render(state, stack, buffers, light);
    }
}
