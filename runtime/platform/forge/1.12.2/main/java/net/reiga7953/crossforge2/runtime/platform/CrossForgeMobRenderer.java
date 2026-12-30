package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.util.ResourceLocation;
import net.reiga7953.crossforge2.spi.MobFactory;
import org.lwjgl.opengl.GL11;

/** クライアント専用。影、火、名札は、親と、それを呼ぶ側が描く。 */
final class CrossForgeMobRenderer extends Render<CrossForgeMob> {
    CrossForgeMobRenderer(RenderManager manager, MobFactory factory) {
        super(manager);
        shadowSize = factory.shadow();
    }

    @Override
    public void doRender(CrossForgeMob mob, double x, double y, double z, float yaw, float partialTicks) {
        // 影は、このあとに描かれる
        shadowSize = mob.factory().shadow() * mob.stageScale();
        if (!mob.isInvisible()) {
            bindEntityTexture(mob);
            GlStateManager.pushMatrix();
            GlStateManager.translate(x, y, z);
            GlStateManager.disableCull();
            GlStateManager.enableAlpha();
            if (renderOutlines) {
                GlStateManager.enableColorMaterial();
                GlStateManager.enableOutlineMode(getTeamColor(mob));
            }
            draw(mob, partialTicks, 255, 255);
            if (renderOutlines) {
                GlStateManager.disableOutlineMode();
                GlStateManager.disableColorMaterial();
            } else if (mob.hurtTime > 0 || mob.deathTime > 0) {
                drawRed(mob, partialTicks);
            }
            GlStateManager.color(1, 1, 1, 1);
            GlStateManager.enableCull();
            GlStateManager.popMatrix();
        }
        super.doRender(mob, x, y, z, yaw, partialTicks);
    }

    private static void draw(CrossForgeMob mob, float partialTicks, int rest, int alpha) {
        Tessellator tessellator = Tessellator.getInstance();
        BufferBuilder out = tessellator.getBuffer();
        out.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_TEX_COLOR_NORMAL);
        mob.factory().draw(mob.pose(partialTicks), (px, py, pz, u, v, nx, ny, nz) ->
                out.pos(px, py, pz).tex(u, v).color(255, rest, rest, alpha).normal(nx, ny, nz).endVertex());
        tessellator.draw();
    }

    /** ダメージの赤。いま描いた所だけに、バニラと同じ 3 割の赤を重ねる。色を掛けるだけでは、暗い体が赤くならない。 */
    private static void drawRed(CrossForgeMob mob, float partialTicks) {
        GlStateManager.disableTexture2D();
        GlStateManager.disableLighting();
        GlStateManager.enableBlend();
        GlStateManager.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA);
        GlStateManager.depthFunc(GL11.GL_EQUAL);
        GlStateManager.depthMask(false);
        draw(mob, partialTicks, 0, 77);
        GlStateManager.depthMask(true);
        GlStateManager.depthFunc(GL11.GL_LEQUAL);
        GlStateManager.disableBlend();
        GlStateManager.enableLighting();
        GlStateManager.enableTexture2D();
    }

    @Override
    protected ResourceLocation getEntityTexture(CrossForgeMob mob) {
        return NativeValues.location(mob.factory().texture(mob.synced()));
    }
}
