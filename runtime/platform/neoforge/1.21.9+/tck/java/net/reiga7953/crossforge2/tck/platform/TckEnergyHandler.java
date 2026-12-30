package net.reiga7953.crossforge2.tck.platform;

import net.neoforged.neoforge.transfer.energy.EnergyHandler;
import net.neoforged.neoforge.transfer.transaction.Transaction;
import net.reiga7953.crossforge2.tck.TckEnergyPort;

record TckEnergyHandler(EnergyHandler handler) implements TckEnergyPort {
    @Override
    public int amount() {
        return handler.getAmountAsInt();
    }

    @Override
    public int capacity() {
        return handler.getCapacityAsInt();
    }

    @Override
    public int insert(int amount, boolean commit) {
        try (Transaction transaction = Transaction.open(null)) {
            int inserted = handler.insert(amount, transaction);
            if (commit) {
                transaction.commit();
            }
            return inserted;
        }
    }

    @Override
    public int extract(int amount, boolean commit) {
        try (Transaction transaction = Transaction.open(null)) {
            int extracted = handler.extract(amount, transaction);
            if (commit) {
                transaction.commit();
            }
            return extracted;
        }
    }
}
