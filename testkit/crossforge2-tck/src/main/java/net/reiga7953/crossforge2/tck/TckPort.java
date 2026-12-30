package net.reiga7953.crossforge2.tck;

import net.reiga7953.crossforge2.api.item.CrossItemStack;

/** ホッパーやほかの MOD が使う、アイテムの出し入れの口。ローダーの本物の口を、そのまま包む。 */
public interface TckPort {
    int size();

    CrossItemStack get(int slot);

    /** @param commit false なら、試すだけか、取り引きを取り消す */
    int insert(int slot, CrossItemStack stack, boolean commit);

    int extract(int slot, int count, boolean commit);
}
