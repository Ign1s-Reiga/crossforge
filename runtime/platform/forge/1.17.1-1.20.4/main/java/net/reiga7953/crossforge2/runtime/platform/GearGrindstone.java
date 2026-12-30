package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerListener;
import net.minecraft.world.inventory.GrindstoneMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.player.PlayerContainerEvent;

/**
 * 1.17.1 から 1.18.1、1.19、1.19.1、1.19.3 の Forge の砥石は、合わせて直せないものでも、まったく同じ 2 つなら、2 個重ねて出す。
 * 道具は重ねられないので、出たら消す。ほかの版では、出ない。
 */
final class GearGrindstone implements ContainerListener {
    private static final int RESULT = 2;

    static void onOpen(PlayerContainerEvent.Open event) {
        if (event.getContainer() instanceof GrindstoneMenu) {
            event.getContainer().addSlotListener(new GearGrindstone());
        }
    }

    @Override
    public void slotChanged(AbstractContainerMenu menu, int slot, ItemStack stack) {
        if (slot == RESULT && stack.getCount() > 1 && GearTool.core(stack) != null) {
            menu.getSlot(RESULT).set(ItemStack.EMPTY);
            // 消したことも覚えさせる。そうしないと、同じものがまた出たときに、変わっていないと見て、ここを呼ばない
            menu.broadcastChanges();
        }
    }

    @Override
    public void dataChanged(AbstractContainerMenu menu, int index, int value) {
    }
}
