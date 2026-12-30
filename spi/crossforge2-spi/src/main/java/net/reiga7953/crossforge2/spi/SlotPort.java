package net.reiga7953.crossforge2.spi;

import net.reiga7953.crossforge2.api.item.CrossItemStack;

/**
 * アイテムの出し入れの口。範囲の外の枠の番号と、0 以下の数では、何もせずに 0 を返す。
 *
 * <p>試しに入れてから確かめる世代では、{@code simulate} が false の {@link #insert} と {@link #extract} に続けて {@link #committed} を呼ぶ。
 * トランザクションの世代では、変える前に {@link BlockEntityCore#snapshot} を取り、取り消しで {@link BlockEntityCore#restore} を呼ぶ。
 */
public interface SlotPort {
    int size();

    /** 中身の写し。変えても枠は変わらない。範囲の外なら空。 */
    CrossItemStack get(int slot);

    /** この枠に、いまの中身に関係なく入れられる数。入れられないものなら 0。空のスタックなら、枠そのものの上限。 */
    int limit(int slot, CrossItemStack stack);

    /** 入る数を返す。渡したスタックは変えない。 */
    int insert(int slot, CrossItemStack stack, boolean simulate);

    /** 出せる数を返す。 */
    int extract(int slot, int count, boolean simulate);

    /** 変更が確定した。保存の印を付ける。 */
    void committed();
}
