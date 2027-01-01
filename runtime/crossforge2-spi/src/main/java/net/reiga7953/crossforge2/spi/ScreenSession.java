package net.reiga7953.crossforge2.spi;

import net.reiga7953.crossforge2.api.item.CrossItemStack;
import net.reiga7953.crossforge2.api.world.CrossPlayer;

/** crossforge2-runtime-common が実装する、開いている 1 人分の画面。サーバー側にだけある。 */
public interface ScreenSession {
    /** プレイヤーから見た口。取り出すだけの枠には入れられず、どの枠からも取り出せる。置けるかは {@link SlotPort#limit} で調べる。 */
    SlotPort storage(String name);

    /**
     * プラットフォームのメニューが変えた中身を書き戻す。枠には {@link SlotPort#get} の写しを渡し、変更の知らせが来たらここに渡す。
     * 取り出すだけの枠から一部を取ったときの残りも書けるように、枠の扱いは調べない。
     */
    void write(String storage, int slot, CrossItemStack stack);

    /** 開いたままでよいか。毎 tick と、操作の前に調べる。 */
    boolean canStay(CrossPlayer player);

    /**
     * 変わった値をプレイヤーに送る。開いたことをクライアントに知らせたあと、毎 tick 呼ぶ。
     *
     * @param number {@link ScreenBackend#open} が返した番号
     */
    void serverTick(CrossPlayer player, int number);

    /** 画面が閉じた。プレイヤーが閉じたとき、離れたとき、切断したときの、どれでも必ず呼ぶ。何度呼んでもよい。 */
    void closed();
}
