package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;

/** クライアント専用。{@link ScreenFactory} と同じ理由で、ブロックエンティティの種類ごとに別のオブジェクトを作る。 */
final class BeamRendererFactory implements BlockEntityRendererProvider<CrossForgeBlockEntity, SubmittedBeams.State> {
    @Override
    public BeamRenderer create(Context context) {
        return new BeamRenderer();
    }
}
