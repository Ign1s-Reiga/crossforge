package net.reiga7953.crossforge2.spi;


import net.reiga7953.crossforge2.api.Id;
import net.reiga7953.crossforge2.api.item.CrossItemStack;

import java.util.List;

/** 戦利品の共通部。 */
public interface LootCore {
    /**
     * 表の中身に足すスタック。{@code chests/} で始まらない表では空。
     *
     * @param seed 戦利品の乱数から引いた種
     */
    List<CrossItemStack> chest(Id table, long seed);
}
