package net.reiga7953.crossforge2.runtime.platform;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** クライアント専用。ブロックが出す光線を描く。 */
final class BeamRenderer implements BlockEntityRenderer<CrossForgeBlockEntity> {
    @Override
    public void render(CrossForgeBlockEntity entity, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay, Vec3 camera) {
        BeamVertices.add(pose.last(), buffers.getBuffer(RenderType.lightning()), entity.core.beams());
    }

    /** ブロックが画面の外に出ても、光線は消さない。1.21.5 が呼ぶ。1.21.6 からは次のメソッドなので、@Override を付けられない。 */
    public boolean shouldRenderOffScreen(CrossForgeBlockEntity entity) {
        return true;
    }

    /** 1.21.6 から 1.21.8 が呼ぶ。 */
    public boolean shouldRenderOffScreen() {
        return true;
    }

    /** NeoForge の 1.20.2 からが呼ぶ。Forge は、ブロックエンティティの同じ名前のメソッドを呼ぶ。 */
    public AABB getRenderBoundingBox(CrossForgeBlockEntity entity) {
        return entity.getRenderBoundingBox();
    }
}
