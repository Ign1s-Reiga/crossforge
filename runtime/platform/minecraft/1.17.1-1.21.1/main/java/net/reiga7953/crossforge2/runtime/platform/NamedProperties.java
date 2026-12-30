package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.reiga7953.crossforge2.api.Id;

/** 登録名を持たせた性質。1.21.2 からは、作る前に登録名を渡さないと例外になる。それまでは、登録したときに決まる。 */
final class NamedProperties {
    private NamedProperties() {
    }

    static BlockBehaviour.Properties block(Id id, BlockBehaviour.Properties properties) {
        return properties;
    }

    static Item.Properties item(Id id) {
        return new Item.Properties();
    }

    static Item.Properties blockItem(Id id) {
        return new Item.Properties();
    }
}
