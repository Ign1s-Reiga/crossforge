package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.transfer.transaction.SnapshotJournal;

final class CrossForgeBlockEntity extends SavedBlockEntity {
    /**
     * どの面も同じ中身を指すので、1 つだけにする。面ごとに分けると、先に使った面を戻したあとに、
     * 別の面の途中の状態で上書きして、アイテムが増える。
     */
    final SnapshotJournal<Object> journal = new SnapshotJournal<>() {
        @Override
        protected Object createSnapshot() {
            return core.snapshot();
        }

        @Override
        protected void revertToSnapshot(Object snapshot) {
            core.restore(snapshot);
        }

        @Override
        protected void onRootCommit(Object original) {
            markChanged();
        }
    };

    CrossForgeBlockEntity(BlockEntityKind kind, BlockPos pos, BlockState state) {
        super(kind, pos, state);
    }

    @Override
    public void portsChanged() {
        invalidateCapabilities();
    }
}
