package dev.crossforge.tck;

import dev.crossforge.api.Id;
import dev.crossforge.api.item.CrossItemStack;

import java.util.List;

/** 操作の注入と観測。ターゲットごとに実装する。操作はすべて、サバイバルの偽プレイヤーが dedicated server 上で行う。 */
public interface TckHost {
    /** 新品を 1 個、利き手に持つ。登録されていなければ例外を投げる。 */
    void holdNew(Id item);

    /** 利き手に持っているスタック。 */
    CrossItemStack held();

    /** 利き手のアイテムを、実際のプレイヤーと同じ経路で右クリックする。 */
    void rightClick();

    /** 前回の呼び出しから後に、サーバーが送り出した音声の ID。 */
    List<String> drainSounds();

    /**
     * 作業台でクラフトする。
     *
     * @param grid 3x3 の左上から順に並べたアイテム ID。空きは空文字
     * @return "ID x個数"。レシピに合わなければ空文字
     */
    String craft(String... grid);

    /** 利き手のスタックを、ワールドに保存される入れ物の指定した位置へしまう。 */
    void store(int slot);

    /** 以前の起動でしまったスタックを利き手に持つ。入れ物が無ければ false。 */
    boolean restore(int slot);
}
