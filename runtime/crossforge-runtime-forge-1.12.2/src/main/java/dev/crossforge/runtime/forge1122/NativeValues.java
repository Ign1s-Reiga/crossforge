package dev.crossforge.runtime.forge1122;

import dev.crossforge.api.Id;
import dev.crossforge.api.event.Hand;
import dev.crossforge.api.registry.CreativeTab;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.util.EnumHand;
import net.minecraft.util.ResourceLocation;

/** API の値と Minecraft の値の対応。 */
final class NativeValues {
    private NativeValues() {
    }

    static ResourceLocation location(Id id) {
        return new ResourceLocation(id.namespace(), id.path());
    }

    static Hand hand(EnumHand hand) {
        return hand == EnumHand.MAIN_HAND ? Hand.MAIN_HAND : Hand.OFF_HAND;
    }

    // shortcut: クリエイティブタブの対応表は仮のもの。設計書 22 章の未解決事項が決まったら見直す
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
