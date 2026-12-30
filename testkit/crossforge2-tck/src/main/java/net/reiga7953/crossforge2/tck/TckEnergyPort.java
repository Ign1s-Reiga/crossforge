package net.reiga7953.crossforge2.tck;

/** ほかの MOD が使う、エネルギーの出し入れの口。ローダーの本物の口を、そのまま包む。量は、どのローダーの口にもある int で見る。 */
public interface TckEnergyPort {
    int amount();

    int capacity();

    /** @param commit false なら、試すだけか、取り引きを取り消す */
    int insert(int amount, boolean commit);

    int extract(int amount, boolean commit);
}
