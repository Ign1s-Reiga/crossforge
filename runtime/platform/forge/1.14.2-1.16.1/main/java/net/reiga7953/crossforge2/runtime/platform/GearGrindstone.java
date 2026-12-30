package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.inventory.container.Container;
import net.minecraft.inventory.container.GrindstoneContainer;
import net.minecraft.inventory.container.IContainerListener;
import net.minecraft.item.ItemStack;
import net.minecraft.util.NonNullList;
import net.minecraftforge.event.entity.player.PlayerContainerEvent;

/**
 * 1.14.2 の砥石は、道具どうしを合わせて直せる。1.14.3 からの Forge は、合わせて直せないものでも、まったく同じ 2 つなら、2 個重ねて出す。
 * どちらも、出たら消す。
 */
final class GearGrindstone implements IContainerListener {
    private static final int RESULT = 2;

    static void onOpen(PlayerContainerEvent.Open event) {
        if (event.getContainer() instanceof GrindstoneContainer) {
            event.getContainer().addListener(new GearGrindstone());
        }
    }

    @Override
    public void sendSlotContents(Container menu, int slot, ItemStack stack) {
        if (slot == RESULT && menu.getSlot(0).getHasStack() && menu.getSlot(1).getHasStack() && GearItem.core(stack) != null) {
            menu.getSlot(RESULT).putStack(ItemStack.EMPTY);
            // 消したことも覚えさせる。そうしないと、同じものがまた出たときに、変わっていないと見て、ここを呼ばない
            menu.detectAndSendChanges();
        }
    }

    @Override
    public void sendAllContents(Container menu, NonNullList<ItemStack> stacks) {
    }

    @Override
    public void sendWindowProperty(Container menu, int index, int value) {
    }
}
