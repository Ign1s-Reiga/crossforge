package net.reiga7953.crossforge2.runtime;

import net.reiga7953.crossforge2.api.blockentity.PortMode;
import net.reiga7953.crossforge2.spi.AmountPort;

import java.util.function.Supplier;

/** {@link EnergyBuffer} を外から見た口。確定するまで MOD に知らせない。 */
final class EnergyBufferPort implements AmountPort {
    private final EnergyBuffer energy;
    private final Supplier<PortMode> mode;

    /** @param mode いまの扱い。面の扱いは変わるので、出し入れのたびに調べる。MOD 自身の口なら null で、1 回の上限にも縛られない */
    EnergyBufferPort(EnergyBuffer energy, Supplier<PortMode> mode) {
        this.energy = energy;
        this.mode = mode;
    }

    @Override
    public long amount() {
        return energy.owner.isUsable() ? energy.stored() : 0;
    }

    @Override
    public long capacity() {
        return energy.def.capacity();
    }

    @Override
    public boolean canInsert() {
        return mode == null || mode.get() == PortMode.INSERT || mode.get() == PortMode.BOTH;
    }

    @Override
    public boolean canExtract() {
        return mode == null || mode.get() == PortMode.EXTRACT || mode.get() == PortMode.BOTH;
    }

    @Override
    public long insert(long amount, boolean simulate) {
        return canInsert() ? energy.insert(mode == null ? amount : Math.min(amount, energy.def.maxInsert()), simulate) : 0;
    }

    @Override
    public long extract(long amount, boolean simulate) {
        return canExtract() ? energy.extract(mode == null ? amount : Math.min(amount, energy.def.maxExtract()), simulate) : 0;
    }

    @Override
    public void committed() {
        energy.owner.host.markChanged();
    }
}
