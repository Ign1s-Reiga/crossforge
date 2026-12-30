package net.reiga7953.crossforge2.api.blockentity;

import net.reiga7953.crossforge2.api.item.CrossItemStack;
import net.reiga7953.crossforge2.api.world.CrossPlayer;

/**
 * 自分のインベントリへの窓口。処理 1 回の範囲でだけ有効で、保持してはいけない。
 * MOD 自身の操作なので、{@link SlotsDef#output} と {@link SlotsDef#accept} には縛られず、枠に入る数だけを守る。
 */
public interface ItemStorage extends ItemPort {
    int size();

    /** 中身の写し。変えても枠は変わらない。 */
    CrossItemStack get(int slot);

    /**
     * 中身を差し替える。渡したスタックは写し取るので、あとで変えても枠は変わらない。
     *
     * @throws IllegalArgumentException 枠に入る数を超えている場合
     */
    void set(int slot, CrossItemStack stack);

    /** 入るだけ入れ、入った数を返す。渡したスタックは減らないので、戻り値の分を {@link CrossItemStack#shrink} で減らす。 */
    int insert(int slot, CrossItemStack stack);

    /** 減らした数を返す。 */
    int extract(int slot, int count);

    /** プレイヤーの持ち物に移し、移した数を返す。持ちきれない分は枠に残る。 */
    int giveTo(CrossPlayer player, int slot);

    /** 枠からブロックの場所に落とし、落とした数を返す。 */
    int drop(int slot, int count);
}
