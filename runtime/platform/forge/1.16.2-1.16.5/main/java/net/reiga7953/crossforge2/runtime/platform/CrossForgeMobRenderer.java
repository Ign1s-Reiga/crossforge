package net.reiga7953.crossforge2.runtime.platform;

import com.mojang.blaze3d.matrix.MatrixStack;
import com.mojang.blaze3d.vertex.IVertexBuilder;
import net.minecraft.client.renderer.IRenderTypeBuffer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererManager;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.ResourceLocation;
import net.reiga7953.crossforge2.spi.MobFactory;

/** クライアント専用。影、火、名札は、親と、それを呼ぶ側が描く。 */
final class CrossForgeMobRenderer extends EntityRenderer<CrossForgeMob> {
    CrossForgeMobRenderer(EntityRendererManager manager, MobFactory factory) {
        super(manager);
        shadowRadius = factory.shadow();
    }

    @Override
    public void render(CrossForgeMob mob, float yaw, float partialTick, MatrixStack stack, IRenderTypeBuffer buffers, int light) {
        // 影は、このあとに描かれる
        shadowRadius = mob.factory().shadow() * mob.stageScale();
        if (!mob.isInvisible()) {
            MatrixStack.Entry last = stack.last();
            IVertexBuilder out = buffers.getBuffer(RenderType.entityCutoutNoCull(getTextureLocation(mob)));
            int overlay = OverlayTexture.pack(0, OverlayTexture.v(mob.hurtTime > 0 || mob.deathTime > 0));
            mob.factory().draw(mob.pose(partialTick), (x, y, z, u, v, nx, ny, nz) ->
                    out.vertex(last.pose(), x, y, z).color(255, 255, 255, 255).uv(u, v).overlayCoords(overlay).uv2(light).normal(last.normal(), nx, ny, nz).endVertex());
        }
        super.render(mob, yaw, partialTick, stack, buffers, light);
    }

    @Override
    public ResourceLocation getTextureLocation(CrossForgeMob mob) {
        return Locations.of(mob.factory().texture(mob.synced()));
    }
}
