package net.reiga7953.crossforge2.runtime.forge1192;

import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Material;
import net.minecraft.world.level.material.MaterialColor;
import net.minecraft.world.phys.BlockHitResult;
import net.reiga7953.crossforge2.api.registry.BlockDef;
import net.reiga7953.crossforge2.api.registry.BlockSound;
import net.reiga7953.crossforge2.api.world.BlockPosition;
import net.reiga7953.crossforge2.runtime.CrossForgeRuntime;

/** {@link BlockDef} の挙動に委譲するブロック。 */
final class CrossForgeBlock extends Block {
    private final BlockDef def;

    CrossForgeBlock(BlockDef def) {
        super(properties(def));
        this.def = def;
    }

    /** 1.19 は材質（Material）で音符ブロックの音色と燃えやすさが決まる。道具と等級はデータパックのタグで決まる（BlockDataPack）。 */
    private static BlockBehaviour.Properties properties(BlockDef def) {
        BlockBehaviour.Properties properties = switch (def.material()) {
            case STONE -> BlockBehaviour.Properties.of(Material.STONE, MaterialColor.STONE);
            case METAL -> BlockBehaviour.Properties.of(Material.METAL, MaterialColor.METAL);
            case WOOD -> BlockBehaviour.Properties.of(Material.WOOD, MaterialColor.WOOD);
            case DIRT -> BlockBehaviour.Properties.of(Material.DIRT, MaterialColor.DIRT);
        };
        properties.strength(def.hardness(), def.resistance()).sound(sound(def.sound()));
        if (def.requiresTool()) {
            properties.requiresCorrectToolForDrops();
        }
        return properties;
    }

    private static SoundType sound(BlockSound sound) {
        return switch (sound) {
            case STONE -> SoundType.STONE;
            case METAL -> SoundType.METAL;
            case WOOD -> SoundType.WOOD;
            case GRAVEL -> SoundType.GRAVEL;
            case GRASS -> SoundType.GRASS;
            case SAND -> SoundType.SAND;
            case GLASS -> SoundType.GLASS;
            case WOOL -> SoundType.WOOL;
        };
    }

    /** 素手のときも呼ばれる。PASS を返すと、手に持ったアイテムの処理に進む。 */
    @Override
    @SuppressWarnings("deprecation")
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (def.useHandler() == null) {
            return super.use(state, level, pos, player, hand, hit);
        }
        return NativeValues.result(CrossForgeRuntime.get().useBlock(def.useHandler(),
                new ForgePlayer(player), new ForgeStack(player.getItemInHand(hand)), NativeValues.hand(hand), new ForgeWorld(level),
                BlockPosition.of(pos.getX(), pos.getY(), pos.getZ())));
    }
}
