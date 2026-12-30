package net.reiga7953.crossforge2.runtime.platform;

import com.mojang.blaze3d.platform.GlStateManager;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererManager;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.client.registry.RenderingRegistry;

import java.util.Collection;

/** クライアント専用。影、火、名札は、親と、それを呼ぶ側が描く。この版の登録は、種類ではなくクラスごとなので、すべての種類をこの 1 つが描く。 */
final class CrossForgeMobRenderer extends EntityRenderer<CrossForgeMob> {
    /** LWJGL は、前提MODのコンパイルのクラスパスに無い。値は {@code GL11} の同じ名前のもの。 */
    private static final int GL_QUADS = 7;
    private static final int GL_EQUAL = 0x202;
    private static final int GL_LEQUAL = 0x203;

    private CrossForgeMobRenderer(EntityRendererManager manager) {
        super(manager);
    }

    static void register(Collection<MobKind> kinds) {
        if (!kinds.isEmpty()) {
            RenderingRegistry.registerEntityRenderingHandler(CrossForgeMob.class, CrossForgeMobRenderer::new);
        }
    }

    @Override
    public void func_76986_a(CrossForgeMob mob, double x, double y, double z, float yaw, float partialTicks) {
        // 影は、このあとに描かれる
        shadowSize = mob.factory().shadow() * mob.stageScale();
        if (!mob.isInvisible()) {
            func_180548_c(mob);
            GlStateManager.pushMatrix();
            GlStateManager.translated(x, y, z);
            GlStateManager.disableCull();
            GlStateManager.enableAlphaTest();
            if (field_188301_f) {
                GlStateManager.enableColorMaterial();
                GlStateManager.setupSolidRenderingTextureCombine(func_188298_c(mob));
            }
            draw(mob, partialTicks, 255, 255);
            if (field_188301_f) {
                GlStateManager.tearDownSolidRenderingTextureCombine();
                GlStateManager.disableColorMaterial();
            } else if (mob.hurtTime > 0 || mob.deathTime > 0) {
                drawRed(mob, partialTicks);
            }
            GlStateManager.color4f(1, 1, 1, 1);
            GlStateManager.enableCull();
            GlStateManager.popMatrix();
        }
        super.func_76986_a(mob, x, y, z, yaw, partialTicks);
    }

    private static void draw(CrossForgeMob mob, float partialTicks, int rest, int alpha) {
        Tessellator tessellator = Tessellator.getInstance();
        BufferBuilder out = tessellator.getBuffer();
        out.begin(GL_QUADS, DefaultVertexFormats.POSITION_TEX_COLOR_NORMAL);
        mob.factory().draw(mob.pose(partialTicks), (px, py, pz, u, v, nx, ny, nz) ->
                out.func_181662_b(px, py, pz).func_187315_a(u, v).func_181669_b(255, rest, rest, alpha).func_181663_c(nx, ny, nz).endVertex());
        tessellator.draw();
    }

    /** ダメージの赤。いま描いた所だけに、バニラと同じ 3 割の赤を重ねる。色を掛けるだけでは、暗い体が赤くならない。 */
    private static void drawRed(CrossForgeMob mob, float partialTicks) {
        GlStateManager.disableTexture();
        GlStateManager.disableLighting();
        GlStateManager.enableBlend();
        GlStateManager.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA);
        GlStateManager.depthFunc(GL_EQUAL);
        GlStateManager.depthMask(false);
        draw(mob, partialTicks, 0, 77);
        GlStateManager.depthMask(true);
        GlStateManager.depthFunc(GL_LEQUAL);
        GlStateManager.disableBlend();
        GlStateManager.enableLighting();
        GlStateManager.enableTexture();
    }

    @Override
    protected ResourceLocation getEntityTexture(CrossForgeMob mob) {
        return Locations.of(mob.factory().texture(mob.synced()));
    }
}
