package net.reiga7953.crossforge2.api.loot;


import net.reiga7953.crossforge2.api.Id;
import net.reiga7953.crossforge2.api.item.CrossItemStack;

import java.util.Random;

/** チェスト 1 つの中身を決めるときの文脈。 */
public interface ChestLootContext {
    /** 戦利品の表の、このターゲットでの名前。例: {@code minecraft:chests/simple_dungeon} */
    Id table();

    /** 種は、ゲームの戦利品の乱数から引く。 */
    Random random();

    /**
     * 中身に足す。渡したスタックの写しが入る。
     *
     * @throws IllegalStateException 1 回の処理の中で 2 つめを足そうとしたとき。チェストがあふれて、元の中身が消えないようにするため
     */
    void add(CrossItemStack stack);
}
