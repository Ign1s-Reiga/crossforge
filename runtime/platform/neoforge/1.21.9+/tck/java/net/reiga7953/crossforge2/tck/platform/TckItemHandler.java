package net.reiga7953.crossforge2.tck.platform;

import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.transaction.Transaction;
import net.reiga7953.crossforge2.api.item.CrossItemStack;
import net.reiga7953.crossforge2.runtime.CrossForgeRuntime;
import net.reiga7953.crossforge2.spi.StackBackend;
import net.reiga7953.crossforge2.tck.TckPort;

record TckItemHandler(ResourceHandler<ItemResource> handler) implements TckPort {
    private static StackBackend stacks() {
        return CrossForgeRuntime.get().backend().stacks();
    }

    @Override
    public int size() {
        return handler.size();
    }

    @Override
    public CrossItemStack get(int slot) {
        int count = handler.getAmountAsInt(slot);
        return stacks().wrap(count == 0 ? ItemStack.EMPTY : handler.getResource(slot).toStack(count));
    }

    @Override
    public int insert(int slot, CrossItemStack stack, boolean commit) {
        try (Transaction transaction = Transaction.open(null)) {
            int inserted = handler.insert(slot, ItemResource.of((ItemStack) stacks().unwrap(stack)), stack.count(), transaction);
            if (commit) {
                transaction.commit();
            }
            return inserted;
        }
    }

    @Override
    public int extract(int slot, int count, boolean commit) {
        ItemResource resource = handler.getResource(slot);
        if (resource.isEmpty()) {
            return 0;
        }
        try (Transaction transaction = Transaction.open(null)) {
            int extracted = handler.extract(slot, resource, count, transaction);
            if (commit) {
                transaction.commit();
            }
            return extracted;
        }
    }
}
