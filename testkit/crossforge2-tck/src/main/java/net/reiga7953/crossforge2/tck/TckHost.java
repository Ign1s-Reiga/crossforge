package net.reiga7953.crossforge2.tck;

import net.reiga7953.crossforge2.api.Id;
import net.reiga7953.crossforge2.api.event.Hand;
import net.reiga7953.crossforge2.api.item.CrossItemStack;

import java.util.List;

/** 操作の注入と観測。ターゲットごとに実装する。操作はすべて、サバイバルの偽プレイヤーが dedicated server 上で行う。 */
public interface TckHost {
    /** {@link #craft} の材料に、利き手のスタックそのものを使うことを表す。 */
    String HELD = "held";

    TckWorld world();

    /** これ以降の、持つ操作と右クリックに使う手。最初は利き手。 */
    void useHand(Hand hand);

    void sneak(boolean sneaking);

    /** 新品を 1 個持つ。登録されていなければ例外を投げる。 */
    void holdNew(Id item);

    /** CrossForge を通さずに登録された、{@link TckMod#MOD_ID}:odd-name.v2 という ID のアイテムを持つ。 */
    void holdForeign();

    /** 新品を 1 個持ち、耐久の残りを 0 にする。API では作れないが、他の MOD やコマンドで作られる状態。 */
    void holdWorn(Id item);

    void holdNothing();

    void hold(CrossItemStack stack);

    /** 手に持っているスタック。 */
    CrossItemStack held();

    /** 手のアイテムの名前を引く翻訳キー。中立形式での書き方に直したもの。 */
    String nameKey();

    /** 手のアイテムを、実際のプレイヤーと同じ経路で右クリックする。 */
    void rightClick();

    /** 前回の呼び出しから後に、サーバーが送り出した音声の ID。 */
    List<String> drainSounds();

    /**
     * 作業台でクラフトする。
     *
     * @param grid 3x3 の左上から順に並べたアイテム ID か {@link #HELD}。空きは空文字
     * @return "ID x個数"。できたものにデータが付いていれば " with data" が続く。レシピに合わなければ空文字
     */
    String craft(String... grid);

    /**
     * ブロックの試験に使う柱の、指定した段の上面を、手のアイテムで右クリックする。0 段目は最初からある石。
     * 実際のプレイヤーと同じ経路を通るので、ブロックを持っていれば 1 つ上の段に置かれる。
     */
    void rightClickColumn(int level);

    /** 柱の指定した段にあるブロックの ID。 */
    String blockAt(int level);

    /** 利き手の道具で地上から掘るときの、1 ティックに進む割合。 */
    float breakProgress(int level);

    float explosionResistance(int level);

    /**
     * 利き手の道具で壊す。
     *
     * @return 落とした "ID x個数"。何も落とさなければ空文字
     */
    String breakBlock(int level);

    /**
     * コンテンツID対応表の 1 つの行が、このゲームで使えるか。
     *
     * @param kind ITEM、BLOCK、GROUP、SOUND、EFFECT、ENTITY のどれか
     * @param id   このターゲットでの ID
     */
    boolean hasContent(String kind, String id);

    /** 利き手のスタックを、ワールドに保存される入れ物の指定した位置へしまう。 */
    void store(int slot);

    /** プレイヤーを保存し、保存した内容から作り直す。crossforge2-modern を提供するターゲットだけが実装する。 */
    default void reloadPlayer() {
        throw new UnsupportedOperationException();
    }

    /** プレイヤーを、死んで復活したときか、エンドから戻ったときと同じ経路で作り直す。crossforge2-modern を提供するターゲットだけが実装する。 */
    default void respawnPlayer(boolean fromEnd) {
        throw new UnsupportedOperationException();
    }

    /**
     * プレイヤーを保存したときの、指定した Data Attachment の中身（SNBT）。無ければ "missing"。
     * ワールドを別のターゲットや API 2 に移しても読めるよう、どこでも同じ形にする。crossforge2-modern を提供するターゲットだけが実装する。
     */
    default String storedAttachment(Id attachment) {
        throw new UnsupportedOperationException();
    }

    /** 利き手のスタックが持つ、指定した Data Component の値。登録されていないか、持っていなければ "missing"。 */
    default String storedComponent(Id component) {
        throw new UnsupportedOperationException();
    }

    /** プレイヤーを、ゲームのフォルダのファイルに保存する。次に起動したサーバーの {@link #loadPlayer} が読む。 */
    default void savePlayer() {
        throw new UnsupportedOperationException();
    }

    /** {@link #savePlayer} が保存したファイルから、プレイヤーを作り直す。 */
    default void loadPlayer() {
        throw new UnsupportedOperationException();
    }

    /** 以前の起動でしまったスタックを利き手に持つ。入れ物が無ければ false。 */
    boolean restore(int slot);
}
