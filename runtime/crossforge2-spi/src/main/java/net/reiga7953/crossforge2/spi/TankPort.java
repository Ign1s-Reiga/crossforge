package net.reiga7953.crossforge2.spi;

import net.reiga7953.crossforge2.api.Id;

import java.util.Optional;

/**
 * 液体の出し入れの口。単位は mB。0 以下の量では、何もせずに 0 を返す。確定のしかたは {@link SlotPort} と同じ。
 *
 * <p>液体の ID は、どのターゲットでも同じ形（{@code minecraft:water} など）で渡す。データの付いた液体は、入れるときは断り、
 * 出すときは無いものとして扱う。
 */
public interface TankPort {
    /** タンクの番号の代わりに渡すと、どのタンクでもよい。隣のブロックの口は、いつもこれで呼ばれる。 */
    int ANY = -1;

    int size();

    /** 入っている液体。空か、受け渡せない液体なら空。 */
    Optional<Id> fluid(int tank);

    /** 量を {@code long} で返す版では、{@link Integer#MAX_VALUE} に切り詰める。 */
    int amount(int tank);

    int capacity(int tank);

    /** この口からそのタンクに入れることがあるか。いまの中身には関係ない。隣の口で、プラットフォームに聞く方法が無ければ true。 */
    boolean accepts(int tank, Id fluid);

    /** 入る量を返す。 */
    int insert(int tank, Id fluid, int amount, boolean simulate);

    /** 出せる量を返す。 */
    int extract(int tank, Id fluid, int amount, boolean simulate);

    /** 変更が確定した。保存の印を付ける。 */
    void committed();
}
