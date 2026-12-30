package net.reiga7953.crossforge2.tck.platform;

import it.unimi.dsi.fastutil.ints.Int2ObjectMaps;
import net.minecraft.network.protocol.game.ServerboundContainerClickPacket;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.ItemStack;

final class TckClick {
    private TckClick() {
    }

    /** クライアントの予想は空にしておく。食い違いは、サーバーが送り直す。 */
    static ServerboundContainerClickPacket packet(AbstractContainerMenu menu, int slot, int button, String type) {
        return new ServerboundContainerClickPacket(menu.containerId, menu.getStateId(), slot, button, ClickType.valueOf(type),
                ItemStack.EMPTY, Int2ObjectMaps.emptyMap());
    }
}
