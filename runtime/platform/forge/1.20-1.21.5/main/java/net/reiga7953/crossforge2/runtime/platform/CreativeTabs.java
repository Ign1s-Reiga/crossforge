package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.world.item.Item;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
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

    private void onBuild(BuildCreativeModeTabContentsEvent event) {
        for (Entry entry : entries) {
            if (event.getTabKey().equals(TabKeys.of(entry.tab()))) {
                event.accept(entry.item().getDefaultInstance());
            }
        }
    }
}
