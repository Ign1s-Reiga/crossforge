package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.NonNullList;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

import java.util.List;
import java.util.function.ToIntFunction;

/** 落とすものと明るさ。落とすもの、明るさ、合う道具の決め方は、版で変わる。 */
abstract class LootBlock extends Block {
    /** 壊している間だけ入る。サーバーのスレッドだけが使う。 */
    private TileEntity harvested;
    /** 状態は親のコンストラクタの中で作られ、そのときに明るさを聞かれる。まだフィールドは読めない。登録は 1 つのスレッドで行われる。 */
    private static ToIntFunction<IBlockState> constructing;
    private final ToIntFunction<IBlockState> light;

    LootBlock(Properties properties, ToIntFunction<IBlockState> light) {
        super(prepare(properties, light));
        this.light = light;
    }

    private static Properties prepare(Properties properties, ToIntFunction<IBlockState> light) {
        constructing = light;
        return properties;
    }

    @Override
    @SuppressWarnings("deprecation")
    public int getLightValue(IBlockState state) {
        return (light == null ? constructing : light).applyAsInt(state);
    }

    /** 落とすものを、最後に変える。 */
    List<ItemStack> dropped(List<ItemStack> drops, TileEntity be) {
        return drops;
    }

    /** 壊したあとに落とすときは、ブロックエンティティがもうワールドに無いので、ここで受け取る。 */
    @Override
    public void harvestBlock(World level, EntityPlayer player, BlockPos pos, IBlockState state, TileEntity be, ItemStack tool) {
        harvested = be;
        try {
            super.harvestBlock(level, player, pos, state, be, tool);
        } finally {
            harvested = null;
        }
    }

    /** ブロックのルートテーブルは 1.14 から。この版のブロックは、もともと自分のアイテムを 1 つ落とす。 */
    @Override
    public void getDrops(IBlockState state, NonNullList<ItemStack> drops, World level, BlockPos pos, int fortune) {
        super.getDrops(state, drops, level, pos, fortune);
        List<ItemStack> changed = dropped(drops, harvested == null ? level.getTileEntity(pos) : harvested);
        if (changed != drops) {
            drops.clear();
            drops.addAll(changed);
        }
    }
}
