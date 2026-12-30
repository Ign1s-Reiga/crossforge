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
                return ItemGroup.BUILDING_BLOCKS;
            case FUNCTIONAL_BLOCKS:
                return ItemGroup.DECORATIONS;
            case REDSTONE_BLOCKS:
                return ItemGroup.REDSTONE;
            case TOOLS_AND_UTILITIES:
                return ItemGroup.TOOLS;
            case COMBAT:
                return ItemGroup.COMBAT;
            case FOOD_AND_DRINKS:
                return ItemGroup.FOOD;
            case INGREDIENTS:
                return ItemGroup.MATERIALS;
            case SPAWN_EGGS:
                return ItemGroup.MISC;
            default:
                throw new AssertionError(tab);
        }
    }
}
