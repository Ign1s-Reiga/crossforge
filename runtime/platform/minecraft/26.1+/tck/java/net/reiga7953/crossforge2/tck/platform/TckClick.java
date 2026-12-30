package net.reiga7953.crossforge2.tck.platform;

import it.unimi.dsi.fastutil.ints.Int2ObjectMaps;
import net.minecraft.network.HashedStack;
import net.minecraft.network.protocol.game.ServerboundContainerClickPacket;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;

final class TckClick {
    private TckClick() {
    }

    /** クライアントの予想は空にしておく。食い違いは、サーバーが送り直す。 */
    static ServerboundContainerClickPacket packet(AbstractContainerMenu menu, int slot, int button, String type) {
        return new ServerboundContainerClickPacket(menu.containerId, menu.getStateId(), (short) slot, (byte) button, ContainerInput.valueOf(type),
                Int2ObjectMaps.emptyMap(), HashedStack.EMPTY);
    }
}
