package net.reiga7953.crossforge2.spi;

/**
 * エネルギーの出し入れの口。単位は FE。0 以下の量では、何もせずに 0 を返す。確定のしかたは {@link SlotPort} と同じ。
 *
 * <p>量は {@code long} で受け渡す。プラットフォームの 1 回の出し入れは {@code int} だが、渡した量より多くは動かないので、
 * {@link #insert} と {@link #extract} の戻り値はそのまま {@code int} に直せる。蓄えた量を {@code int} で返す版では、
 * {@link #amount} と {@link #capacity} を {@link Integer#MAX_VALUE} に切り詰める。
 */
public interface AmountPort {
    long amount();

    long capacity();

    /** この口から入れることがあるか。いまの量には関係ない。隣の口で、プラットフォームに聞く方法が無ければ true。 */
    boolean canInsert();

    /** この口から取り出すことがあるか。いまの量には関係ない。隣の口で、プラットフォームに聞く方法が無ければ true。 */
    boolean canExtract();

    /** 入る量を返す。 */
    long insert(long amount, boolean simulate);

    /** 出せる量を返す。 */
    long extract(long amount, boolean simulate);

    /** 変更が確定した。保存の印を付ける。 */
    void committed();
}
