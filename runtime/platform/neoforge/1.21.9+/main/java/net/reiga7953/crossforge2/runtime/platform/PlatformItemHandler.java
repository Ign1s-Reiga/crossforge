package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.TransferPreconditions;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.transaction.SnapshotJournal;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;
import net.reiga7953.crossforge2.spi.SlotPort;

/** ほかの MOD から見た、CrossForge のブロックの口。確定したときの処理は journal にある。 */
record PlatformItemHandler(SlotPort port, SnapshotJournal<Object> journal) implements ResourceHandler<ItemResource> {
    private static PlatformStack stack(ItemResource resource, int count) {
        return new PlatformStack(resource.isEmpty() ? ItemStack.EMPTY : resource.toStack(count));
    }

    @Override
    public int size() {
        return port.size();
    }

    @Override
    public ItemResource getResource(int index) {
        return ItemResource.of(((PlatformStack) port.get(index)).stack());
    }

    @Override
    public long getAmountAsLong(int index) {
        return port.get(index).count();
    }

    @Override
    public long getCapacityAsLong(int index, ItemResource resource) {
        return port.limit(index, stack(resource, 1));
    }

    @Override
    public boolean isValid(int index, ItemResource resource) {
        return !resource.isEmpty() && port.limit(index, stack(resource, 1)) > 0;
    }

    @Override
    public int insert(int index, ItemResource resource, int amount, TransactionContext transaction) {
        TransferPreconditions.checkNonEmptyNonNegative(resource, amount);
        PlatformStack stack = stack(resource, amount);
        if (port.insert(index, stack, true) == 0) {
            return 0;
        }
        journal.updateSnapshots(transaction);
        return port.insert(index, stack, false);
    }

    @Override
    public int extract(int index, ItemResource resource, int amount, TransactionContext transaction) {
        TransferPreconditions.checkNonEmptyNonNegative(resource, amount);
        if (!resource.equals(getResource(index)) || port.extract(index, amount, true) == 0) {
            return 0;
        }
        journal.updateSnapshots(transaction);
        return port.extract(index, amount, false);
    }
}
