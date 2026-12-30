package net.reiga7953.crossforge2.tck.platform;

import net.minecraft.item.ItemStack;
import net.minecraftforge.items.IItemHandler;
import net.reiga7953.crossforge2.api.item.CrossItemStack;
import net.reiga7953.crossforge2.runtime.CrossForgeRuntime;
import net.reiga7953.crossforge2.spi.StackBackend;
import net.reiga7953.crossforge2.tck.TckPort;

final class TckItemHandler implements TckPort {
    private final IItemHandler handler;

    TckItemHandler(IItemHandler handler) {
        this.handler = handler;
    }

    private static StackBackend stacks() {
        return CrossForgeRuntime.get().backend().stacks();
    }

    @Override
    public int size() {
        return handler.getSlots();
    }

    @Override
    public CrossItemStack get(int slot) {
        return stacks().wrap(handler.getStackInSlot(slot));
    }

    @Override
    public int insert(int slot, CrossItemStack stack, boolean commit) {
        return stack.count() - handler.insertItem(slot, (ItemStack) stacks().unwrap(stack), !commit).getCount();
    }

    @Override
    public int extract(int slot, int count, boolean commit) {
        return handler.extractItem(slot, count, !commit).getCount();
    }
}
