package net.reiga7953.crossforge2.runtime.platform;

import com.mojang.blaze3d.platform.GlStateManager;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.tileentity.TileEntityRenderer;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.tileentity.TileEntityType;
import net.reiga7953.crossforge2.spi.BeamQuads;

import java.util.List;
import java.util.Set;

/** クライアント専用。ブロックが出す光線を描く。ブロックエンティティのクラスは 1 つなので、すべての種類で呼ばれる。描き方は、バニラの雷と同じ。 */
final class BeamRenderer extends TileEntityRenderer<CrossForgeBlockEntity> {
    /** LWJGL は、前提MODのコンパイルのクラスパスに無い。値は {@code GL11.GL_QUADS}。 */
    private static final int GL_QUADS = 7;

    /** 光線を出す種類。 */
    private final Set<TileEntityType<?>> types;

    BeamRenderer(Set<TileEntityType<?>> types) {
        this.types = types;
    }

    @Override
    public void func_199341_a(CrossForgeBlockEntity entity, double x, double y, double z, float partialTicks, int destroyStage) {
        List<BeamQuads> beams = entity.core.beams();
        if (beams.isEmpty()) {
            return;
        }
        func_190053_a(true);
        GlStateManager.disableTexture();
        GlStateManager.disableLighting();
        GlStateManager.enableBlend();
        GlStateManager.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE);
        Tessellator tessellator = Tessellator.getInstance();
        BufferBuilder out = tessellator.getBuffer();
        out.begin(GL_QUADS, DefaultVertexFormats.POSITION_COLOR);
        for (BeamQuads beam : beams) {
            float[] xyz = beam.xyz();
            for (int i = 0; i < xyz.length; i += 3) {
                out.func_181662_b(x + xyz[i], y + xyz[i + 1], z + xyz[i + 2]).func_181669_b(beam.rgb() >> 16 & 255, beam.rgb() >> 8 & 255, beam.rgb() & 255, 255).endVertex();
            }
        }
        tessellator.draw();
        GlStateManager.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA);
        GlStateManager.disableBlend();
        GlStateManager.enableLighting();
        GlStateManager.enableTexture();
        func_190053_a(false);
    }

    /** ブロックが画面の外に出ても、光線は消さない。 */
    @Override
    public boolean isGlobalRenderer(CrossForgeBlockEntity entity) {
        return types.contains(entity.getType());
    }
}
