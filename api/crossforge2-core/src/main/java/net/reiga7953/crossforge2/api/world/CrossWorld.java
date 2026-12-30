package net.reiga7953.crossforge2.api.world;

import net.reiga7953.crossforge2.api.Handle;
import net.reiga7953.crossforge2.api.Id;
import net.reiga7953.crossforge2.api.Requires;

import java.util.Optional;

/**
 * ワールドへの窓口。イベント 1 回の範囲でだけ有効で、保持してはいけない。
 */
public interface CrossWorld {
    /** 論理クライアント側のワールドかどうか。 */
    boolean isClient();

    /** 周囲の全プレイヤーに再生する。サーバー側で呼ぶ。クライアント側で呼んでも何も鳴らない。 */
    @Requires("sound.play")
    void playSound(Position pos, Handle<CrossSound> sound, SoundCategory category, float volume, float pitch);

    /** ブロックの状態。読み込まれていない場所なら空。読み込みは起こさない。 */
    @Requires("block.state")
    Optional<CrossBlockState> blockState(BlockPosition pos);

    /**
     * ブロックを置き換えるか、状態を変える。サーバー側で呼ぶ。
     *
     * @return 変わったら true。クライアント側、読み込まれていない場所、すでに同じ状態のときは何もせずに false
     */
    @Requires("block.state")
    boolean setBlockState(BlockPosition pos, CrossBlockState state);

    /**
     * その場所のブロックが、隣から受けているレッドストーンの強さ。0 から 15。サーバー側で呼ぶ。
     * 読み込みは起こさない。読み込まれていない場所と、そこを調べないと分からない向きは 0 とみなす。
     */
    @Requires("world.redstone")
    int redstonePower(BlockPosition pos);

    /**
     * {@link #redstonePower(BlockPosition)} のうち、side 側の隣から受けている分だけ。
     * 面ごとに信号を出し入れするブロックが、自分の出した信号を拾わないために使う。
     */
    @Requires("world.redstone")
    int redstonePower(BlockPosition pos, Direction side);

    /**
     * 色の付いた粉。32 ブロック以内のプレイヤーに見える。サーバー側で呼ぶ。クライアント側で呼んでも何も出ない。
     * 近くの全員に通信が届くので、1 つの設備から出すのは 10 tick に 1 回までにする。
     *
     * @param rgb    色。0xRRGGBB
     * @param count  粒の数。1 から 16
     * @param spread 中心から散らばる距離の目安。0 から 8 ブロック
     */
    @Requires("particle.dust")
    void showDust(Position center, int rgb, int count, double spread);

    /**
     * 水源か溶岩源を、バケツと同じ決まりで置く。草や雪は置き換わり、水を含められるブロックには、ブロックを残して水が入る。
     * 置いた音が鳴る。サーバー側で呼ぶ。だれが置くのかは調べないので、先に {@link CrossPlayer#mayEdit} を調べる。
     *
     * @param fluid {@code minecraft:water} か {@code minecraft:lava}
     * @return 置いたら true。クライアント側、読み込まれていない場所、置けないブロックのある場所、すでに同じ液体の源がある場所、
     *         水が蒸発する次元の水では、何もせずに false
     */
    @Requires("world.fluid")
    boolean placeFluid(BlockPosition pos, Id fluid);

    /**
     * 水か溶岩を取り除く。源も、流れているものも取り除く。水を含むブロックからは、ブロックを残して水だけを抜く。
     * サーバー側で呼ぶ。だれが取り除くのかは調べないので、先に {@link CrossPlayer#mayEdit} を調べる。
     *
     * @return 取り除いたら true。クライアント側、読み込まれていない場所、水も溶岩も無い場所、海草のように水と切り離せないものでは、
     *         何もせずに false
     */
    @Requires("world.fluid")
    boolean removeFluid(BlockPosition pos);

    /**
     * 骨粉を 1 回使ったのと同じだけ育てる。粒子と音は出ない。どれだけ伸びるかは、バニラの乱数で決まる。サーバー側で呼ぶ。
     *
     * @return 骨粉が効いたら true。効かないもの、育ちきったもの、骨粉が外れたとき、読み込まれていない場所、クライアント側では false。
     *         苗木は、木になる場所が無くて何も変わらなくても true になることがある
     */
    @Requires("world.grow")
    boolean grow(BlockPosition pos);

    /** 始まってからの時刻。1 日は 24,000 で、割った余りの 0 が朝の 6 時、18,000 が真夜中。どの次元でもオーバーワールドの時刻を返す。 */
    @Requires("world.sky")
    long dayTime();

    /** ワールドが動いた tick の数。{@link #dayTime} と違って戻らず、時刻を変えるコマンドの影響も受けない。どの次元でも同じ値。 */
    @Requires("world.time")
    long gameTime();

    /**
     * その場所の真上が空まで開いているか。昼と夜の無い次元（ネザーとエンドなど）と、読み込まれていない場所では false。
     * 光を通すガラスは開いているとみなす。葉や水の下がどうなるかは、ゲームの版で違う。
     */
    @Requires("world.sky")
    boolean canSeeSky(BlockPosition pos);

    /** 雨か雷雨か。場所によらないので、砂漠でも true になる。昼と夜の無い次元では false。 */
    @Requires("world.sky")
    boolean isRaining();

    /**
     * ワールドの種。サーバー側だけで使える。
     *
     * @throws IllegalStateException クライアント側で呼んだ場合。クライアントは種を知らない
     */
    @Requires("world.sky")
    long seed();

    /**
     * ブロックを壊し、鉄のツルハシで壊したのと同じものを落とす。経験値は出ない。壊した音と粒子が出る。
     * サーバー側で呼ぶ。だれが壊すのかは調べないので、プレイヤーの操作なら、先に {@link CrossPlayer#mayEdit} を調べる。
     *
     * @return 壊したら true。クライアント側、読み込まれていない場所、空気、液体、岩盤のように壊せないブロックでは、何もせずに false
     */
    @Requires("world.break")
    boolean breakBlock(BlockPosition pos);
}
