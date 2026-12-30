package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.BonemealSource;
import net.minecraft.world.level.block.state.BlockState;

final class Bonemeal {
    private Bonemeal() {
    }

    /** 骨粉のアイテムと同じ順に調べて使う。育つかは運にもよる。 */
    static boolean use(BonemealableBlock block, ServerLevel level, BlockPos pos, BlockState state) {
        if (!block.isValidBonemealTarget(level, pos, state, BonemealSource.INTERACTION) || !block.isBonemealSuccess(level, level.getRandom(), pos, state, BonemealSource.INTERACTION)) {
            return false;
        }
        block.performBonemeal(level, level.getRandom(), pos, state, BonemealSource.INTERACTION);
        return true;
    }
}
