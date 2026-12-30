package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.transaction.Transaction;
import net.reiga7953.crossforge2.api.item.CrossItemStack;
import net.reiga7953.crossforge2.spi.SlotPort;

import java.util.Optional;
import java.util.function.ToIntFunction;

/** 隣にある、ほかのブロックの口。操作ごとに確定する。 */
record NeighborPort(ResourceHandler<ItemResource> handler) implements SlotPort {
    static Optional<SlotPort> find(Level level, BlockPos pos, Direction side) {
        return Optional.ofNullable(level.getCapability(Capabilities.Item.BLOCK, pos, side)).map(NeighborPort::new);
    }

    private boolean isOutside(int slot) {
        return slot < 0 || slot >= handler.size();
    }

    @Override
    public int size() {
        return handler.size();
    }

    @Override
    public CrossItemStack get(int slot) {
        if (isOutside(slot)) {
            return new PlatformStack(ItemStack.EMPTY);
        }
        int count = handler.getAmountAsInt(slot);
        return new PlatformStack(count <= 0 ? ItemStack.EMPTY : handler.getResource(slot).toStack(count));
    }

    @Override
    public int limit(int slot, CrossItemStack stack) {
        return isOutside(slot) ? 0 : handler.getCapacityAsInt(slot, ItemResource.of(((PlatformStack) stack).stack()));
    }

    @Override
    public int insert(int slot, CrossItemStack stack, boolean simulate) {
        if (isOutside(slot) || stack.isEmpty()) {
            return 0;
        }
        ItemResource resource = ItemResource.of(((PlatformStack) stack).stack());
        return run(simulate, transaction -> handler.insert(slot, resource, stack.count(), transaction));
    }

    @Override
    public int extract(int slot, int count, boolean simulate) {
        if (isOutside(slot) || count <= 0 || handler.getResource(slot).isEmpty()) {
            return 0;
        }
        return run(simulate, transaction -> handler.extract(slot, handler.getResource(slot), count, transaction));
    }

    /** ほかの MOD の取り引きの途中では、取り消されたときに戻せないので、何もしない。openRoot() は 1.21.10 からなので使わない。 */
    static int run(boolean simulate, ToIntFunction<Transaction> operation) {
        Transaction.Lifecycle now = Transaction.getLifecycle();
        if (now == Transaction.Lifecycle.OPEN || now == Transaction.Lifecycle.CLOSING) {
            return 0;
        }
        try (Transaction transaction = Transaction.open(null)) {
            int moved = operation.applyAsInt(transaction);
            if (!simulate) {
                transaction.commit();
            }
            return moved;
        }
    }

    @Override
    public void committed() {
    }
}
