package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.block.BlockFlowingFluid;
import net.minecraft.block.IBucketPickupHandler;
import net.minecraft.block.IGrowable;
import net.minecraft.fluid.Fluid;
import net.minecraft.init.Fluids;
import net.minecraft.init.Items;
import net.minecraft.item.ItemBucket;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.util.Constants;

/** {@link PlatformWorld} の、液体と骨粉。読み込まれている場所だけで呼ぶ。 */
final class WorldActions {
    private WorldActions() {
    }

    /** 置き換えてよいか、水を含められるかは、バニラのバケツに任せる。バケツは、源のある場所と蒸発する次元でも成功を返すので、先に調べる。 */
    static boolean placeFluid(World level, BlockPos pos, boolean lava) {
        if (level.getFluidState(pos).getFluid() == (lava ? Fluids.LAVA : Fluids.WATER) || !lava && level.dimension.doesWaterVaporize()) {
            return false;
        }
        return ((ItemBucket) (lava ? Items.LAVA_BUCKET : Items.WATER_BUCKET)).tryPlaceContainedLiquid(null, level, pos, null);
    }

    static boolean removeFluid(World level, BlockPos pos) {
        IBlockState state = level.getBlockState(pos);
        Fluid fluid = state.getFluidState().getFluid();
        if (fluid != Fluids.WATER && fluid != Fluids.FLOWING_WATER && fluid != Fluids.LAVA && fluid != Fluids.FLOWING_LAVA) {
            return false;
        }
        Block block = state.getBlock();
        if (block instanceof BlockFlowingFluid) {
            return level.setBlockState(pos, Blocks.AIR.getDefaultState(), Constants.BlockFlags.DEFAULT_AND_RERENDER);
        }
        return block instanceof IBucketPickupHandler && ((IBucketPickupHandler) block).pickupFluid(level, pos, state) != Fluids.EMPTY;
    }

    static boolean grow(World level, BlockPos pos) {
        IBlockState state = level.getBlockState(pos);
        if (!(state.getBlock() instanceof IGrowable)) {
            return false;
        }
        IGrowable block = (IGrowable) state.getBlock();
        if (!block.canGrow(level, pos, state, false) || !block.canUseBonemeal(level, level.getRandom(), pos, state)) {
            return false;
        }
        block.grow(level, level.getRandom(), pos, state);
        return true;
    }

    /** 鉄のツルハシで壊したのと同じものを落とす。中のアイテムは、ブロックの側が落とす。 */
    static boolean breakBlock(WorldServer level, BlockPos pos) {
        IBlockState state = level.getBlockState(pos);
        if (state.isAir() || state.getMaterial().isLiquid() || state.getBlockHardness(level, pos) < 0) {
            return false;
        }
        // 道具が足りるかは壊す側が調べる。ブロックエンティティの中身も見るので、壊す前に落とす
        if (state.getMaterial().isToolNotRequired() || new ItemStack(Items.IRON_PICKAXE).canHarvestBlock(state)) {
            state.dropBlockAsItem(level, pos, 0);
        }
        return level.destroyBlock(pos, false);
    }
}
