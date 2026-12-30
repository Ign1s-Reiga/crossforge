package net.reiga7953.crossforge2.runtime;

import net.reiga7953.crossforge2.api.Id;
import net.reiga7953.crossforge2.api.blockentity.TankDef;

import java.util.List;

/**
 * 1 つの {@link TankDef} の中身。入る量と、種類を混ぜないことだけを守り、出し入れしてよいかは呼び出し側が調べる。
 * 中身は書き換えず、いつも新しいものと差し替える。同じ実体なら、中身も同じ。
 */
final class FluidTank {
    static final Id WATER = Id.of("minecraft", "water");
    static final Id LAVA = Id.of("minecraft", "lava");
    /** バケツで出し入れできる液体。 */
    static final List<Id> FLUIDS = List.of(WATER, LAVA);

    /** @param fluid 空なら null で、amount は 0 */
    record Contents(Id fluid, int amount) {
        static final Contents EMPTY = new Contents(null, 0);

        boolean isEmpty() {
            return fluid == null;
        }
    }

    /** 保存されていた、使えない液体。使える版に戻すまで、そのまま保存し直す。 */
    record Unusable(String fluid, long amount) {
    }

    final TankDef def;
    private final BlockEntityInstance owner;
    private Contents contents = Contents.EMPTY;
    /** あれば、空に見せて、何も入れない。 */
    private Unusable unusable;

    FluidTank(BlockEntityInstance owner, TankDef def) {
        this.owner = owner;
        this.def = def;
    }

    Contents contents() {
        return contents;
    }

    void restore(Contents contents) {
        this.contents = contents;
    }

    /** 無ければ null。 */
    Unusable unusable() {
        return unusable;
    }

    /** @param unusable 無ければ null。あれば contents は空にする */
    void load(Contents contents, Unusable unusable) {
        this.contents = contents;
        this.unusable = unusable;
    }

    int insert(Id fluid, int amount, boolean simulate) {
        if (amount <= 0 || !owner.isUsable() || unusable != null || !owner.type.fluids.contains(fluid) || !contents.isEmpty() && !contents.fluid().equals(fluid)) {
            return 0;
        }
        int added = Math.min(amount, def.capacity() - contents.amount());
        if (!simulate && added > 0) {
            contents = new Contents(fluid, contents.amount() + added);
        }
        return added;
    }

    int extract(Id fluid, int amount, boolean simulate) {
        if (amount <= 0 || !owner.isUsable() || contents.isEmpty() || !contents.fluid().equals(fluid)) {
            return 0;
        }
        int removed = Math.min(amount, contents.amount());
        if (!simulate) {
            contents = removed == contents.amount() ? Contents.EMPTY : new Contents(fluid, contents.amount() - removed);
        }
        return removed;
    }
}
