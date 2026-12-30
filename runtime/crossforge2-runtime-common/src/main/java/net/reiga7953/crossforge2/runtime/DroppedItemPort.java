package net.reiga7953.crossforge2.runtime;

import net.reiga7953.crossforge2.api.item.CrossItemStack;
import net.reiga7953.crossforge2.spi.EntityBackend.DroppedItemHost;
import net.reiga7953.crossforge2.spi.StackBackend;

/**
 * 落ちているアイテムを、取り出すだけの枠 1 つに見せる。
 * 相手が受け取りを断ったときに戻せるように、個数が 0 になっても {@link #committed} までは実体を消さない。
 */
final class DroppedItemPort implements SimpleItemPort.Returnable {
    private final StackBackend stacks;
    private final DroppedItemHost host;

    DroppedItemPort(StackBackend stacks, DroppedItemHost host) {
        this.stacks = stacks;
        this.host = host;
    }

    @Override
    public int size() {
        return 1;
    }

    @Override
    public CrossItemStack get(int slot) {
        // 拾われたあとの実体がスタックを持っていても、もうほかの人のもの
        return stacks.copy(host.stack(), slot == 0 && host.exists() ? host.stack().count() : 0);
    }

    @Override
    public int limit(int slot, CrossItemStack stack) {
        return 0;
    }

    @Override
    public int insert(int slot, CrossItemStack stack, boolean simulate) {
        return 0;
    }

    @Override
    public int extract(int slot, int count, boolean simulate) {
        CrossItemStack stack = get(slot);
        int taken = Math.max(0, Math.min(count, stack.count()));
        if (taken > 0 && !simulate) {
            host.setStack(stacks.copy(stack, stack.count() - taken));
        }
        return taken;
    }

    @Override
    public int putBack(int slot, CrossItemStack stack) {
        CrossItemStack left = get(slot);
        if (!host.exists() || !left.isEmpty() && !stacks.sameItemAndData(left, stack)) {
            return 0;
        }
        host.setStack(stacks.copy(stack, left.count() + stack.count()));
        return stack.count();
    }

    @Override
    public void committed() {
        if (host.exists() && host.stack().isEmpty()) {
            host.remove();
        }
    }
}
