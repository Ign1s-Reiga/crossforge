package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.common.capabilities.Capabilities;
import net.neoforged.neoforge.items.IItemHandler;
import net.reiga7953.crossforge2.api.item.CrossItemStack;
import net.reiga7953.crossforge2.spi.SlotPort;

import java.util.Optional;

/** 隣にある、ほかのブロックの口。 */
record NeighborPort(IItemHandler handler) implements SlotPort {
    static Optional<SlotPort> find(Level level, BlockPos pos, Direction side) {
        BlockEntity be = level.getBlockEntity(pos);
        return be == null ? Optional.empty() : be.getCapability(Capabilities.ITEM_HANDLER, side).resolve().map(NeighborPort::new);
    }

    private boolean isOutside(int slot) {
        return slot < 0 || slot >= handler.getSlots();
    }

    @Override
    public int size() {
        return handler.getSlots();
    }

    @Override
    public CrossItemStack get(int slot) {
        return new PlatformStack(isOutside(slot) ? ItemStack.EMPTY : handler.getStackInSlot(slot).copy());
    }

    @Override
    public int limit(int slot, CrossItemStack stack) {
        ItemStack item = ((PlatformStack) stack).stack();
        if (isOutside(slot)) {
            return 0;
        }
        return item.isEmpty() ? handler.getSlotLimit(slot)
                : handler.isItemValid(slot, item) ? Math.min(handler.getSlotLimit(slot), item.getMaxStackSize()) : 0;
    }

    @Override
    public int insert(int slot, CrossItemStack stack, boolean simulate) {
        if (isOutside(slot) || stack.isEmpty()) {
            return 0;
        }
        return stack.count() - handler.insertItem(slot, ((PlatformStack) stack).stack().copy(), simulate).getCount();
    }

    @Override
    public int extract(int slot, int count, boolean simulate) {
        return isOutside(slot) || count <= 0 ? 0 : handler.extractItem(slot, count, simulate).getCount();
    }

    @Override
    public void committed() {
    }
}
