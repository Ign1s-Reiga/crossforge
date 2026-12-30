package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.redstone.Orientation;
import net.reiga7953.crossforge2.api.Id;
import net.reiga7953.crossforge2.api.registry.BlockDef;

final class CrossForgeEntityBlock extends PlatformEntityBlock {
    CrossForgeEntityBlock(Id id, BlockBehaviour.Properties properties, BlockDef def, BlockEntityKind kind) {
        super(id, properties, def, kind);
    }

    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block neighbor, Orientation orientation, boolean moved) {
        super.neighborChanged(state, level, pos, neighbor, orientation, moved);
        if (level.getBlockEntity(pos) instanceof PlatformBlockEntity be) {
            be.core.neighborChanged();
        }
    }

    /** 状態が変わっただけでも呼ばれるので、別のブロックに替わったときだけ落とす。 */
    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moved) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof PlatformBlockEntity be) {
            be.dropContents();
        }
        super.onRemove(state, level, pos, newState, moved);
    }
}
