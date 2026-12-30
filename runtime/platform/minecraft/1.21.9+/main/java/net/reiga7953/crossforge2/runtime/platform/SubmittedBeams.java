package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.reiga7953.crossforge2.spi.BeamQuads;

import java.util.List;

/** クライアント専用。{@link BeamRenderer} のうち、描く前に写しを取る所。 */
abstract class SubmittedBeams implements BlockEntityRenderer<CrossForgeBlockEntity, SubmittedBeams.State> {
    static final class State extends BlockEntityRenderState {
        List<BeamQuads> beams = List.of();
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(CrossForgeBlockEntity entity, State state, float partialTick, Vec3 camera, ModelFeatureRenderer.CrumblingOverlay breaking) {
        BlockEntityRenderer.super.extractRenderState(entity, state, partialTick, camera, breaking);
        state.beams = entity.core.beams();
    }

    /** ブロックが画面の外に出ても、光線は消さない。 */
    @Override
    public boolean shouldRenderOffScreen() {
        return true;
    }

    /** NeoForge の 1.20.2 からが呼ぶ。Forge は、ブロックエンティティの同じ名前のメソッドを呼ぶ。 */
    public AABB getRenderBoundingBox(CrossForgeBlockEntity entity) {
        return entity.getRenderBoundingBox();
    }
}
