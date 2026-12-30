package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.items.CapabilityItemHandler;
import net.minecraftforge.items.IItemHandler;
import net.reiga7953.crossforge2.api.item.CrossItemStack;
import net.reiga7953.crossforge2.spi.SlotPort;

import java.util.Optional;

/** 隣にある、ほかのブロックの口。 */
final class NeighborPort implements SlotPort {
    private final IItemHandler handler;

    NeighborPort(IItemHandler handler) {
        this.handler = handler;
    }

    IItemHandler handler() {
        return handler;
    }

    static Optional<SlotPort> find(World level, BlockPos pos, EnumFacing side) {
        TileEntity be = level.getTileEntity(pos);
        return be == null ? Optional.empty() : Optional.ofNullable(be.getCapability(CapabilityItemHandler.ITEM_HANDLER_CAPABILITY, side).orElse(null)).map(NeighborPort::new);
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
