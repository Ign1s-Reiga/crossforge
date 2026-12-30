package net.reiga7953.crossforge2.runtime;

import net.reiga7953.crossforge2.api.blockentity.EnergyStorage;

/** MOD から見た、自分のエネルギー。 */
final class SimpleEnergyStorage extends SimpleEnergyPort implements EnergyStorage {
    SimpleEnergyStorage(EnergyBuffer energy) {
        super(new EnergyBufferPort(energy, null));
    }

    @Override
    public boolean consume(long amount) {
        if (port.extract(amount, true) < amount) {
            return false;
        }
        if (amount > 0) {
            port.extract(amount, false);
            port.committed();
        }
        return true;
    }

    @Override
    public long add(long amount) {
        long added = port.insert(amount, false);
        if (added > 0) {
            port.committed();
        }
        return added;
    }
}
