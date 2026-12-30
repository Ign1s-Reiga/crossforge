package net.reiga7953.crossforge2.runtime.platform;

import net.neoforged.neoforge.transfer.TransferPreconditions;
import net.neoforged.neoforge.transfer.energy.EnergyHandler;
import net.neoforged.neoforge.transfer.transaction.SnapshotJournal;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;
import net.reiga7953.crossforge2.spi.AmountPort;

/** ほかの MOD から見た、CrossForge のブロックのエネルギーの口。journal はアイテムの口と同じもので、確定したときの処理もそこにある。 */
record PlatformEnergyHandler(AmountPort port, SnapshotJournal<Object> journal) implements EnergyHandler {
    @Override
    public long getAmountAsLong() {
        return port.amount();
    }

    @Override
    public long getCapacityAsLong() {
        return port.capacity();
    }

    @Override
    public int insert(int amount, TransactionContext transaction) {
        TransferPreconditions.checkNonNegative(amount);
        if (port.insert(amount, true) == 0) {
            return 0;
        }
        journal.updateSnapshots(transaction);
        return (int) port.insert(amount, false);
    }

    @Override
    public int extract(int amount, TransactionContext transaction) {
        TransferPreconditions.checkNonNegative(amount);
        if (port.extract(amount, true) == 0) {
            return 0;
        }
        journal.updateSnapshots(transaction);
        return (int) port.extract(amount, false);
    }
}
