package net.reiga7953.crossforge2.tck.platform;

import net.minecraft.block.BlockState;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockReader;

/** 体が埋まると息ができないブロックか。1.15 からは、同じ名前のものがクライアントにしか無い。 */
final class TckSuffocation {
    private TckSuffocation() {
    }

    static boolean at(BlockState state, IBlockReader level, BlockPos pos) {
        return state.causesSuffocation(level, pos);
    }
}
