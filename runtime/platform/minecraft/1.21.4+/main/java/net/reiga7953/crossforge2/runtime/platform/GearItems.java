package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.reiga7953.crossforge2.api.Id;
import net.reiga7953.crossforge2.api.registry.ItemDef;
import net.reiga7953.crossforge2.spi.GearBackend;
import net.reiga7953.crossforge2.spi.GearCore;

import java.util.Optional;

/** 道具と武器、色のあるアイテムを作る。1.21.4 から、色も部品に書く。 */
abstract class GearItems {
    static final PlatformGears GEARS = new PlatformGears(GearDrops.LIST);

    static Optional<GearBackend> backend() {
        return Optional.of(GEARS);
    }

    static Item item(Item.Properties properties, Id id, ItemDef def) {
        GearCore core = GEARS.cores.get(id);
        if (core != null) {
            return new GearItem(properties, def, core);
        }
        return def.colors() == null ? new CrossForgeItem(properties, def) : new ColoredItem(properties, def);
    }

    /** 部品を、データに合わせる。 */
    static void refresh(ItemStack stack) {
        GearComponents.write(stack);
        ColorComponents.write(stack);
    }
}
