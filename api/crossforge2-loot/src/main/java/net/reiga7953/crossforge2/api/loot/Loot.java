package net.reiga7953.crossforge2.api.loot;


import net.reiga7953.crossforge2.api.Requires;

/** 戦利品の入口。{@code ctx.module(Loot.class)} で取得する。 */
public interface Loot {
    /**
     * チェストの中身が決まるたびに呼ばれる処理を足す。名前が {@code chests/} で始まる表が対象で、ほかの MOD のものも入る。
     * 釣り、敵、ブロックの表は入らない。見せるためだけに引かれることもあるので、処理の中でほかの物を変えない。
     */
    @Requires("loot.chest")
    void onChestLoot(ChestLootHandler handler);
}
