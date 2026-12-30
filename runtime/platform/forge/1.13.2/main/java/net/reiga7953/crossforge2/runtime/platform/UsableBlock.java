package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.block.Block;
import net.minecraft.block.state.BlockFaceShape;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockReader;
import net.minecraft.world.World;
import net.minecraftforge.common.ToolType;
import net.reiga7953.crossforge2.api.Id;
import net.reiga7953.crossforge2.api.event.UseResult;
import net.reiga7953.crossforge2.api.registry.BlockDef;
import net.reiga7953.crossforge2.runtime.BlockDataFiles;

import java.util.Locale;

/** 右クリックできるブロック。1.14.4 までは、済んだかどうかだけを返す。 */
abstract class UsableBlock extends StateBlock {
    UsableBlock(Id id, Block.Properties properties, BlockDef def) {
        super(id, properties, def);
    }

    abstract UseResult used(World level, BlockPos pos, EntityPlayer player, EnumHand hand);

    /** 素手のときも呼ばれる。false を返すと、手に持ったアイテムの処理に進む。 */
    @Override
    @SuppressWarnings("deprecation")
    public boolean onBlockActivated(IBlockState state, World level, BlockPos pos, EntityPlayer player, EnumHand hand,
                                    EnumFacing side, float hitX, float hitY, float hitZ) {
        if (def.useHandler() == null) {
            return super.onBlockActivated(state, level, pos, player, hand, side, hitX, hitY, hitZ);
        }
        UseResult result = used(level, pos, player, hand);
        return result == UseResult.SUCCESS || result == UseResult.CONSUME;
    }

    /** Block.Properties の harvestTool と harvestLevel は、1.14 から。 */
    @Override
    public ToolType getHarvestTool(IBlockState state) {
        return BlockDataFiles.hasTool(def) ? ToolType.get(def.tool().name().toLowerCase(Locale.ROOT)) : null;
    }

    @Override
    public int getHarvestLevel(IBlockState state) {
        return def.toolTier().map(tier -> tier.ordinal() + 1).orElse(0);
    }

    /** Block.Properties の notSolid は 1.15 から。初めの状態を作る間は、def がまだ無い。 */
    private boolean isCube() {
        return def == null || !def.shape().isPresent();
    }

    /** 隣のブロックの面と光をさえぎるか。 */
    @Override
    @SuppressWarnings("deprecation")
    public boolean isSolid(IBlockState state) {
        return isCube() && super.isSolid(state);
    }

    @Override
    @SuppressWarnings("deprecation")
    public boolean isFullCube(IBlockState state) {
        return isCube();
    }

    @Override
    @SuppressWarnings("deprecation")
    public BlockFaceShape getBlockFaceShape(IBlockReader level, IBlockState state, BlockPos pos, EnumFacing face) {
        return isCube() ? BlockFaceShape.SOLID : BlockFaceShape.UNDEFINED;
    }
}
