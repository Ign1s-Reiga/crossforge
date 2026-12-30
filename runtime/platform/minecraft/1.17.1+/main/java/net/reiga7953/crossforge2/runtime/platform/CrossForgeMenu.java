package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.reiga7953.crossforge2.spi.ScreenLayout;
import net.reiga7953.crossforge2.spi.ScreenSession;
import net.reiga7953.crossforge2.spi.SlotPlace;

/** 開いている画面。枠のクリックと同期は、すべてバニラのメニューが行う。 */
final class CrossForgeMenu extends CheckedMenu {
    final ScreenLayout layout;
    /** クライアント側では null。 */
    final ScreenSession session;
    private final Player user;
    /** クライアント側に届いた値。 */
    final long[] values;
    /** ブロックの枠の数。プレイヤーの枠は、そのあとに続く。 */
    private final int storageSlots;

    CrossForgeMenu(ScreenKind kind, int id, Inventory inventory, ScreenSession session) {
        super(kind.type, id);
        this.layout = kind.layout;
        this.session = session;
        this.user = inventory.player;
        this.values = new long[layout.values()];
        // クライアントは、枠の中身だけをサーバーから受け取る
        Container received = new SimpleContainer(layout.slots().size());
        for (SlotPlace place : layout.slots()) {
            if (place.storage().equals(SlotPlace.PLAYER)) {
                addSlot(new MenuSlot(inventory, place.index(), place));
            } else {
                addSlot(session == null ? new MenuSlot(received, slots.size(), place) : new StorageSlot(session, place));
            }
        }
        storageSlots = (int) layout.slots().stream().filter(place -> !place.storage().equals(SlotPlace.PLAYER)).count();
    }

    @Override
    public boolean stillValid(Player player) {
        return session == null || session.canStay(new PlatformPlayer(player));
    }

    @Override
    public void removed(Player player) {
        super.removed(player);
        if (session != null) {
            session.closed();
        }
    }

    /** サーバー側で毎 tick 呼ばれる。開いた直後の 1 回は、クライアントに画面を開かせたあとになる。 */
    @Override
    public void broadcastChanges() {
        super.broadcastChanges();
        if (session != null) {
            session.serverTick(new PlatformPlayer(user), containerId);
        }
    }

    /**
     * シフトクリック。1 回で、入るだけ移す。バニラの moveItemStackTo は、いまあるものに重ねるときに、置いてよい枠かを調べないので、
     * ブロックの枠には 1 つずつ調べて入れる。
     */
    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot from = slots.get(index);
        ItemStack stack = from.getItem();
        if (index < storageSlots) {
            moveItemStackTo(stack, storageSlots, slots.size(), true);
        } else {
            fill(stack, true);
            fill(stack, false);
        }
        from.set(stack.isEmpty() ? ItemStack.EMPTY : stack);
        return ItemStack.EMPTY;
    }

    private void fill(ItemStack stack, boolean filled) {
        for (int index = 0; index < storageSlots && !stack.isEmpty(); index++) {
            if (slots.get(index).hasItem() == filled && slots.get(index).mayPlace(stack)) {
                moveItemStackTo(stack, index, index + 1, false);
            }
        }
    }
}
