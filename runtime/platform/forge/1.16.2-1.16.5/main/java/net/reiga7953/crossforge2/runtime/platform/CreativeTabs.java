package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.item.ItemGroup;
import net.reiga7953.crossforge2.api.registry.CreativeTab;

/** アイテムを並べるクリエイティブタブ。1.19.2 までのタブは区分が違うので、近いタブに寄せる。 */
final class CreativeTabs {
    private CreativeTabs() {
    }

    static ItemGroup of(CreativeTab tab) {
        switch (tab) {
            case BUILDING_BLOCKS:
            case COLORED_BLOCKS:
            case NATURAL_BLOCKS:
                return ItemGroup.TAB_BUILDING_BLOCKS;
            case FUNCTIONAL_BLOCKS:
                return ItemGroup.TAB_DECORATIONS;
            case REDSTONE_BLOCKS:
                return ItemGroup.TAB_REDSTONE;
            case TOOLS_AND_UTILITIES:
                return ItemGroup.TAB_TOOLS;
            case COMBAT:
                return ItemGroup.TAB_COMBAT;
            case FOOD_AND_DRINKS:
                return ItemGroup.TAB_FOOD;
            case INGREDIENTS:
                return ItemGroup.TAB_MATERIALS;
            case SPAWN_EGGS:
                return ItemGroup.TAB_MISC;
            default:
                throw new AssertionError(tab);
        }
    }
}
