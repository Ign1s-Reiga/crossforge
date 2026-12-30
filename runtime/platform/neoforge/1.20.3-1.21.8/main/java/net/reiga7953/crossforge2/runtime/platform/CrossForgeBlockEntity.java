package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

final class CrossForgeBlockEntity extends SavedBlockEntity {
    CrossForgeBlockEntity(BlockEntityKind kind, BlockPos pos, BlockState state) {
        super(kind, pos, state);
    }

    @Override
    public void portsChanged() {
        invalidateCapabilities();
    }
}
