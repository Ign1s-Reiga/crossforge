package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.reiga7953.crossforge2.api.Id;

import java.util.HashSet;
import java.util.Set;

/** アイテムのタグの中身。 */
final class ItemTags {
    private ItemTags() {
    }

    /** @return タグが無ければ空 */
    static Set<Id> itemsIn(Id tag) {
        Set<Id> items = new HashSet<>();
        BuiltInRegistries.ITEM.getTagOrEmpty(TagKey.create(Registries.ITEM, Locations.of(tag))).forEach(item -> {
            var id = BuiltInRegistries.ITEM.getKey(item.value());
            items.add(Id.of(id.getNamespace(), id.getPath()));
        });
        return items;
    }
}
