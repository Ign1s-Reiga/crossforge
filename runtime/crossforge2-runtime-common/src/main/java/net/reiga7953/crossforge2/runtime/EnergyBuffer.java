package net.reiga7953.crossforge2.runtime;

import net.reiga7953.crossforge2.api.blockentity.EnergyDef;

/** 蓄えているエネルギー。いつも 0 から容量の間で、足すときは残りの空きと比べるので、桁あふれしない。 */
final class EnergyBuffer {
    final EnergyDef def;
    final BlockEntityInstance owner;
    private long stored;

    EnergyBuffer(BlockEntityInstance owner, EnergyDef def) {
        this.owner = owner;
        this.def = def;
    }

    long stored() {
        return stored;
    }

    /** @param stored 0 から容量の間 */
    void set(long stored) {
        this.stored = stored;
    }

    long insert(long amount, boolean simulate) {
        long added = owner.isUsable() ? Math.max(0, Math.min(amount, def.capacity() - stored)) : 0;
        if (!simulate) {
            stored += added;
        }
        return added;
    }

    long extract(long amount, boolean simulate) {
        long removed = owner.isUsable() ? Math.max(0, Math.min(amount, stored)) : 0;
        if (!simulate) {
            stored -= removed;
        }
        return removed;
    }
}
