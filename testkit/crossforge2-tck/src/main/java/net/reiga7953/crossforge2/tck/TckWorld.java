package net.reiga7953.crossforge2.tck;

import net.reiga7953.crossforge2.api.item.CrossItemStack;
import net.reiga7953.crossforge2.api.world.BlockPosition;
import net.reiga7953.crossforge2.api.world.Direction;
import net.reiga7953.crossforge2.api.world.Position;

import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/** ワールドの好きな場所の操作と観測。CrossForge の API を通さない。 */
public interface TckWorld {
    /** サーバーのコンソールと同じ権限でコマンドを実行する。書き方は 1.19 のもの。違う版では、ターゲットの側で書き直す。 */
    void command(String command);

    /** ワールドのデータパックを置くフォルダ。データパックでレシピを変えられるターゲットだけが実装する。 */
    default Path dataPacks() {
        throw new UnsupportedOperationException();
    }

    /** バニラの入れ物の枠に、アイテムを入れる。1.16.5 以前には /item が無いので、ターゲットの側で実装する。 */
    default void putItem(BlockPosition pos, int slot, String item, int count) {
        command("item replace block " + TckWand.words(pos) + " container." + slot + " with " + item + " " + count);
    }

    /** そのバイオームに自然に湧く動物。例: {@code minecraft:cow 8 4-4}（重み、数の下限と上限）。独自の生き物を登録できるターゲットだけが実装する。 */
    default List<String> spawns(BlockPosition pos) {
        throw new UnsupportedOperationException();
    }

    /** 飛んでいる弾の、足元の位置。独自の弾を登録できるターゲットだけが実装する。 */
    default List<Position> projectiles() {
        throw new UnsupportedOperationException();
    }

    /** そのバイオームに自然に湧く動物。まわりのバイオームを変えて調べる。{@code /fillbiome} の無い 1.19.2 以前では、ターゲットの側で実装する。知らない名前なら空。 */
    default List<String> spawnsIn(String biome, BlockPosition pos) {
        command("fillbiome " + TckWand.words(BlockPosition.of(pos.x() - 8, pos.y() - 8, pos.z() - 8)) + " "
                + TckWand.words(BlockPosition.of(pos.x() + 8, pos.y() + 8, pos.z() + 8)) + " " + biome);
        return spawns(pos);
    }

    /** このブロックにいる動物の、当たり判定の幅と高さ、足元の位置。いなければ空文字。独自の生き物を登録できるターゲットだけが実装する。 */
    default String body(BlockPosition pos) {
        throw new UnsupportedOperationException();
    }

    /** このブロックにいる動物が、いまの場所に自然に湧けるかを、300 回調べる。 @return {@code all}、{@code some}、{@code none} */
    default String spawnable(BlockPosition pos) {
        throw new UnsupportedOperationException();
    }

    /** ワールドができてから過ぎた tick。昼の時刻と違い、命令で変わらない。 */
    default long gameTime() {
        throw new UnsupportedOperationException();
    }

    /** 平らなワールドの、地面のすぐ上の高さ。世界の底が 0 の 1.17 以前では、ターゲットの側で変える。 */
    default int ground() {
        return -60;
    }

    /** ブロックを置ける、いちばん上の高さ。1.17 以前では、ターゲットの側で変える。 */
    default int top() {
        return 319;
    }

    boolean isLoaded(BlockPosition pos);

    // ここから 6 つは、TckEquipment が使う。装備の力か、エンチャントを使えるターゲットだけが実装する

    /** ブロックの場所にいる生き物に持たせる。 @param slot ゲームの列挙の値の名前。どの版でも同じ */
    default void equip(BlockPosition pos, String slot, CrossItemStack stack) {
        throw new UnsupportedOperationException();
    }

    default CrossItemStack equipped(BlockPosition pos, String slot) {
        throw new UnsupportedOperationException();
    }

    /** ブロックの場所にいる生き物の、体力と最大の体力と、付けた名前。例: {@code 40.0/44.0 Elite} */
    default String living(BlockPosition pos) {
        throw new UnsupportedOperationException();
    }

    default void setHealth(BlockPosition pos, float health) {
        throw new UnsupportedOperationException();
    }

    /** 近くの経験値の玉を取り除いて、重なりを除いた値を小さい順に返す。 */
    default List<Integer> takeExperience(BlockPosition pos) {
        throw new UnsupportedOperationException();
    }

    /** 土地を守る MOD と同じように、このブロックを壊すイベントを取り消す。 @param pos null なら、やめる */
    default void protect(BlockPosition pos) {
        throw new UnsupportedOperationException();
    }

    /** その場所のチャンクを読み込んで tick の対象にするか、手を離す。1.12.2 は、手を離すまで、一度読み込んだチャンクを外さない。 */
    void force(BlockPosition pos, boolean forced);

