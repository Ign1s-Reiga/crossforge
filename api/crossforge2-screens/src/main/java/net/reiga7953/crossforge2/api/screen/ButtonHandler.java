package net.reiga7953.crossforge2.api.screen;

import net.reiga7953.crossforge2.api.blockentity.CrossBlockEntity;
import net.reiga7953.crossforge2.api.world.CrossPlayer;

/**
 * 画面のボタンを押したときの処理。サーバー側でだけ呼ばれる。画面を開いていて、ブロックの近くにいるプレイヤーだけが押せる。
 * 押せる速さには上限があるが、画面に出ている文字がいまの状態とは限らない。値は {@code be} から読み直して決める。
 */
@FunctionalInterface
public interface ButtonHandler {
    void press(CrossBlockEntity be, CrossPlayer player);
}
