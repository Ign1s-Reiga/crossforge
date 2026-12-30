package net.reiga7953.crossforge2.api.blockentity;

import net.reiga7953.crossforge2.api.Id;
import net.reiga7953.crossforge2.api.Requires;

import java.util.Map;
import java.util.function.Predicate;

/** アイテムの出し入れの口。処理 1 回の範囲でだけ有効で、保持してはいけない。 */
public interface ItemPort {
    /**
     * ここから target にアイテムを移す。途中で失敗しても、アイテムは増えも減りもしない。
     * 自分のインベントリを使うときは、{@link SlotsDef#output} の枠から出し、ほかの枠に入れる。
     *
     * @param max   移す数の上限。0 以下なら何もしない
     * @param items 移してよいアイテム
     * @return 移した数
     */
    int moveTo(ItemPort target, int max, Predicate<Id> items);

    /**
     * 中にあるアイテムの数。種類ごとに合わせる。この口から取り出せないものも含む。何も動かさない。
     * すべての枠を見るので、毎 tick は呼ばない。
     *
     * @return 初めに見つかった順。空の枠は含まない。変えられない
     */
    @Requires("transfer.items.read")
    Map<Id, Long> contents();

    /**
     * {@link #contents} のうち、この口から取り出せる枠の分。1 個でも取り出せる枠は、中身のすべてを数える。
     * 相手の決まりや、ほかの MOD が先に取り出すことで、実際に取り出せる数は、これより少ないことがある。
     */
    @Requires("transfer.items.read")
    Map<Id, Long> extractable();
}
