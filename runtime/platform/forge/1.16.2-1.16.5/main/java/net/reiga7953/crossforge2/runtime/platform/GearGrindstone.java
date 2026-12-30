package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.inventory.container.Container;
import net.minecraft.inventory.container.GrindstoneContainer;
import net.minecraft.inventory.container.IContainerListener;
import net.minecraft.item.ItemStack;
import net.minecraft.util.NonNullList;
import net.minecraftforge.event.entity.player.PlayerContainerEvent;

/** この版の Forge の砥石は、合わせて直せないものでも、まったく同じ 2 つなら、2 個重ねて出す。道具は重ねられないので、出たら消す。 */
final class GearGrindstone implements IContainerListener {
    private static final int RESULT = 2;

    static void onOpen(PlayerContainerEvent.Open event) {
        if (event.getContainer() instanceof GrindstoneContainer) {
            event.getContainer().addSlotListener(new GearGrindstone());
        }
    }

    @Override
    public void slotChanged(Container menu, int slot, ItemStack stack) {
        if (slot == RESULT && stack.getCount() > 1 && GearItem.core(stack) != null) {
            menu.getSlot(RESULT).set(ItemStack.EMPTY);
            // 消したことも覚えさせる。そうしないと、同じものがまた出たときに、変わっていないと見て、ここを呼ばない
            menu.broadcastChanges();
        }
    }

    @Override
    public void refreshContainer(Container menu, NonNullList<ItemStack> stacks) {
    }

    @Override
    public void setContainerData(Container menu, int index, int value) {
    }
}
