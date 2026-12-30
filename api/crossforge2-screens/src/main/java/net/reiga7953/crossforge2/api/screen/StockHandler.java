package net.reiga7953.crossforge2.api.screen;

import net.reiga7953.crossforge2.api.Id;
import net.reiga7953.crossforge2.api.blockentity.CrossBlockEntity;
import net.reiga7953.crossforge2.api.world.CrossPlayer;

/** 在庫の一覧で、決まった数を頼むボタンを押したときの処理。呼ばれ方は {@link ButtonHandler} と同じ。 */
@FunctionalInterface
public interface StockHandler {
    /**
     * 物と数は、クライアントの申告ではなく、押した順からサーバーが決めたもの。
     *
     * @param item  選んだ物。押したときの一覧にあるもの
     * @param count 1 から 9,999。在庫の数を超えることもある
     */
    void order(CrossBlockEntity be, CrossPlayer player, Id item, int count);
}
