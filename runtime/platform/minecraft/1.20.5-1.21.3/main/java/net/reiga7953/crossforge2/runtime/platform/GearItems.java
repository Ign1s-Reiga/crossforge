package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.reiga7953.crossforge2.api.Id;
import net.reiga7953.crossforge2.api.registry.ItemDef;
import net.reiga7953.crossforge2.spi.GearBackend;
import net.reiga7953.crossforge2.spi.GearCore;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** 道具と武器、色のあるアイテムを作る。色は、{@link GearSupport} がイベントで渡す。 */
abstract class GearItems {
    static final PlatformGears GEARS = new PlatformGears(GearDrops.LIST);
    /** 色のあるアイテム。 */
    static final List<Item> COLORED = new ArrayList<>();

    static Optional<GearBackend> backend() {
        return Optional.of(GEARS);
    }

    static Item item(Item.Properties properties, Id id, ItemDef def) {
        GearCore core = GEARS.cores.get(id);
        Item item = core == null ? new CrossForgeItem(properties, def) : new GearItem(properties, def, core);
        if (def.colors() != null) {
            COLORED.add(item);
        }
        return item;
    }

    /** 部品を、データに合わせる。 */
    static void refresh(ItemStack stack) {
        GearComponents.write(stack);
    }
}
