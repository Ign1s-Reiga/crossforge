package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.block.SoundType;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.reiga7953.crossforge2.api.Id;
import net.reiga7953.crossforge2.api.event.Hand;
import net.reiga7953.crossforge2.api.registry.BlockSound;
import net.reiga7953.crossforge2.api.registry.CreativeTab;
import net.reiga7953.crossforge2.api.world.BlockPosition;
import net.reiga7953.crossforge2.api.world.Direction;

/** API の値と Minecraft の値の対応。 */
final class NativeValues {
    private NativeValues() {
    }

    static ResourceLocation location(Id id) {
        return new ResourceLocation(id.namespace(), id.path());
    }

    /** 現代版と同じく、パスの区切りもドットにする。中立形式の翻訳キーはこの形で書く。 */
    static String translationKey(Id id) {
        return id.namespace() + "." + id.path().replace('/', '.');
    }

    /** この版は ID の文字を制限していないので、現代版で使えない文字を替える。 */
    static Id id(ResourceLocation location) {
        return Id.of(location.getResourceDomain().replaceAll("[^a-z0-9_.-]", "_"), location.getResourcePath().replaceAll("[^a-z0-9_./-]", "_"));
    }

    static Hand hand(EnumHand hand) {
        return hand == EnumHand.MAIN_HAND ? Hand.MAIN_HAND : Hand.OFF_HAND;
    }

    static EnumHand hand(Hand hand) {
        return hand == Hand.MAIN_HAND ? EnumHand.MAIN_HAND : EnumHand.OFF_HAND;
    }

    static BlockPosition position(BlockPos pos) {
        return BlockPosition.of(pos.getX(), pos.getY(), pos.getZ());
    }

    static BlockPos position(BlockPosition pos) {
        return new BlockPos(pos.x(), pos.y(), pos.z());
    }

    static Direction direction(EnumFacing facing) {
        return Direction.valueOf(facing.name());
    }

    static EnumFacing direction(Direction direction) {
        return EnumFacing.valueOf(direction.name());
    }

    /** この版のタブは区分が違うので、近いタブに寄せる。 */
    static CreativeTabs tab(CreativeTab tab) {
        switch (tab) {
            case FUNCTIONAL_BLOCKS:
                return CreativeTabs.DECORATIONS;
            case REDSTONE_BLOCKS:
                return CreativeTabs.REDSTONE;
            case TOOLS_AND_UTILITIES:
                return CreativeTabs.TOOLS;
            case COMBAT:
                return CreativeTabs.COMBAT;
            case FOOD_AND_DRINKS:
                return CreativeTabs.FOOD;
            case INGREDIENTS:
                return CreativeTabs.MATERIALS;
            case SPAWN_EGGS:
                return CreativeTabs.MISC;
            default:
                return CreativeTabs.BUILDING_BLOCKS;
        }
    }

    static SoundType sound(BlockSound sound) {
        switch (sound) {
            case METAL:
                return SoundType.METAL;
            case WOOD:
                return SoundType.WOOD;
            case GRAVEL:
                return SoundType.GROUND;
            case GRASS:
                return SoundType.PLANT;
            case SAND:
                return SoundType.SAND;
            case GLASS:
                return SoundType.GLASS;
            case WOOL:
                return SoundType.CLOTH;
            default:
                return SoundType.STONE;
        }
    }
}
