package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.reiga7953.crossforge2.spi.BeamQuads;
import org.lwjgl.opengl.GL11;

import java.util.List;

/** クライアント専用。ブロックが出す光線を描く。この版のブロックエンティティはクラスが 1 つなので、すべての種類で呼ばれる。描き方は、バニラの雷と同じ。 */
final class BeamRenderer extends TileEntitySpecialRenderer<CrossForgeBlockEntity> {
    @Override
    public void render(CrossForgeBlockEntity entity, double x, double y, double z, float partialTicks, int destroyStage, float alpha) {
        List<BeamQuads> beams = entity.beams();
        if (beams.isEmpty()) {
            return;
        }
        setLightmapDisabled(true);
        GlStateManager.disableTexture2D();
        GlStateManager.disableLighting();
        GlStateManager.enableBlend();
        GlStateManager.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE);
        Tessellator tessellator = Tessellator.getInstance();
        BufferBuilder out = tessellator.getBuffer();
        out.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_COLOR);
        for (BeamQuads beam : beams) {
            float[] xyz = beam.xyz();
            for (int i = 0; i < xyz.length; i += 3) {
                out.pos(x + xyz[i], y + xyz[i + 1], z + xyz[i + 2]).color(beam.rgb() >> 16 & 255, beam.rgb() >> 8 & 255, beam.rgb() & 255, 255).endVertex();
            }
        }
        tessellator.draw();
        GlStateManager.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA);
        GlStateManager.disableBlend();
        GlStateManager.enableLighting();
        GlStateManager.enableTexture2D();
        setLightmapDisabled(false);
    }

    /** ブロックが画面の外に出ても、光線は消さない。 */
    @Override
    public boolean isGlobalRenderer(CrossForgeBlockEntity entity) {
        return entity.hasBeams();
    }
}
