package net.reiga7953.crossforge2.spi;

import net.reiga7953.crossforge2.api.item.CrossItemStack;
import net.reiga7953.crossforge2.api.world.CrossPlayer;
import net.reiga7953.crossforge2.api.world.Direction;

import java.util.List;
import java.util.Optional;

/** crossforge2-runtime-common が実装する、ブロックエンティティの中身。backend は、対応するプラットフォームのメソッドから呼ぶ。 */
public interface BlockEntityCore {
    /** @param in 保存された crossforge2 の中。{@link SaveWriter#copy} に渡すことがあるので、あとからも読めるようにしておく */
    void load(SaveReader in);

    /** @param out 空の crossforge2 の中 */
    void save(SaveWriter out);

    void serverTick();

    /** 隣のブロックが変わった。何度呼んでもよい。 */
    void neighborChanged();

    /** プレイヤーが置いた。サーバー側で、置いた直後に 1 回呼ぶ。プレイヤーのほかが置いたときは呼ばない。 */
    void placed(CrossPlayer placer);

    /** 自分のブロックの状態が変わった。中身は残っている。MOD 以外が変えたときも呼ぶ。 */
    void stateChanged();

    /** チャンクが外れたか、壊れた。何度呼んでもよい。このあとも {@link #save} は使える。 */
    void unloaded();

    /** 壊れた。落とすものを返す。2 回目からは空。状態が変わっただけのときは呼ばない。 */
    List<CrossItemStack> removed();

    /** @param side 口を付ける面。面を指定しない問い合わせなら null で、中身を読むだけの口を返す */
    Optional<SlotPort> itemPort(Direction side);

    /** エネルギーの口。side の扱いは {@link #itemPort} と同じ。 */
    Optional<AmountPort> energyPort(Direction side);

    /** 液体の口。side の扱いは {@link #itemPort} と同じ。 */
    Optional<TankPort> fluidPort(Direction side);

    /** その向きの隣に出す、弱い信号の強さ。0 から 15。@param side このブロックから見た向き */
    int redstoneOutput(Direction side);

    /**
     * クライアントに送る値を書く。送る値が無ければ、何も書かない。チャンクを送るときと、{@link BlockEntityHost#sendToClients()} のあとに呼ぶ。
     *
     * @param out 空の入れ物
     */
    void saveSynced(SaveWriter out);

    /** サーバーから届いた {@link #saveSynced} の内容を読む。クライアント側で呼ぶ。内容の検査はここでする。 */
    void loadSynced(SaveReader in);

    /** クライアント側で描くもの。{@link #loadSynced} で変わるまで、同じ一覧を返す。 */
    List<BeamQuads> beams();

    /**
     * 落ちるアイテムに写すものがあるか。壊れたあとでも答える。
     * 写すのは、落ちるアイテムのうち、このブロックのアイテム 1 個だけにする。2 個以上に写すと、中身が増える。
     */
    boolean hasKept();

    /** @param out アイテムのデータの、空の crossforge2 の中 */
    void saveKept(SaveWriter out);

    /** 置いた直後に、サーバー側で呼ぶ。in はアイテムのデータの crossforge2 の中で、{@link #load} と同じく、あとからも読めるようにしておく。 */
    void loadKept(SaveReader in);

    /**
     * すべてのインベントリ、エネルギー、タンクの写し。crossforge2-runtime-common だけが読む。
     * トランザクションの記録は、面ごとではなく、ブロックエンティティごとに 1 つにする。どの面も同じ中身を指すので、
     * 記録を分けると、先に使った面を戻したあとに、別の面の途中の状態で上書きしてしまう。
     */
    Object snapshot();

    void restore(Object snapshot);
}
