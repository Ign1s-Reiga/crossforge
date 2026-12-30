package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.reiga7953.crossforge2.api.Id;

/** 登録名を持たせた性質。1.21.2 からは、作る前に登録名を渡さないと例外になる。 */
final class NamedProperties {
    private NamedProperties() {
    }

    static BlockBehaviour.Properties block(Id id, BlockBehaviour.Properties properties) {
        return properties.setId(ResourceKey.create(Registries.BLOCK, Locations.of(id)));
    }

    static Item.Properties item(Id id) {
        return new Item.Properties().setId(ResourceKey.create(Registries.ITEM, Locations.of(id)));
    }

    static Item.Properties blockItem(Id id) {
        return item(id).useBlockDescriptionPrefix();
    }
}
