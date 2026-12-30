package net.reiga7953.crossforge2.runtime.platform;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.reiga7953.crossforge2.spi.BeamQuads;

import java.util.List;

/** クライアント専用。ブロックが出す光線を描く。26.1 で、CameraRenderState のパッケージが変わった。 */
final class BeamRenderer extends SubmittedBeams {
    @Override
    public void submit(State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        List<BeamQuads> beams = state.beams;
        collector.submitCustomGeometry(pose, RenderTypes.lightning(), (last, out) -> BeamVertices.add(last, out, beams));
    }
}
