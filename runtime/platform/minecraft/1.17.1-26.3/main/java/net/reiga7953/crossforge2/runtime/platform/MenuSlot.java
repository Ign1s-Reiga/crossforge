package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.world.Container;
import net.minecraft.world.inventory.Slot;
import net.reiga7953.crossforge2.spi.SlotPlace;

/** 画面に置いた枠。コンストラクターの形が版によって違うので、分けてある。 */
class MenuSlot extends Slot {
    MenuSlot(Container container, int index, SlotPlace place) {
        super(container, index, place.x(), place.y());
    }
}
