package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BucketPickup;
import net.minecraft.world.level.block.state.BlockState;

/** 引数の数が 1.20.2 で変わったもの。 */
final class BlockRules {
    private BlockRules() {
    }

    static ItemStack pickUp(BucketPickup block, Level level, BlockPos pos, BlockState state) {
        return block.pickupBlock(null, level, pos, state);
    }
}
