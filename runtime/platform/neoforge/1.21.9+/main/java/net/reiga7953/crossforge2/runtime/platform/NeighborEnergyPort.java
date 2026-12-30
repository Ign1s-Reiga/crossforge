package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.transfer.energy.EnergyHandler;
import net.reiga7953.crossforge2.spi.AmountPort;

import java.util.Optional;

/** 隣にある、ほかのブロックのエネルギーの口。操作ごとに確定する。 */
record NeighborEnergyPort(EnergyHandler handler) implements AmountPort {
    static Optional<AmountPort> find(Level level, BlockPos pos, Direction side) {
        return Optional.ofNullable(level.getCapability(Capabilities.Energy.BLOCK, pos, side)).map(NeighborEnergyPort::new);
    }

    @Override
    public long amount() {
        return handler.getAmountAsLong();
    }

    @Override
    public long capacity() {
        return handler.getCapacityAsLong();
    }

    /** EnergyHandler には、入れられる口かを聞く方法が無い。 */
    @Override
    public boolean canInsert() {
        return true;
    }

    @Override
    public boolean canExtract() {
        return true;
    }

    @Override
    public long insert(long amount, boolean simulate) {
        return amount <= 0 ? 0 : NeighborPort.run(simulate, transaction -> handler.insert((int) Math.min(amount, Integer.MAX_VALUE), transaction));
    }

    @Override
    public long extract(long amount, boolean simulate) {
        return amount <= 0 ? 0 : NeighborPort.run(simulate, transaction -> handler.extract((int) Math.min(amount, Integer.MAX_VALUE), transaction));
    }

    @Override
    public void committed() {
    }
}
