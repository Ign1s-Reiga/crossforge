package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.reiga7953.crossforge2.api.Id;
import net.reiga7953.crossforge2.api.event.UseResult;
import net.reiga7953.crossforge2.api.registry.BlockDef;
import net.reiga7953.crossforge2.runtime.CrossForgeRuntime;

/** {@link BlockDef} の挙動に委譲するブロック。 */
class CrossForgeBlock extends StateBlock {
    CrossForgeBlock(Id id, BlockBehaviour.Properties properties, BlockDef def) {
        super(id, properties, def);
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction side, BlockState neighbor, LevelAccessor level, BlockPos pos, BlockPos from) {
        return isPlant() && !canSurvive(state, level, pos) ? Blocks.AIR.defaultBlockState() : super.updateShape(state, side, neighbor, level, pos, from);
    }

    /**
     * 素手のときも呼ばれるので、{@code useWithoutItem} は使わない。
     * 既定の PASS_TO_DEFAULT_BLOCK_INTERACTION を返さないことで、1 回の操作で 2 度呼ばれるのも防ぐ。
     */
    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
                                          InteractionHand hand, BlockHitResult hit) {
        if (def.useHandler() == null) {
            return super.useItemOn(stack, state, level, pos, player, hand, hit);
        }
        return result(CrossForgeRuntime.get().useBlock(def.useHandler(),
                new PlatformPlayer(player), new PlatformStack(stack), NativeValues.hand(hand), new PlatformWorld(level),
                NativeValues.position(pos)));
    }

    /** PASS はブロックの既定の処理を飛ばし、手に持ったアイテムの処理に進める。1.21.2 以降の InteractionResult.PASS と同じ流れになる。 */
    private static ItemInteractionResult result(UseResult result) {
        return switch (result) {
            case SUCCESS -> ItemInteractionResult.SUCCESS;
            case CONSUME -> ItemInteractionResult.CONSUME;
            case PASS -> ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION;
            case FAIL -> ItemInteractionResult.FAIL;
        };
    }
}
