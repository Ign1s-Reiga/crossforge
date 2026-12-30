package net.reiga7953.crossforge2.runtime.platform;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.reiga7953.crossforge2.spi.BeamQuads;

import java.util.List;

/** クライアント専用。光線の頂点を渡す。1.21 で、頂点の渡し方が変わった。 */
final class BeamVertices {
    private BeamVertices() {
    }

    static void add(PoseStack.Pose pose, VertexConsumer out, List<BeamQuads> beams) {
        for (BeamQuads beam : beams) {
            float[] xyz = beam.xyz();
            for (int i = 0; i < xyz.length; i += 3) {
                out.vertex(pose.pose(), xyz[i], xyz[i + 1], xyz[i + 2]).color(beam.rgb() >> 16 & 255, beam.rgb() >> 8 & 255, beam.rgb() & 255, 255).endVertex();
            }
        }
    }
}
