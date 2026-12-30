package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.energy.CapabilityEnergy;
import net.minecraftforge.energy.IEnergyStorage;
import net.reiga7953.crossforge2.spi.AmountPort;

import java.util.Optional;

/** 隣にある、ほかのブロックのエネルギーの口。 */
final class NeighborEnergyPort implements AmountPort {
    private final IEnergyStorage storage;

    NeighborEnergyPort(IEnergyStorage storage) {
        this.storage = storage;
    }

    static Optional<AmountPort> find(World level, BlockPos pos, EnumFacing side) {
        TileEntity be = level.getTileEntity(pos);
        return be == null ? Optional.empty() : Optional.ofNullable(be.getCapability(CapabilityEnergy.ENERGY, side).orElse(null)).map(NeighborEnergyPort::new);
    }

    @Override
    public long amount() {
        return storage.getEnergyStored();
    }

    @Override
    public long capacity() {
        return storage.getMaxEnergyStored();
    }

    @Override
    public boolean canInsert() {
        return storage.canReceive();
    }

    @Override
    public boolean canExtract() {
        return storage.canExtract();
    }

    @Override
    public long insert(long amount, boolean simulate) {
        return amount <= 0 ? 0 : storage.receiveEnergy((int) Math.min(amount, Integer.MAX_VALUE), simulate);
    }

    @Override
    public long extract(long amount, boolean simulate) {
        return amount <= 0 ? 0 : storage.extractEnergy((int) Math.min(amount, Integer.MAX_VALUE), simulate);
    }

    @Override
    public void committed() {
    }
}
