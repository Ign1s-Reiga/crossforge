package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.common.capabilities.Capabilities;
import net.neoforged.neoforge.energy.IEnergyStorage;
import net.reiga7953.crossforge2.spi.AmountPort;

import java.util.Optional;

/** 隣にある、ほかのブロックのエネルギーの口。 */
record NeighborEnergyPort(IEnergyStorage storage) implements AmountPort {
    static Optional<AmountPort> find(Level level, BlockPos pos, Direction side) {
        BlockEntity be = level.getBlockEntity(pos);
        return be == null ? Optional.empty() : be.getCapability(Capabilities.ENERGY, side).resolve().map(NeighborEnergyPort::new);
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
