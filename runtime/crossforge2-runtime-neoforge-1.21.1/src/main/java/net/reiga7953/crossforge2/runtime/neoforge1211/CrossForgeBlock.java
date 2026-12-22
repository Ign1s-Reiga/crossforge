package net.reiga7953.crossforge2.runtime.neoforge1211;

import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.BlockHitResult;
import net.reiga7953.crossforge2.api.registry.BlockDef;
import net.reiga7953.crossforge2.api.world.BlockPosition;
import net.reiga7953.crossforge2.runtime.CrossForgeRuntime;

/** {@link BlockDef} の挙動に委譲するブロック。 */
final class CrossForgeBlock extends Block {
    private final BlockDef def;

    CrossForgeBlock(BlockBehaviour.Properties properties, BlockDef def) {
        super(withDef(properties, def));
        this.def = def;
    }

    private static BlockBehaviour.Properties withDef(BlockBehaviour.Properties properties, BlockDef def) {
        properties.strength(def.hardness(), def.resistance());
        return switch (def.material()) {
            case STONE -> properties.mapColor(MapColor.STONE).sound(SoundType.STONE)
                    .instrument(NoteBlockInstrument.BASEDRUM).requiresCorrectToolForDrops();
            case METAL -> properties.mapColor(MapColor.METAL).sound(SoundType.METAL).requiresCorrectToolForDrops();
            case WOOD -> properties.mapColor(MapColor.WOOD).sound(SoundType.WOOD)
                    .instrument(NoteBlockInstrument.BASS).ignitedByLava();
            case DIRT -> properties.mapColor(MapColor.DIRT).sound(SoundType.GRAVEL);
        };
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
        return NativeValues.blockResult(CrossForgeRuntime.get().useBlock(def.useHandler(),
                new NeoForgePlayer(player), new NeoForgeStack(stack), NativeValues.hand(hand), new NeoForgeWorld(level),
                BlockPosition.of(pos.getX(), pos.getY(), pos.getZ())));
    }
}
