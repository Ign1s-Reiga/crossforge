package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.Optional;

/** アイテムのレジストリを引く。1.19.2 までは、ローダーによらない引き方が無い。 */
final class ItemLookup {
    private ItemLookup() {
    }

    static Optional<Item> find(ResourceLocation id) {
        return ForgeRegistries.ITEMS.containsKey(id) ? Optional.of(ForgeRegistries.ITEMS.getValue(id)) : Optional.empty();
    }

    static ResourceLocation id(Item item) {
        return ForgeRegistries.ITEMS.getKey(item);
    }
}
