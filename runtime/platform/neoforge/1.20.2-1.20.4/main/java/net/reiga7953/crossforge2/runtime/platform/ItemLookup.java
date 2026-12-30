package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;

import java.util.Optional;

/** アイテムのレジストリを引く。1.19.2 までは、ローダーによらない引き方が無い。 */
final class ItemLookup {
    private ItemLookup() {
    }

    static Optional<Item> find(ResourceLocation id) {
        return BuiltInRegistries.ITEM.getOptional(id);
    }

    static ResourceLocation id(Item item) {
        return BuiltInRegistries.ITEM.getKey(item);
    }
}
