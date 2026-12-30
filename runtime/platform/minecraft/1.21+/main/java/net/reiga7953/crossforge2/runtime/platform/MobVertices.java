package net.reiga7953.crossforge2.runtime.platform;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.reiga7953.crossforge2.spi.MobFactory;
import net.reiga7953.crossforge2.spi.MobPose;

/** クライアント専用。生き物の頂点に、色、明るさ、ダメージの赤を足して渡す。 */
final class MobVertices {
    private MobVertices() {
    }

    static void add(PoseStack.Pose last, VertexConsumer out, MobFactory factory, MobPose pose, int light, int overlay) {
        factory.draw(pose, (x, y, z, u, v, nx, ny, nz) ->
                out.addVertex(last, x, y, z).setColor(-1).setUv(u, v).setOverlay(overlay).setLight(light).setNormal(last, nx, ny, nz));
    }
}
