package net.reiga7953.crossforge.runtime.forge1122;

import net.minecraft.block.Block;
import net.minecraft.block.SoundType;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.reiga7953.crossforge.api.event.UseResult;
import net.reiga7953.crossforge.api.registry.BlockDef;
import net.reiga7953.crossforge.api.registry.BlockMaterial;
import net.reiga7953.crossforge.api.world.BlockPosition;
import net.reiga7953.crossforge.runtime.CrossForgeRuntime;

/** {@link BlockDef} の挙動に委譲するブロック。自分自身を落とすのは Block の既定の動作。 */
final class CrossForgeBlock extends Block {
    private final BlockDef def;

    CrossForgeBlock(BlockDef def) {
        super(material(def.material()));
        this.def = def;
        setHardness(def.hardness());
        // setResistance は渡した値を 3 倍し、爆発の計算では 5 で割って使う。現代版の数値で同じ強さになるように換算する
        setResistance(def.resistance() * 5.0f / 3.0f);
        setSoundType(sound(def.material()));
        setHarvestLevel(tool(def.material()), 0);
        setCreativeTab(NativeValues.tab(def.creativeTab()));
    }

    /** 戻り値は処理したかどうかだけなので、CONSUME は SUCCESS と、FAIL は PASS と同じになる。 */
    @Override
    public boolean onBlockActivated(World world, BlockPos pos, IBlockState state, EntityPlayer player, EnumHand hand,
                                    EnumFacing facing, float hitX, float hitY, float hitZ) {
        if (def.useHandler() == null) {
            return super.onBlockActivated(world, pos, state, player, hand, facing, hitX, hitY, hitZ);
        }
        UseResult result = CrossForgeRuntime.get().useBlock(def.useHandler(),
                new ForgePlayer(player), new ForgeStack(player.getHeldItem(hand)), NativeValues.hand(hand), new ForgeWorld(world),
                BlockPosition.of(pos.getX(), pos.getY(), pos.getZ()));
        return result == UseResult.SUCCESS || result == UseResult.CONSUME;
    }

    private static Material material(BlockMaterial material) {
        switch (material) {
            case STONE:
                return Material.ROCK;
            case METAL:
                return Material.IRON;
            case WOOD:
                return Material.WOOD;
            default:
                return Material.GROUND;
        }
    }

    private static SoundType sound(BlockMaterial material) {
        switch (material) {
            case STONE:
                return SoundType.STONE;
            case METAL:
                return SoundType.METAL;
            case WOOD:
                return SoundType.WOOD;
            default:
                return SoundType.GROUND;
        }
    }

    private static String tool(BlockMaterial material) {
        switch (material) {
            case WOOD:
                return "axe";
            case DIRT:
                return "shovel";
            default:
                return "pickaxe";
        }
    }
}
