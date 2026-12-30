package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.inventory.IInventory;
import net.minecraft.inventory.InventoryBasic;
import net.minecraft.inventory.ClickType;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;
import net.minecraft.util.text.TextComponentString;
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
    private final EntityPlayer user;
    /** クライアント側に届いた値。 */
    final long[] values;
    /** ブロックの枠の数。プレイヤーの枠は、そのあとに続く。 */
    private final int storageSlots;

    CrossForgeMenu(ScreenKind kind, InventoryPlayer inventory, ScreenSession session) {
        this.layout = kind.layout;
        this.session = session;
        this.user = inventory.player;
        this.values = new long[layout.values()];
        // クライアントは、枠の中身だけをサーバーから受け取る
        IInventory received = new InventoryBasic(new TextComponentString(""), layout.slots().size());
        for (SlotPlace place : layout.slots()) {
            if (place.storage().equals(SlotPlace.PLAYER)) {
                addSlot(new Slot(inventory, place.index(), place.x(), place.y()));
            } else {
                addSlot(session == null ? new Slot(received, inventorySlots.size(), place.x(), place.y()) : new StorageSlot(session, place));
            }
        }
        storageSlots = (int) layout.slots().stream().filter(place -> !place.storage().equals(SlotPlace.PLAYER)).count();
    }

    @Override
    public boolean canInteractWith(EntityPlayer player) {
        return session == null || session.canStay(new PlatformPlayer(player));
    }

    /**
     * この版のサーバーは、開いたままでよいかも、枠の番号も調べずにここを呼ぶ。また、クライアントの予想と返り値が同じなら中身を送り直さないが、
     * クライアントは枠の決まりを知らないので、返り値が同じでも中身は違うことがある。操作が終わるたびに、すべて送る。
     */
    @Override
    public ItemStack slotClick(int slot, int button, ClickType type, EntityPlayer player) {
        if (session == null) {
            return super.slotClick(slot, button, type, player);
        }
        boolean allowed = canInteractWith(player) && (slot == OUTSIDE || slot >= 0 && slot < inventorySlots.size());
        ItemStack result = allowed ? super.slotClick(slot, button, type, player) : ItemStack.EMPTY;
        // ドラッグは、最後の 1 回まで何も動かない
        if (type != ClickType.QUICK_CRAFT || getDragEvent(button) == 2) {
            ((EntityPlayerMP) player).sendContainerToPlayer(this);
        }
        return result;
    }

    /** サーバー側で毎 tick 呼ばれる。開いた直後の 1 回は、クライアントに画面を開かせたあとになる。 */
    @Override
    public void detectAndSendChanges() {
        super.detectAndSendChanges();
        if (session != null) {
            session.serverTick(new PlatformPlayer(user), windowId);
        }
    }

    /** この版のバニラは、カーソルに持っているものを地面に落とす。1.17 からと同じく、持ち物に戻す。 */
    @Override
    public void onContainerClosed(EntityPlayer player) {
        if (player instanceof EntityPlayerMP && player.isAlive() && !((EntityPlayerMP) player).hasDisconnected()) {
            player.inventory.placeItemBackInInventory(player.world, player.inventory.getItemStack());
            player.inventory.setItemStack(ItemStack.EMPTY);
        }
        super.onContainerClosed(player);
        if (session != null) {
            session.closed();
        }
    }

    /**
     * シフトクリック。1 回で、入るだけ移す。バニラの moveItemStackTo は、いまあるものに重ねるときに、置いてよい枠かを調べないので、
     * ブロックの枠には 1 つずつ調べて入れる。
     */
    @Override
    public ItemStack transferStackInSlot(EntityPlayer player, int index) {
        Slot from = inventorySlots.get(index);
        ItemStack stack = from.getStack();
        if (index < storageSlots) {
            mergeItemStack(stack, storageSlots, inventorySlots.size(), true);
        } else {
            fill(stack, true);
            fill(stack, false);
        }
        from.putStack(stack.isEmpty() ? ItemStack.EMPTY : stack);
        return ItemStack.EMPTY;
    }

    private void fill(ItemStack stack, boolean filled) {
        for (int index = 0; index < storageSlots && !stack.isEmpty(); index++) {
            if (inventorySlots.get(index).getHasStack() == filled && inventorySlots.get(index).isItemValid(stack)) {
                mergeItemStack(stack, index, index + 1, false);
            }
        }
    }
}