    /** 手のアイテムで、向きを変えて、ブロックの面を右クリックする。 */
    void rightClick(BlockPosition pos, Direction face, float yaw, float pitch);

    /** ゲームのブロックの状態。例: {@code minecraft:furnace[facing=north,lit=false]} */
    String stateAt(BlockPosition pos);

    /**
     * 当たり判定の箱（1 辺を 16 とした座標）と、隣のブロックの面を隠すか、中に入ると息が詰まるか。
     * 例: {@code [6,6,6 10,10,10] hides=false suffocates=false}
     */
    default String shapeAt(BlockPosition pos) {
        throw new UnsupportedOperationException();
    }

    /** 利き手の道具で壊す。 */
    void breakBlock(BlockPosition pos);

    /** 利き手の道具で地上から掘るときの、1 tick に進む割合。性能がデータで決まる道具を登録できるターゲットだけが実装する。 */
    default float breakProgress(BlockPosition pos) {
        throw new UnsupportedOperationException();
    }

    /** 近くに落ちているアイテムを、ワールドから取り除いて返す。 */
    List<CrossItemStack> takeDrops(BlockPosition pos);

    /** @param side null なら、面を指定しない */
    Optional<TckPort> port(BlockPosition pos, Direction side);

    /** 口の覚え書きを持つ MOD と同じ方法で、無効になったときの知らせを受ける。 */
    void onPortInvalidated(BlockPosition pos, Direction side, Runnable listener);

    /** 実際のクライアントで入っているプレイヤー。 */
    TckPlayer player(String name);

    /** もう 1 人のプレイヤーを作る。サバイバルで、持ち物は空。 */
    TckPlayer join(String name);

    /** {@link TckLiving} の手順を動かせるか。true なら、そこで使うメソッドをすべて実装する。 */
    default boolean checksLiving() {
        return false;
    }

    /** {@link #join} と同じプレイヤーを、ネザーに作る。 */
    default TckPlayer joinNether(String name) {
        throw new UnsupportedOperationException();
    }

    /** 実際のクライアントのプレイヤーを、ネザーの岩盤の上へ移す。乗り物からは降りる。 */
    default void toNether(String name) {
        command("execute in minecraft:the_nether run tp " + name + " 8.5 128 8.5");
    }

    default void toOverworld(String name, Position feet) {
        command("execute in minecraft:overworld run tp " + name + " " + feet.x() + " " + feet.y() + " " + feet.z());
    }

    /**
     * 名前空間が namespace のもの。すべてのレジストリ、ブロックとアイテムのタグ、レシピを、並べ替えて返す。
     * MOD の検査を動かすターゲットだけが実装する。
     */
    default List<String> registered(String namespace) {
        throw new UnsupportedOperationException();
    }

    /** ブロックの出す光の、その場所での明るさ。空の光は含まない。 */
    default int blockLight(BlockPosition pos) {
        throw new UnsupportedOperationException();
    }

    /** {@link #ores} のワールドの種。 */
    default long oreSeed() {
        throw new UnsupportedOperationException();
    }

    /** 石の上に草ブロックを 1 段だけ敷いた平らなワールドの、(0, 0) からの 1 辺 chunks 個のチャンクを作り、指定したブロックのある場所をすべて返す。 */
    default Set<BlockPosition> ores(String block, int chunks) {
        throw new UnsupportedOperationException();
    }

    /** ここからの ticks 回の tick を、待たずに続けて進める。MOD の検査を動かすターゲットだけが実装する。 */
    default void fastForward(int ticks) {
        throw new UnsupportedOperationException();
    }

    /** エネルギーの口。扱いは {@link #port} と同じ。 */
    Optional<TckEnergyPort> energyPort(BlockPosition pos, Direction side);

    void onEnergyPortInvalidated(BlockPosition pos, Direction side, Runnable listener);

    /** 利き手の道具で、クリエイティブモードで壊す。 */
    default void breakBlockInCreative(BlockPosition pos) {
        throw new UnsupportedOperationException();
    }

    /** 液体の口。扱いは {@link #port} と同じ。 */
    default Optional<TckFluidPort> fluidPort(BlockPosition pos, Direction side) {
        throw new UnsupportedOperationException();
    }

    default void onFluidPortInvalidated(BlockPosition pos, Direction side, Runnable listener) {
        throw new UnsupportedOperationException();
    }

    /** ほかの MOD の取り引きの途中で行い、取り消す。取り引きの無いローダーでは何もしない。 */
    void inTransaction(Runnable action);

    /**
     * 入れ子の取り引きの取り消しと確定を、アイテムとエネルギーと液体を混ぜて調べる。取り引きの無いローダーでは何もしない。中身は変わる。
     *
     * @param pos 5 個の枠があり、エネルギーと 1 つのタンクは空のブロック
     */
    void checkTransactions(BlockPosition pos, Direction first, Direction second);
}
