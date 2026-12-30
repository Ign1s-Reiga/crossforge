package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.event.CreativeModeTabEvent;
import net.reiga7953.crossforge2.api.registry.CreativeTab;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

/** アイテムを並べるクリエイティブタブ。登録したアイテムを、タブの中身を決めるイベントで足す。 */
final class CreativeTabs {
    private record Entry(CreativeTab tab, Item item) {
    }

    private final List<Entry> entries = new ArrayList<>();

    void listen(IEventBus modBus) {
        modBus.addListener(this::onBuild);
    }

    Item create(CreativeTab tab, Item.Properties properties, Function<Item.Properties, Item> factory) {
        Item item = factory.apply(properties);
        entries.add(new Entry(tab, item));
        return item;
    }

    private void onBuild(CreativeModeTabEvent.BuildContents event) {
        for (Entry entry : entries) {
            if (event.getTab() == tab(entry.tab())) {
                event.accept(entry::item);
            }
        }
    }

    private static CreativeModeTab tab(CreativeTab tab) {
        return switch (tab) {
            case BUILDING_BLOCKS -> CreativeModeTabs.BUILDING_BLOCKS;
            case COLORED_BLOCKS -> CreativeModeTabs.COLORED_BLOCKS;
            case NATURAL_BLOCKS -> CreativeModeTabs.NATURAL_BLOCKS;
            case FUNCTIONAL_BLOCKS -> CreativeModeTabs.FUNCTIONAL_BLOCKS;
            case REDSTONE_BLOCKS -> CreativeModeTabs.REDSTONE_BLOCKS;
            case TOOLS_AND_UTILITIES -> CreativeModeTabs.TOOLS_AND_UTILITIES;
            case COMBAT -> CreativeModeTabs.COMBAT;
            case FOOD_AND_DRINKS -> CreativeModeTabs.FOOD_AND_DRINKS;
            case INGREDIENTS -> CreativeModeTabs.INGREDIENTS;
            case SPAWN_EGGS -> CreativeModeTabs.SPAWN_EGGS;
        };
    }
}
