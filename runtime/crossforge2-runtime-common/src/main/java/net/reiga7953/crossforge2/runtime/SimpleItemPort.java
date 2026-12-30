package net.reiga7953.crossforge2.runtime;

import net.reiga7953.crossforge2.api.Id;
import net.reiga7953.crossforge2.api.blockentity.ItemPort;
import net.reiga7953.crossforge2.api.item.CrossItemStack;
import net.reiga7953.crossforge2.spi.SlotPort;
import net.reiga7953.crossforge2.spi.StackBackend;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Predicate;

/** 出し入れの口。隣のブロックのものは、{@code port} を backend が作る。 */
class SimpleItemPort implements ItemPort {
    /** 出したものを、入れられるかの決まりに関係なく、同じ枠に戻せる口。 */
    interface Returnable extends SlotPort {
        int putBack(int slot, CrossItemStack stack);
    }

    private final StackBackend stacks;
    private final Consumer<CrossItemStack> drop;
    private final SlotPort port;

    /** @param drop 戻す先も無くなったアイテムを落とす */
    SimpleItemPort(StackBackend stacks, Consumer<CrossItemStack> drop, SlotPort port) {
        this.stacks = stacks;
        this.drop = drop;
        this.port = port;
    }

    @Override
    public int moveTo(ItemPort target, int max, Predicate<Id> items) {
        SlotPort to = ((SimpleItemPort) EventScope.unwrap(target)).port;
        int moved = 0;
        for (int slot = 0; slot < port.size() && moved < max; slot++) {
            CrossItemStack stack = port.get(slot);
            if (!stack.isEmpty() && items.test(stack.itemId())) {
                moved += moveSlot(slot, stack, max - moved, to);
            }
        }
        return moved;
    }

    /** 試しに出す、試しに入れる、入る分だけ出す、入れる、の順で行う。相手は試したとおりに動くとは限らない。 */
    private int moveSlot(int slot, CrossItemStack stack, int max, SlotPort to) {
        int left = port.extract(slot, max, true);
        int moved = 0;
        for (int target = 0; target < to.size() && left > 0; target++) {
            int fits = Math.min(left, to.insert(target, copy(stack, left), true));
            if (fits <= 0) {
                continue;
            }
            int taken = port.extract(slot, fits, false);
            if (taken <= 0) {
                break;
            }
            int accepted = 0;
            try {
                accepted = Math.max(0, Math.min(taken, to.insert(target, copy(stack, taken), false)));
            } finally {
                if (accepted < taken) {
                    giveBack(slot, copy(stack, taken - accepted));
                }
                port.committed();
                to.committed();
            }
            moved += accepted;
            left -= taken;
            // 入れたことに反応して、相手がこの枠の中身を変えたかもしれない
            if (left > 0 && !stacks.sameItemAndData(port.get(slot), stack)) {
                break;
            }
        }
        return moved;
    }

    @Override
    public Map<Id, Long> contents() {
        return count(false);
    }

    @Override
    public Map<Id, Long> extractable() {
        return count(true);
    }

    private Map<Id, Long> count(boolean onlyExtractable) {
        Map<Id, Long> counts = new LinkedHashMap<>();
        for (int slot = 0; slot < port.size(); slot++) {
            CrossItemStack stack = port.get(slot);
            // 1 回に出せる数には上限があるので、出せるかどうかだけを試す
            if (!stack.isEmpty() && (!onlyExtractable || port.extract(slot, 1, true) > 0)) {
                counts.merge(stack.itemId(), (long) stack.count(), Long::sum);
            }
        }
        return Collections.unmodifiableMap(counts);
    }

    private void giveBack(int slot, CrossItemStack stack) {
        int returned = 0;
        try {
            returned = Math.max(0, port instanceof Returnable own ? own.putBack(slot, stack) : port.insert(slot, stack, false));
        } finally {
            // 戻す先のほかの MOD が例外を投げても、手元の分は残す
            if (returned < stack.count()) {
                drop.accept(copy(stack, stack.count() - returned));
            }
        }
    }

    private CrossItemStack copy(CrossItemStack stack, int count) {
        return stacks.copy(stack, count);
    }
}
