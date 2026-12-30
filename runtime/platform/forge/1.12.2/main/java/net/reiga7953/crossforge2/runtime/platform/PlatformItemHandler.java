package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.item.ItemStack;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemHandlerHelper;
import net.reiga7953.crossforge2.spi.SlotPort;

/** ほかの MOD から見た、CrossForge のブロックの口。 */
final class PlatformItemHandler implements IItemHandler {
    private final SlotPort port;

    PlatformItemHandler(SlotPort port) {
        this.port = port;
    }

    @Override
    public int getSlots() {
        return port.size();
    }

    @Override
    public ItemStack getStackInSlot(int slot) {
        return ((PlatformStack) port.get(slot)).stack();
    }

    @Override
    public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
        int inserted = port.insert(slot, new PlatformStack(stack), simulate);
        if (inserted == 0) {
            return stack;
        }
        if (!simulate) {
            port.committed();
        }
        return ItemHandlerHelper.copyStackWithSize(stack, stack.getCount() - inserted);
    }

    @Override
    public ItemStack extractItem(int slot, int amount, boolean simulate) {
        ItemStack stack = getStackInSlot(slot);
        int extracted = port.extract(slot, amount, simulate);
        if (!simulate && extracted > 0) {
            port.committed();
        }
        return ItemHandlerHelper.copyStackWithSize(stack, extracted);
    }

    @Override
    public int getSlotLimit(int slot) {
        return port.limit(slot, new PlatformStack(ItemStack.EMPTY));
    }

    @Override
    public boolean isItemValid(int slot, ItemStack stack) {
        return !stack.isEmpty() && port.limit(slot, new PlatformStack(stack)) > 0;
    }
}
