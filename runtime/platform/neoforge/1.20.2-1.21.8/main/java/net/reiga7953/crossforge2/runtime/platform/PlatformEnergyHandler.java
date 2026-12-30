package net.reiga7953.crossforge2.runtime.platform;

import net.neoforged.neoforge.energy.IEnergyStorage;
import net.reiga7953.crossforge2.spi.AmountPort;

/** ほかの MOD から見た、CrossForge のブロックのエネルギーの口。int に入らない量は、上限の値に見せる。 */
record PlatformEnergyHandler(AmountPort port) implements IEnergyStorage {
    @Override
    public int receiveEnergy(int amount, boolean simulate) {
        int inserted = (int) port.insert(amount, simulate);
        if (!simulate && inserted > 0) {
            port.committed();
        }
        return inserted;
    }

    @Override
    public int extractEnergy(int amount, boolean simulate) {
        int extracted = (int) port.extract(amount, simulate);
        if (!simulate && extracted > 0) {
            port.committed();
        }
        return extracted;
    }

    @Override
    public int getEnergyStored() {
        return (int) Math.min(port.amount(), Integer.MAX_VALUE);
    }

    @Override
    public int getMaxEnergyStored() {
        return (int) Math.min(port.capacity(), Integer.MAX_VALUE);
    }

    @Override
    public boolean canExtract() {
        return port.canExtract();
    }

    @Override
    public boolean canReceive() {
        return port.canInsert();
    }
}
