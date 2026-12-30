package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.init.Items;
import net.minecraft.inventory.ClickType;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.IInventory;
import net.minecraft.inventory.InventoryBasic;
import net.minecraft.inventory.Slot;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagInt;
import net.reiga7953.crossforge2.spi.ScreenLayout;
import net.reiga7953.crossforge2.spi.ScreenSession;
import net.reiga7953.crossforge2.spi.SlotPlace;

import java.util.Objects;

/** 開いている画面。枠のクリックは、バニラの入れ物が行う。 */
final class CrossForgeContainer extends Container {
    final ScreenLayout layout;
    /** クライアント側では null。 */
    final ScreenSession session;
    private final EntityPlayer user;
    /** クライアント側に届いた値。 */
    final long[] values;
    /** ブロックの枠の数。プレイヤーの枠は、そのあとに続く。 */
    private final int storageSlots;

    CrossForgeContainer(ScreenLayout layout, InventoryPlayer inventory, ScreenSession session) {
        this.layout = layout;
        this.session = session;
        this.user = inventory.player;
        this.values = new long[layout.values()];
        // クライアントは、枠の中身だけをサーバーから受け取る
        IInventory received = new InventoryBasic("", false, layout.slots().size());
        for (SlotPlace place : layout.slots()) {
            if (place.storage().equals(SlotPlace.PLAYER)) {
                addSlotToContainer(new Slot(inventory, place.index(), place.x(), place.y()));
            } else {
                addSlotToContainer(session == null ? new Slot(received, inventorySlots.size(), place.x(), place.y()) : new StorageSlot(session, place));
            }
        }
        storageSlots = (int) layout.slots().stream().filter(place -> !place.storage().equals(SlotPlace.PLAYER)).count();
    }

    @Override
    public boolean canInteractWith(EntityPlayer player) {
        return session == null || session.canStay(new PlatformPlayer(player));
    }

    /** サーバー側で毎 tick 呼ばれる。開いた直後の 1 回は、クライアントに画面を開かせたあとになる。 */
    @Override
    public void detectAndSendChanges() {
        super.detectAndSendChanges();
        if (session != null) {
            session.serverTick(new PlatformPlayer(user), windowId);
        }
    }

    /**
     * この版は、戻り値が両側で同じなら、クライアントの予想が当たったとみなして、変わった枠を送らない。
     * クライアントは枠の決まりを知らず、予想を外すことがあるので、クリックしたあとの画面全体を表す値を返して、食い違えば送り直させる。
     */
    @Override
    public ItemStack slotClick(int slot, int button, ClickType type, EntityPlayer player) {
        // -999 は画面の外。この版は、無い枠の番号と、離れたり壊れたりしたあと、次の tick に閉じるまでのクリックを止めない
        if (slot < inventorySlots.size() && (slot >= 0 || slot == -999) && canInteractWith(player)) {
            super.slotClick(slot, button, type, player);
        }
        int contents = hash(player.inventory.getItemStack());
        for (Slot each : inventorySlots) {
            contents = 31 * contents + hash(each.getStack());
        }
        ItemStack summary = new ItemStack(Items.STICK);
        summary.setTagInfo("crossforge2", new NBTTagInt(contents));
        return summary;
    }

    /** データは、クライアントに送る分だけを見る。 */
    private static int hash(ItemStack stack) {
        return stack.isEmpty() ? 0 : Objects.hash(Item.getIdFromItem(stack.getItem()), stack.getCount(), stack.getMetadata(),
                stack.getItem().getNBTShareTag(stack));
    }

    /** バニラは、予想が外れるとクライアントの返事が届くまでクリックを捨てる。どのクリックもサーバーで調べ直すので、捨てなくてよい。 */
    @Override
    public void setCanCraft(EntityPlayer player, boolean canCraft) {
    }

    /**
     * シフトクリック。1 回で、入るだけ移す。バニラの mergeItemStack は、いまあるものに重ねるときに、置いてよい枠かを調べないので、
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

    /** この版のバニラは、カーソルに持っていたものを地面に落とす。現代版と同じく、持ち物に戻す。 */
    @Override
    public void onContainerClosed(EntityPlayer player) {
        if (player instanceof EntityPlayerMP && player.isEntityAlive() && !((EntityPlayerMP) player).hasDisconnected()) {
            ItemStack carried = player.inventory.getItemStack();
            player.inventory.setItemStack(ItemStack.EMPTY);
            player.inventory.placeItemBackInInventory(player.world, carried);
        }
        super.onContainerClosed(player);
        if (session != null) {
            session.closed();
        }
    }

    /** サーバー側で毎 tick 呼ばれる。{@link #onContainerClosed} を通らずに離れていたら、閉じたことにする。 @return 離れたか */
    boolean leave() {
        if (user.openContainer == this && user.isEntityAlive()) {
            return false;
        }
        session.closed();
        return true;
    }
}
