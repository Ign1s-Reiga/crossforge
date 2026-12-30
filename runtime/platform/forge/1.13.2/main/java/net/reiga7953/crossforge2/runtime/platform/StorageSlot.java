package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.inventory.IInventory;
import net.minecraft.inventory.InventoryBasic;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;
import net.minecraft.util.text.TextComponentString;
import net.reiga7953.crossforge2.spi.ScreenSession;
import net.reiga7953.crossforge2.spi.SlotPlace;
import net.reiga7953.crossforge2.spi.SlotPort;

/** 画面に置いた、ブロックのインベントリの枠。サーバー側にだけある。 */
final class StorageSlot extends Slot {
    /** 中身はブロックエンティティにあるので、使わない。 */
    private static final IInventory UNUSED = new InventoryBasic(new TextComponentString(""), 0);

    private final ScreenSession session;
    private final SlotPlace place;
    private final SlotPort port;
    /** 最後に読んだ、インベントリの中身。 */
    private ItemStack stored;
    /**
     * メニューに渡しているもの。バニラは、getItem で受け取ったものをその場で変えてから setChanged を呼ぶことがあり、
     * 途中で getItem を呼び直すこともあるので、インベントリが変わるまでは同じものを渡し続ける。
     */
    private ItemStack shown;

    StorageSlot(ScreenSession session, SlotPlace place) {
        super(UNUSED, place.index(), place.x(), place.y());
        this.session = session;
        this.place = place;
        this.port = session.storage(place.storage());
        read();
    }

    private ItemStack current() {
        return ((PlatformStack) port.get(place.index())).stack();
    }

    private void read() {
        stored = current();
        shown = stored.copy();
    }

    /** ほかのプレイヤーやホッパーが変えていたら、読み直す。 */
    @Override
    public ItemStack getStack() {
        if (!ItemStack.areItemStacksEqual(stored, current())) {
            read();
        }
        return shown;
    }

    @Override
    public void putStack(ItemStack stack) {
        session.write(place.storage(), place.index(), new PlatformStack(stack));
        read();
    }

    /** 渡したものがその場で変えられていれば、書き戻す。 */
    @Override
    public void onSlotChanged() {
        if (!ItemStack.areItemStacksEqual(getStack(), stored)) {
            session.write(place.storage(), place.index(), new PlatformStack(shown));
            stored = current();
        }
    }

    @Override
    public ItemStack decrStackSize(int count) {
        ItemStack removed = getStack().split(count);
        onSlotChanged();
        return removed;
    }

    @Override
    public boolean isItemValid(ItemStack stack) {
        return port.limit(place.index(), new PlatformStack(stack)) > 0;
    }

    /** アイテムごとの上限は、バニラがこの数と比べる。 */
    @Override
    public int getSlotStackLimit() {
        return port.limit(place.index(), new PlatformStack(ItemStack.EMPTY));
    }
}
