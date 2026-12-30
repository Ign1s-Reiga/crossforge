package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.inventory.IInventory;
import net.minecraft.inventory.Inventory;
import net.minecraft.inventory.container.ClickType;
import net.minecraft.inventory.container.Container;
import net.minecraft.inventory.container.Slot;
import net.minecraft.item.ItemStack;
import net.reiga7953.crossforge2.spi.ScreenLayout;
import net.reiga7953.crossforge2.spi.ScreenSession;
import net.reiga7953.crossforge2.spi.SlotPlace;

/** 開いている画面。枠のクリックと同期は、バニラのメニューが行う。1.17 からのバニラと違うところだけを補う。 */
final class CrossForgeMenu extends Container {
    /** 画面の外をクリックしたときの、枠の番号。 */
    private static final int OUTSIDE = -999;

    final ScreenLayout layout;
    /** クライアント側では null。 */
    final ScreenSession session;
    private final PlayerEntity user;
    /** クライアント側に届いた値。 */
    final long[] values;
    /** ブロックの枠の数。プレイヤーの枠は、そのあとに続く。 */
    private final int storageSlots;

    CrossForgeMenu(ScreenKind kind, int id, PlayerInventory inventory, ScreenSession session) {
        super(kind.type, id);
        this.layout = kind.layout;
        this.session = session;
        this.user = inventory.player;
        this.values = new long[layout.values()];
        // クライアントは、枠の中身だけをサーバーから受け取る
        IInventory received = new Inventory(layout.slots().size());
        for (SlotPlace place : layout.slots()) {
            if (place.storage().equals(SlotPlace.PLAYER)) {
                addSlot(new Slot(inventory, place.index(), place.x(), place.y()));
            } else {
                addSlot(session == null ? new Slot(received, slots.size(), place.x(), place.y()) : new StorageSlot(session, place));
            }
        }
        storageSlots = (int) layout.slots().stream().filter(place -> !place.storage().equals(SlotPlace.PLAYER)).count();
    }

    @Override
    public boolean stillValid(PlayerEntity player) {
        return session == null || session.canStay(new PlatformPlayer(player));
    }

    /**
     * 1.16.5 のサーバーは、開いたままでよいかも、枠の番号も調べずにここを呼ぶ。また、クライアントの予想と返り値が同じなら中身を送り直さないが、
     * クライアントは枠の決まりを知らないので、返り値が同じでも中身は違うことがある。操作が終わるたびに、すべて送る。
     */
    @Override
    public ItemStack clicked(int slot, int button, ClickType type, PlayerEntity player) {
        if (session == null) {
            return super.clicked(slot, button, type, player);
        }
        boolean allowed = stillValid(player) && (slot == OUTSIDE || slot >= 0 && slot < slots.size());
        ItemStack result = allowed ? super.clicked(slot, button, type, player) : ItemStack.EMPTY;
        // ドラッグは、最後の 1 回まで何も動かない
        if (type != ClickType.QUICK_CRAFT || getQuickcraftHeader(button) == 2) {
            ((ServerPlayerEntity) player).refreshContainer(this);
        }
        return result;
    }

    /** サーバー側で毎 tick 呼ばれる。開いた直後の 1 回は、クライアントに画面を開かせたあとになる。 */
    @Override
    public void broadcastChanges() {
        super.broadcastChanges();
        if (session != null) {
            session.serverTick(new PlatformPlayer(user), containerId);
        }
    }

    /** 1.16.5 のバニラは、カーソルに持っているものを地面に落とす。1.17 からと同じく、持ち物に戻す。 */
    @Override
    public void removed(PlayerEntity player) {
        if (player instanceof ServerPlayerEntity && player.isAlive() && !((ServerPlayerEntity) player).hasDisconnected()) {
            player.inventory.placeItemBackInInventory(player.level, player.inventory.getCarried());
            player.inventory.setCarried(ItemStack.EMPTY);
        }
        super.removed(player);
        if (session != null) {
            session.closed();
        }
    }

    /**
     * シフトクリック。1 回で、入るだけ移す。バニラの moveItemStackTo は、いまあるものに重ねるときに、置いてよい枠かを調べないので、
     * ブロックの枠には 1 つずつ調べて入れる。
     */
    @Override
    public ItemStack quickMoveStack(PlayerEntity player, int index) {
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
