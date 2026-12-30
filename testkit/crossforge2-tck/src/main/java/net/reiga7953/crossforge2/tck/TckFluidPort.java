package net.reiga7953.crossforge2.tck;

/** ほかの MOD が使う、液体の出し入れの口。ローダーの本物の口を、そのまま包む。液体は、水と溶岩と、{@code Fluids} で登録したもの。 */
public interface TckFluidPort {
    /** タンクごとの、"液体の ID 量/容量" をコンマで並べたもの。空なら "empty 0/容量"。 */
    String contents();

    /**
     * タンクを選ばずに入れる。
     *
     * @param commit false なら、試すだけか、取り引きを取り消す
     */
    int insert(String fluid, int amount, boolean commit);

    int extract(String fluid, int amount, boolean commit);

    /** データの付いた液体を入れてみる。 */
    int insertWithData(String fluid, int amount);
}
