package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.BlockRenderLayer;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.BlockRayTraceResult;
import net.minecraft.world.World;
import net.reiga7953.crossforge2.api.Id;
import net.reiga7953.crossforge2.api.event.UseResult;
import net.reiga7953.crossforge2.api.registry.BlockDef;

/** 右クリックできるブロック。1.14.4 までは、済んだかどうかだけを返す。 */
abstract class UsableBlock extends StateBlock {
    UsableBlock(Id id, Block.Properties properties, BlockDef def) {
        super(id, properties, def);
    }

    abstract UseResult used(World level, BlockPos pos, PlayerEntity player, Hand hand);

    /** 素手のときも呼ばれる。false を返すと、手に持ったアイテムの処理に進む。 */
    @Override
    @SuppressWarnings("deprecation")
    public boolean func_220051_a(BlockState state, World level, BlockPos pos, PlayerEntity player, Hand hand, BlockRayTraceResult hit) {
        if (def.useHandler() == null) {
            return super.func_220051_a(state, level, pos, player, hand, hit);
        }
        UseResult result = used(level, pos, player, hand);
        return result == UseResult.SUCCESS || result == UseResult.CONSUME;
    }

    /** 隣のブロックの面と光をさえぎるか。Block.Properties の notSolid は 1.15 から。 */
    @Override
    @SuppressWarnings("deprecation")
    public boolean isSolid(BlockState state) {
        return !def.shape().isPresent() && super.isSolid(state);
    }

    /** 描く層。草花の画像の透明な所を透かす。1.15 からは {@code ClientPlants}。 */
    @Override
    public BlockRenderLayer func_180664_k() {
        return isPlant() ? BlockRenderLayer.CUTOUT : super.func_180664_k();
    }
}
