package net.reiga7953.crossforge2.runtime.platform;

import com.mojang.blaze3d.matrix.MatrixStack;
import com.mojang.blaze3d.vertex.IVertexBuilder;
import net.minecraft.client.renderer.IRenderTypeBuffer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererManager;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.client.registry.RenderingRegistry;
import net.reiga7953.crossforge2.spi.MobFactory;

import java.util.Collection;

/** クライアント専用。影、火、名札は、親と、それを呼ぶ側が描く。 */
final class CrossForgeMobRenderer extends EntityRenderer<CrossForgeMob> {
    private CrossForgeMobRenderer(EntityRendererManager manager, MobFactory factory) {
        super(manager);
        shadowSize = factory.shadow();
    }

    static void register(Collection<MobKind> kinds) {
        kinds.forEach(kind -> RenderingRegistry.registerEntityRenderingHandler(kind.type, manager -> new CrossForgeMobRenderer(manager, kind.factory)));
    }

    @Override
    public void render(CrossForgeMob mob, float yaw, float partialTicks, MatrixStack stack, IRenderTypeBuffer buffers, int light) {
        // 影は、このあとに描かれる
        shadowSize = mob.factory().shadow() * mob.stageScale();
        if (!mob.isInvisible()) {
            MatrixStack.Entry last = stack.getLast();
            IVertexBuilder out = buffers.getBuffer(RenderType.getEntityCutoutNoCull(getEntityTexture(mob)));
            int overlay = OverlayTexture.getPackedUV(0, OverlayTexture.getV(mob.hurtTime > 0 || mob.deathTime > 0));
            mob.factory().draw(mob.pose(partialTicks), (x, y, z, u, v, nx, ny, nz) ->
                    out.pos(last.getMatrix(), x, y, z).color(255, 255, 255, 255).tex(u, v).overlay(overlay).lightmap(light).normal(last.getNormal(), nx, ny, nz).endVertex());
        }
        super.render(mob, yaw, partialTicks, stack, buffers, light);
    }

    @Override
    public ResourceLocation getEntityTexture(CrossForgeMob mob) {
        return Locations.of(mob.factory().texture(mob.synced()));
    }
}
