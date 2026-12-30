package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.BucketPickup;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;

/** {@link PlatformWorld} の、液体と骨粉。読み込まれている場所だけで呼ぶ。 */
final class WorldActions {
    private WorldActions() {
    }

    /** 置き換えてよいか、水を含められるかは、バニラのバケツに任せる。バケツは、源のある場所と蒸発する次元でも成功を返すので、先に調べる。 */
    static boolean placeFluid(Level level, BlockPos pos, boolean lava) {
        FluidState now = level.getFluidState(pos);
        if (now.isSource() && now.getType() == (lava ? Fluids.LAVA : Fluids.WATER) || !lava && Evaporation.at(level, pos)) {
            return false;
        }
        return ((BucketItem) (lava ? Items.LAVA_BUCKET : Items.WATER_BUCKET)).emptyContents(null, level, pos, null);
    }

    static boolean removeFluid(Level level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (state.is(Blocks.WATER) || state.is(Blocks.LAVA)) {
            return level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL_IMMEDIATE);
        }
        Fluid fluid = state.getFluidState().getType();
        return (fluid == Fluids.WATER || fluid == Fluids.LAVA) && state.getBlock() instanceof BucketPickup block && !BlockRules.pickUp(block, level, pos, state).isEmpty();
    }

    static boolean grow(ServerLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        return state.getBlock() instanceof BonemealableBlock block && Bonemeal.use(block, level, pos, state);
    }
}
