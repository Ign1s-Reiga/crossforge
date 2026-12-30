package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.ActionResultType;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.BlockRayTraceResult;
import net.minecraft.world.World;
import net.reiga7953.crossforge2.api.Id;
import net.reiga7953.crossforge2.api.event.UseResult;
import net.reiga7953.crossforge2.api.registry.BlockDef;

/** 右クリックできるブロック。 */
abstract class UsableBlock extends StateBlock {
    UsableBlock(Id id, Block.Properties properties, BlockDef def) {
        super(id, def.shape().isPresent() ? properties.notSolid() : properties, def);
    }

    abstract UseResult used(World level, BlockPos pos, PlayerEntity player, Hand hand);

    /** 素手のときも呼ばれる。PASS を返すと、ブロックの処理を飛ばして手に持ったアイテムの処理に進む。 */
    @Override
    @SuppressWarnings("deprecation")
    public ActionResultType onBlockActivated(BlockState state, World level, BlockPos pos, PlayerEntity player, Hand hand, BlockRayTraceResult hit) {
        if (def.useHandler() == null) {
            return super.onBlockActivated(state, level, pos, player, hand, hit);
        }
        return NativeValues.result(used(level, pos, player, hand));
    }
}
