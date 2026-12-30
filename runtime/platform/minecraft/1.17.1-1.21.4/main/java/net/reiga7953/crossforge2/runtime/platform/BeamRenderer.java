package net.reiga7953.crossforge2.runtime.platform;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.world.phys.AABB;

/** クライアント専用。ブロックが出す光線を描く。 */
final class BeamRenderer implements BlockEntityRenderer<CrossForgeBlockEntity> {
    @Override
    public void render(CrossForgeBlockEntity entity, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        BeamVertices.add(pose.last(), buffers.getBuffer(RenderType.lightning()), entity.core.beams());
    }

    /** ブロックが画面の外に出ても、光線は消さない。 */
    @Override
    public boolean shouldRenderOffScreen(CrossForgeBlockEntity entity) {
        return true;
    }

    /** NeoForge の 1.20.2 からが呼ぶ。Forge は、ブロックエンティティの同じ名前のメソッドを呼ぶ。 */
    public AABB getRenderBoundingBox(CrossForgeBlockEntity entity) {
        return entity.getRenderBoundingBox();
    }
}
