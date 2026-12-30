package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.block.Block;
import net.minecraft.block.BlockLiquid;
import net.minecraft.block.IGrowable;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemBucket;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/** {@link PlatformWorld} の、液体と骨粉。読み込まれている場所だけで呼ぶ。 */
final class WorldActions {
    private WorldActions() {
    }

    /** 置き換えてよいかは、バニラのバケツに任せる。バケツは、源のある場所と蒸発する次元でも成功を返すので、先に調べる。 */
    static boolean placeFluid(World world, BlockPos pos, boolean lava) {
        IBlockState state = world.getBlockState(pos);
        // この版の水と溶岩は、流れているものと止まっているものが別のブロック。源は、どちらでも level が 0
        boolean same = lava ? isLava(state.getBlock()) : isWater(state.getBlock());
        if (same && state.getValue(BlockLiquid.LEVEL) == 0 || !lava && world.provider.doesWaterVaporize()) {
            return false;
        }
        return ((ItemBucket) (lava ? Items.LAVA_BUCKET : Items.WATER_BUCKET)).tryPlaceContainedLiquid(null, world, pos);
    }

    static boolean removeFluid(World world, BlockPos pos) {
        Block block = world.getBlockState(pos).getBlock();
        return (isWater(block) || isLava(block)) && world.setBlockToAir(pos);
    }

    private static boolean isWater(Block block) {
        return block == Blocks.WATER || block == Blocks.FLOWING_WATER;
    }

    private static boolean isLava(Block block) {
        return block == Blocks.LAVA || block == Blocks.FLOWING_LAVA;
    }

    static boolean grow(World world, BlockPos pos) {
        IBlockState state = world.getBlockState(pos);
        if (!(state.getBlock() instanceof IGrowable)) {
            return false;
        }
        IGrowable block = (IGrowable) state.getBlock();
        if (!block.canGrow(world, pos, state, false) || !block.canUseBonemeal(world, world.rand, pos, state)) {
            return false;
        }
        block.grow(world, world.rand, pos, state);
        return true;
    }

    /** 鉄のツルハシで壊したのと同じものを落とす。中のアイテムは、ブロックの側が落とす。 */
    static boolean breakBlock(World world, BlockPos pos) {
        IBlockState state = world.getBlockState(pos);
        if (state.getBlock().isAir(state, world, pos) || state.getMaterial().isLiquid() || state.getBlockHardness(world, pos) < 0) {
            return false;
        }
        // ブロックエンティティの中身も見るので、壊す前に落とす
        if (dropsWithIronPickaxe(world, pos, state.getActualState(world, pos))) {
            state.getBlock().dropBlockAsItem(world, pos, state, 0);
        }
        return world.destroyBlock(pos, false);
    }

    /** ForgeHooks.canHarvestBlock からプレイヤーを除いたもの。canToolHarvestBlock は、土のように道具の要らないブロックでも、別の道具だと false になる。 */
    private static boolean dropsWithIronPickaxe(World world, BlockPos pos, IBlockState state) {
        ItemStack pickaxe = new ItemStack(Items.IRON_PICKAXE);
        String tool = state.getBlock().getHarvestTool(state);
        int level = tool == null ? -1 : pickaxe.getItem().getHarvestLevel(pickaxe, tool, null, state);
        return state.getMaterial().isToolNotRequired() || (level < 0 ? pickaxe.canHarvestBlock(state) : level >= state.getBlock().getHarvestLevel(state));
    }
}
