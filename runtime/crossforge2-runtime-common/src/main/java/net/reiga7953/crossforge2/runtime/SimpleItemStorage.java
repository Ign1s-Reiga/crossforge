package net.reiga7953.crossforge2.runtime;

import net.reiga7953.crossforge2.api.blockentity.ItemStorage;
import net.reiga7953.crossforge2.api.blockentity.PortMode;
import net.reiga7953.crossforge2.api.item.CrossItemStack;
import net.reiga7953.crossforge2.api.world.CrossPlayer;

import java.util.List;

/** MOD から見た、自分のインベントリ。 */
final class SimpleItemStorage extends SimpleItemPort implements ItemStorage {
    private final BlockEntityInstance owner;
    private final Inventory inventory;

    SimpleItemStorage(BlockEntityInstance owner, Inventory inventory) {
        super(owner.type.stacks, owner.host::drop, new InventoryPort(owner, List.of(inventory), number -> PortMode.BOTH, false));
        this.owner = owner;
        this.inventory = inventory;
    }

    @Override
    public int size() {
        return inventory.def.size();
    }

    @Override
    public CrossItemStack get(int slot) {
        return inventory.get(slot);
    }

    @Override
    public void set(int slot, CrossItemStack stack) {
        CrossItemStack given = (CrossItemStack) EventScope.unwrap(stack);
        if (!given.isEmpty() && given.count() > inventory.limit(slot, given)) {
            throw new IllegalArgumentException("インベントリ '" + inventory.def + "' の枠 " + slot + " に入るのは "
                    + inventory.limit(slot, given) + " 個までです: " + given.count());
        }
        if (!owner.isUsable()) {
            throw new IllegalStateException(owner + " は、壊れたか読み込まれていないので、中身を変えられません");
        }
        inventory.set(slot, given);
        owner.host.markChanged();
    }

    @Override
    public int insert(int slot, CrossItemStack stack) {
        return changed(inventory.insert(slot, (CrossItemStack) EventScope.unwrap(stack), false));
    }

    @Override
    public int extract(int slot, int count) {
        return changed(inventory.extract(slot, count, false));
    }

    @Override
    public int giveTo(CrossPlayer player, int slot) {
        CrossItemStack stack = inventory.get(slot);
        if (stack.isEmpty()) {
            return 0;
        }
        return extract(slot, owner.host.give((CrossPlayer) EventScope.unwrap(player), stack));
    }

    @Override
    public int drop(int slot, int count) {
        CrossItemStack stack = inventory.get(slot);
        int dropped = extract(slot, count);
        if (dropped > 0) {
            owner.host.drop(owner.type.stacks.copy(stack, dropped));
        }
        return dropped;
    }

    private int changed(int count) {
        if (count > 0) {
            owner.host.markChanged();
        }
        return count;
    }
}
