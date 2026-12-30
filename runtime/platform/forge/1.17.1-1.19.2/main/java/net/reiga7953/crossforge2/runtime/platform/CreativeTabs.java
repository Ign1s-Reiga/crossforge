package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraftforge.eventbus.api.IEventBus;
import net.reiga7953.crossforge2.api.registry.CreativeTab;

import java.util.function.Function;

/** アイテムを並べるクリエイティブタブ。1.19.2 までは、アイテムの性質として決まる。 */
final class CreativeTabs {
    void listen(IEventBus modBus) {
    }

    Item create(CreativeTab tab, Item.Properties properties, Function<Item.Properties, Item> factory) {
        return factory.apply(properties.tab(tab(tab)));
    }

    /** 1.19.2 までのタブは区分が違うので、近いタブに寄せる。 */
    private static CreativeModeTab tab(CreativeTab tab) {
        return switch (tab) {
            case BUILDING_BLOCKS, COLORED_BLOCKS, NATURAL_BLOCKS -> CreativeModeTab.TAB_BUILDING_BLOCKS;
            case FUNCTIONAL_BLOCKS -> CreativeModeTab.TAB_DECORATIONS;
            case REDSTONE_BLOCKS -> CreativeModeTab.TAB_REDSTONE;
            case TOOLS_AND_UTILITIES -> CreativeModeTab.TAB_TOOLS;
            case COMBAT -> CreativeModeTab.TAB_COMBAT;
            case FOOD_AND_DRINKS -> CreativeModeTab.TAB_FOOD;
            case INGREDIENTS -> CreativeModeTab.TAB_MATERIALS;
            case SPAWN_EGGS -> CreativeModeTab.TAB_MISC;
        };
    }
}
