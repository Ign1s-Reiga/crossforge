package net.reiga7953.crossforge2.runtime.platform;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.reiga7953.crossforge2.spi.MobFactory;

/** クライアント専用。影、火、名札は、親と、それを呼ぶ側が描く。 */
final class CrossForgeMobRenderer extends EntityRenderer<CrossForgeMob> {
    CrossForgeMobRenderer(EntityRendererProvider.Context context, MobFactory factory) {
        super(context);
        shadowRadius = factory.shadow();
    }

    @Override
    public void render(CrossForgeMob mob, float yaw, float partialTick, PoseStack stack, MultiBufferSource buffers, int light) {
        // 影は、このあとに描かれる
        shadowRadius = mob.factory().shadow() * mob.stageScale();
        if (!mob.isInvisible()) {
            MobVertices.add(stack.last(), buffers.getBuffer(RenderType.entityCutoutNoCull(getTextureLocation(mob))), mob.factory(), mob.pose(partialTick), light,
                    OverlayTexture.pack(0, OverlayTexture.v(mob.hurtTime > 0 || mob.deathTime > 0)));
        }
        super.render(mob, yaw, partialTick, stack, buffers, light);
    }

    @Override
    public ResourceLocation getTextureLocation(CrossForgeMob mob) {
        return Locations.of(mob.factory().texture(mob.synced()));
    }
}
