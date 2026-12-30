package net.reiga7953.crossforge2.runtime.platform;

import com.mojang.blaze3d.matrix.MatrixStack;
import com.mojang.blaze3d.vertex.IVertexBuilder;
import net.minecraft.client.renderer.IRenderTypeBuffer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.tileentity.TileEntityRenderer;
import net.minecraft.client.renderer.tileentity.TileEntityRendererDispatcher;
import net.minecraft.util.math.vector.Matrix4f;
import net.reiga7953.crossforge2.spi.BeamQuads;

/** クライアント専用。ブロックが出す光線を描く。 */
final class BeamRenderer extends TileEntityRenderer<CrossForgeBlockEntity> {
    BeamRenderer(TileEntityRendererDispatcher dispatcher) {
        super(dispatcher);
    }

    @Override
    public void render(CrossForgeBlockEntity entity, float partialTick, MatrixStack pose, IRenderTypeBuffer buffers, int light, int overlay) {
        Matrix4f last = pose.last().pose();
        IVertexBuilder out = buffers.getBuffer(RenderType.lightning());
        for (BeamQuads beam : entity.core.beams()) {
            float[] xyz = beam.xyz();
            for (int i = 0; i < xyz.length; i += 3) {
                out.vertex(last, xyz[i], xyz[i + 1], xyz[i + 2]).color(beam.rgb() >> 16 & 255, beam.rgb() >> 8 & 255, beam.rgb() & 255, 255).endVertex();
            }
        }
    }

    /** ブロックが画面の外に出ても、光線は消さない。 */
    @Override
    public boolean shouldRenderOffScreen(CrossForgeBlockEntity entity) {
        return true;
    }
}
