package net.reiga7953.crossforge2.runtime;

import net.reiga7953.crossforge2.api.blockentity.EnergyPort;
import net.reiga7953.crossforge2.spi.AmountPort;

/** エネルギーの口。隣のブロックのものは、{@code port} を backend が作る。 */
class SimpleEnergyPort implements EnergyPort {
    final AmountPort port;

    SimpleEnergyPort(AmountPort port) {
        this.port = port;
    }

    @Override
    public long stored() {
        return port.amount();
    }

    @Override
    public long capacity() {
        return port.capacity();
    }

    /** 試しに出す、試しに入れる、入る分だけ出す、入れる、の順で行う。相手は試したとおりに動くとは限らない。 */
    @Override
    public long moveTo(EnergyPort target, long max) {
        AmountPort to = ((SimpleEnergyPort) EventScope.unwrap(target)).port;
        long available = clamp(port.extract(max, true), max);
        long fits = available == 0 ? 0 : clamp(to.insert(available, true), available);
        long taken = fits == 0 ? 0 : clamp(port.extract(fits, false), fits);
        if (taken == 0) {
            return 0;
        }
        long accepted = 0;
        try {
            accepted = clamp(to.insert(taken, false), taken);
        } finally {
            if (accepted < taken) {
                port.insert(taken - accepted, false);
            }
            port.committed();
            to.committed();
        }
        return accepted;
    }

    private static long clamp(long amount, long max) {
        return Math.max(0, Math.min(amount, max));
    }
}
