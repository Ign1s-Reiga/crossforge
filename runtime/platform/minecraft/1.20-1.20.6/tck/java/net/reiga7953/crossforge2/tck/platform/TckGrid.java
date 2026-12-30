package net.reiga7953.crossforge2.tck.platform;

import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.inventory.TransientCraftingContainer;

/** 作業台の 3x3 の枠。1.20 で、クラスがインターフェースと実装に分かれた。 */
final class TckGrid {
    private TckGrid() {
    }

    static CraftingContainer create(AbstractContainerMenu menu) {
        return new TransientCraftingContainer(menu, 3, 3);
    }
}
