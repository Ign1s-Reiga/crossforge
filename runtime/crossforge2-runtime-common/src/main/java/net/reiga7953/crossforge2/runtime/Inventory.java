package net.reiga7953.crossforge2.runtime;

import net.reiga7953.crossforge2.api.blockentity.SlotsDef;
import net.reiga7953.crossforge2.api.item.CrossItemStack;
import net.reiga7953.crossforge2.spi.StackBackend;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * 1 つの {@link SlotsDef} の中身。枠に入る数だけを守り、出し入れしてよいかは呼び出し側が調べる。
 * スタックも配列も書き換えず、いつも新しいものと差し替える。取り消しは、前の配列に戻すだけで済む。
 */
final class Inventory {
    final SlotsDef def;
    private final BlockEntityInstance owner;
    private CrossItemStack[] contents;

    Inventory(BlockEntityInstance owner, SlotsDef def) {
        this.owner = owner;
        this.def = def;
        clear();
    }

    private StackBackend stacks() {
        return owner.type.stacks;
    }

    /** 書き換えてはいけない。 */
    CrossItemStack[] contents() {
        return contents;
    }

    void restore(CrossItemStack[] contents) {
        this.contents = contents;
    }

    /** すべての枠を空にし、入っていたものを返す。 */
    List<CrossItemStack> clear() {
        List<CrossItemStack> removed = new ArrayList<>();
        if (contents != null) {
            Arrays.stream(contents).filter(stack -> !stack.isEmpty()).forEach(removed::add);
        }
        contents = new CrossItemStack[def.size()];
        Arrays.fill(contents, owner.type.empty());
        return removed;
    }

    /** 中身の写し。外れたあとは空。 */
    CrossItemStack get(int slot) {
        CrossItemStack stack = contents[slot];
        return stacks().copy(stack, owner.isUsable() ? stack.count() : 0);
    }

    int limit(int slot, CrossItemStack stack) {
        return Math.min(def.limit(slot), stacks().maxStackSize(stack));
    }

    /** @param stack 写し取ってから入れる */
    void set(int slot, CrossItemStack stack) {
        replace(slot, stack, stack.count());
    }

    private void replace(int slot, CrossItemStack stack, int count) {
        CrossItemStack[] changed = contents.clone();
        changed[slot] = stacks().copy(stack, count);
        contents = changed;
    }

    int insert(int slot, CrossItemStack stack, boolean simulate) {
        CrossItemStack current = contents[slot];
        if (stack.isEmpty() || !owner.isUsable() || !current.isEmpty() && !stacks().sameItemAndData(current, stack)) {
            return 0;
        }
        int count = Math.max(0, Math.min(stack.count(), limit(slot, stack) - current.count()));
        if (!simulate && count > 0) {
            replace(slot, stack, current.count() + count);
        }
        return count;
    }

    int extract(int slot, int amount, boolean simulate) {
        CrossItemStack current = contents[slot];
        int count = owner.isUsable() ? Math.max(0, Math.min(amount, current.count())) : 0;
        if (!simulate && count > 0) {
            replace(slot, current, current.count() - count);
        }
        return count;
    }
}
