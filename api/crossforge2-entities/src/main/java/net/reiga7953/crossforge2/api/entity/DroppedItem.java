package net.reiga7953.crossforge2.api.entity;

import net.reiga7953.crossforge2.api.blockentity.ItemPort;
import net.reiga7953.crossforge2.api.item.CrossItemStack;
import net.reiga7953.crossforge2.api.world.Position;

/**
 * 落ちているアイテムへの窓口。取り出すだけの、枠が 1 つの口として使う。処理 1 回の範囲でだけ有効で、保持してはいけない。
 *
 * <pre>{@code
 * item.moveTo(be.items(CHEST), item.stack().count(), id -> true);
 * }</pre>
 */
public interface DroppedItem extends ItemPort {
    Position position();

    /** 中身の写し。変えても、落ちているアイテムは変わらない。拾われたあとなら空。 */
    CrossItemStack stack();
}
