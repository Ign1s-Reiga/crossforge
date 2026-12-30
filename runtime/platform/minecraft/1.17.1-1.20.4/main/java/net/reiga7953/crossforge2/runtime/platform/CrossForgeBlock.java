package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.reiga7953.crossforge2.api.Id;
import net.reiga7953.crossforge2.api.registry.BlockDef;
import net.reiga7953.crossforge2.runtime.CrossForgeRuntime;

/** {@link BlockDef} の挙動に委譲するブロック。 */
class CrossForgeBlock extends StateBlock {
    CrossForgeBlock(Id id, BlockBehaviour.Properties properties, BlockDef def) {
        super(id, properties, def);
    }

    @Override
    public BlockState updateShape(BlockState state, Direction side, BlockState neighbor, LevelAccessor level, BlockPos pos, BlockPos from) {
        return isPlant() && !canSurvive(state, level, pos) ? Blocks.AIR.defaultBlockState() : super.updateShape(state, side, neighbor, level, pos, from);
    }

    /** 素手のときも呼ばれる。PASS を返すと、ブロックの処理を飛ばして手に持ったアイテムの処理に進む。 */
    @Override
    @SuppressWarnings("deprecation")
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (def.useHandler() == null) {
            return super.use(state, level, pos, player, hand, hit);
        }
        return NativeValues.result(CrossForgeRuntime.get().useBlock(def.useHandler(),
                new PlatformPlayer(player), new PlatformStack(player.getItemInHand(hand)), NativeValues.hand(hand), new PlatformWorld(level),
                NativeValues.position(pos)));
    }
}
