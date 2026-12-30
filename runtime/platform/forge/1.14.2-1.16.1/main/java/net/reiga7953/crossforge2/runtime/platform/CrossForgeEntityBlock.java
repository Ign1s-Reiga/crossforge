package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.ITileEntityProvider;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.Direction;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockReader;
import net.minecraft.world.World;
import net.reiga7953.crossforge2.api.Id;
import net.reiga7953.crossforge2.api.registry.BlockDef;

import java.util.List;

/** ブロックエンティティを持つブロック。 */
final class CrossForgeEntityBlock extends CrossForgeBlock implements ITileEntityProvider {
    private final BlockEntityKind kind;

    CrossForgeEntityBlock(Id id, Block.Properties properties, BlockDef def, BlockEntityKind kind) {
        super(id, properties, def);
        this.kind = kind;
    }

    @Override
    public TileEntity createNewTileEntity(IBlockReader level) {
        return new CrossForgeBlockEntity(kind);
    }

    /** アイテムから置いたあとに、両側で呼ばれる。 */
    @Override
    public void onBlockPlacedBy(World level, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
        super.onBlockPlacedBy(level, pos, state, placer, stack);
        TileEntity be = level.isRemote() ? null : level.getTileEntity(pos);
        if (be instanceof CrossForgeBlockEntity) {
            ((CrossForgeBlockEntity) be).loadKept(stack);
            if (placer instanceof PlayerEntity) {
                ((CrossForgeBlockEntity) be).core.placed(new PlatformPlayer((PlayerEntity) placer));
            }
        }
    }

    /** 戦利品テーブルが決めたものに中身を写す。落ちないとき（クリエイティブなど）は何もしない。 */
    @Override
    List<ItemStack> dropped(List<ItemStack> drops, TileEntity be) {
        return be instanceof CrossForgeBlockEntity ? ((CrossForgeBlockEntity) be).keepOn(drops, asItem()) : drops;
    }

    @Override
    @SuppressWarnings("deprecation")
    public boolean canProvidePower(BlockState state) {
        return kind.factory.emitsRedstone();
    }

    /** @param toward 信号を受ける側から見た、このブロックの向き */
    @Override
    @SuppressWarnings("deprecation")
    public int getWeakPower(BlockState state, IBlockReader level, BlockPos pos, Direction toward) {
        TileEntity be = kind.factory.emitsRedstone() ? level.getTileEntity(pos) : null;
        return be instanceof CrossForgeBlockEntity ? ((CrossForgeBlockEntity) be).core.redstoneOutput(NativeValues.direction(toward).opposite()) : 0;
    }

    @Override
    @SuppressWarnings("deprecation")
    public void neighborChanged(BlockState state, World level, BlockPos pos, Block neighbor, BlockPos from, boolean moved) {
        super.neighborChanged(state, level, pos, neighbor, from, moved);
        TileEntity be = level.getTileEntity(pos);
        if (be instanceof CrossForgeBlockEntity) {
            ((CrossForgeBlockEntity) be).core.neighborChanged();
        }
    }

    /** 状態が変わっただけでも呼ばれるので、別のブロックに替わったときだけ落とす。 */
    @Override
    @SuppressWarnings("deprecation")
    public void onReplaced(BlockState state, World level, BlockPos pos, BlockState newState, boolean moved) {
        TileEntity be = state.getBlock() == newState.getBlock() ? null : level.getTileEntity(pos);
        if (be instanceof CrossForgeBlockEntity) {
            ((CrossForgeBlockEntity) be).dropContents();
        }
        super.onReplaced(state, level, pos, newState, moved);
    }
}
