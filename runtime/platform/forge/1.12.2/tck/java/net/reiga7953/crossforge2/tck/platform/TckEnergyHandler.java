package net.reiga7953.crossforge2.tck.platform;

import net.minecraftforge.energy.IEnergyStorage;
import net.reiga7953.crossforge2.tck.TckEnergyPort;

final class TckEnergyHandler implements TckEnergyPort {
    private final IEnergyStorage storage;

    TckEnergyHandler(IEnergyStorage storage) {
        this.storage = storage;
    }

    @Override
    public int amount() {
        return storage.getEnergyStored();
    }

    @Override
    public int capacity() {
        return storage.getMaxEnergyStored();
    }

    @Override
    public int insert(int amount, boolean commit) {
        return check(storage.receiveEnergy(amount, !commit), storage.canReceive());
    }

    @Override
    public int extract(int amount, boolean commit) {
        return check(storage.extractEnergy(amount, !commit), storage.canExtract());
    }

    /** 電線は、先に canReceive と canExtract を聞き、false なら何もしない。 */
    private static int check(int moved, boolean possible) {
        if (moved > 0 && !possible) {
            throw new IllegalStateException("使えないと答えた口で、" + moved + " 動きました");
        }
        return moved;
    }
}
