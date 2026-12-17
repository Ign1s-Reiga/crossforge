package net.reiga7953.crossforge.runtime.forge1122;

import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.util.EnumHand;
import net.minecraft.util.ResourceLocation;
import net.reiga7953.crossforge.api.Id;
import net.reiga7953.crossforge.api.event.Hand;
import net.reiga7953.crossforge.api.registry.CreativeTab;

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
        return Id.of(location.getNamespace().replaceAll("[^a-z0-9_.-]", "_"), location.getPath().replaceAll("[^a-z0-9_./-]", "_"));
    }

    static Hand hand(EnumHand hand) {
        return hand == EnumHand.MAIN_HAND ? Hand.MAIN_HAND : Hand.OFF_HAND;
    }

    static CreativeTabs tab(CreativeTab tab) {
        switch (tab) {
            case BUILDING_BLOCKS:
                return CreativeTabs.BUILDING_BLOCKS;
            case DECORATIONS:
                return CreativeTabs.DECORATIONS;
            case REDSTONE:
                return CreativeTabs.REDSTONE;
            case TOOLS:
                return CreativeTabs.TOOLS;
            case COMBAT:
                return CreativeTabs.COMBAT;
            case FOOD:
                return CreativeTabs.FOOD;
            case MATERIALS:
                return CreativeTabs.MATERIALS;
            default:
                return CreativeTabs.MISC;
        }
    }
}
