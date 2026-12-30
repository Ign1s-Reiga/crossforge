package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.FlowingFluidBlock;
import net.minecraft.block.IBucketPickupHandler;
import net.minecraft.block.IGrowable;
import net.minecraft.fluid.Fluid;
import net.minecraft.fluid.Fluids;
import net.minecraft.item.BucketItem;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.server.ServerWorld;
import net.minecraftforge.common.util.Constants;

import java.util.Collections;
import java.util.List;

/** {@link PlatformWorld} の、液体と骨粉。読み込まれている場所だけで呼ぶ。 */
final class WorldActions {
    private WorldActions() {
    }

    /** 置き換えてよいか、水を含められるかは、バニラのバケツに任せる。バケツは、源のある場所と蒸発する次元でも成功を返すので、先に調べる。 */
    static boolean placeFluid(World level, BlockPos pos, boolean lava) {
        if (level.getFluidState(pos).getType() == (lava ? Fluids.LAVA : Fluids.WATER) || !lava && level.dimensionType().ultraWarm()) {
            return false;
        }
        return ((BucketItem) (lava ? Items.LAVA_BUCKET : Items.WATER_BUCKET)).emptyBucket(null, level, pos, null);
    }

    static boolean removeFluid(World level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        Fluid fluid = state.getFluidState().getType();
        if (fluid != Fluids.WATER && fluid != Fluids.FLOWING_WATER && fluid != Fluids.LAVA && fluid != Fluids.FLOWING_LAVA) {
            return false;
        }
        Block block = state.getBlock();
        if (block instanceof FlowingFluidBlock) {
            return level.setBlock(pos, Blocks.AIR.defaultBlockState(), Constants.BlockFlags.DEFAULT_AND_RERENDER);
        }
        return block instanceof IBucketPickupHandler && ((IBucketPickupHandler) block).takeLiquid(level, pos, state) != Fluids.EMPTY;
    }

    static boolean grow(ServerWorld level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (!(state.getBlock() instanceof IGrowable)) {
            return false;
        }
        IGrowable block = (IGrowable) state.getBlock();
        if (!block.isValidBonemealTarget(level, pos, state, false) || !block.isBonemealSuccess(level, level.getRandom(), pos, state)) {
            return false;
        }
        block.performBonemeal(level, level.getRandom(), pos, state);
        return true;
    }

    /** 鉄のツルハシで壊したのと同じものを落とす。中のアイテムは、ブロックの側が落とす。 */
    static boolean breakBlock(ServerWorld level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (state.isAir() || state.getMaterial().isLiquid() || state.getDestroySpeed(level, pos) < 0) {
            return false;
        }
        // 道具が足りるかは、戦利品テーブルではなく、壊す側が調べる。ブロックエンティティの中身も見るので、壊す前に求める
        ItemStack pickaxe = new ItemStack(Items.IRON_PICKAXE);
        List<ItemStack> drops = state.requiresCorrectToolForDrops() && !pickaxe.isCorrectToolForDrops(state) ? Collections.emptyList()
                : Block.getDrops(state, level, pos, level.getBlockEntity(pos), null, pickaxe);
        if (!level.destroyBlock(pos, false)) {
            return false;
        }
        drops.forEach(stack -> Block.popResource(level, pos, stack));
        return true;
    }
}
