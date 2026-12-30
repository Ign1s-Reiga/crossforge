package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.world.Container;
import net.minecraft.world.inventory.Slot;
import net.reiga7953.crossforge2.spi.SlotPlace;

/** 画面に置いた枠。区分は、読み上げと、Tab キーで移る順に使われる。 */
class MenuSlot extends Slot {
    MenuSlot(Container container, int index, SlotPlace place) {
        super(container, index, place.x(), place.y(), section(place));
    }

    private static Section section(SlotPlace place) {
        if (!place.storage().equals(SlotPlace.PLAYER)) {
            return Section.CONTAINER;
        }
        return place.index() < 9 ? Section.HOTBAR : Section.INVENTORY;
    }
}
