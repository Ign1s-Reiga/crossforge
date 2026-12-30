package net.reiga7953.crossforge2.api.world;

import net.reiga7953.crossforge2.api.Requires;

import java.util.Optional;
import java.util.UUID;

/**
 * プレイヤーへの窓口。イベント 1 回の範囲でだけ有効で、保持してはいけない。
 * 位置や速さに、無限大や NaN は渡せない。
 */
public interface CrossPlayer {
    UUID uuid();

    String name();

    Position position();

    /**
     * この場所のブロックを、このプレイヤーが置いたり壊したりしてよいか。サーバー側で呼ぶ。
     * アドベンチャーモードとスペクテイターモード、スポーン地点の保護、ワールドの境界の外では false。
     * アドベンチャーモードでは、置ける場所や壊せるブロックの決まったアイテムを持っていても false。
     * ほかの MOD が作る保護区域は調べない。
     */
    @Requires("player.actions")
    boolean mayEdit(BlockPosition pos);

    /**
     * 5 ブロック以内で見ているブロック。無いか、その間に読み込まれていない場所があれば空。クライアント側でも使える。
     *
     * @param fluids true なら、水源と溶岩源にも当たる。流れている水と溶岩には当たらない
     */
    @Requires("player.actions")
    Optional<BlockHit> lookedAtBlock(boolean fluids);

    /**
     * 目から、見ている向きに進んだ位置。途中のブロックは調べない。クライアント側でも使える。
     *
     * @param distance 進むブロックの数。0 から 256。0 なら目の位置
     */
    @Requires("player.actions")
    Position pointInSight(double distance);

    /**
     * 速さを変える。足すのではなく、この値に置き換える。サーバー側で呼ぶ。クライアント側で呼んでも何も起きない。
     * 単位は 1 tick に進むブロックの数で、それぞれ -3.9 から 3.9。
     */
    @Requires("player.actions")
    void launch(double x, double y, double z);

    /**
     * 同じ次元の、読み込まれている場所に移す。乗り物からは降ろし、動いている速さと、落下した距離を 0 にする。サーバー側で呼ぶ。
     *
     * @param feet 足元の位置
     * @return 移したら true。クライアント側、読み込まれていない場所、ワールドの高さか境界の外、立った体がブロックなどに重なる場所、
     *         死んだか眠っているプレイヤーでは、何もせずに false
     */
    @Requires("player.actions")
    boolean teleport(Position feet);

    /**
     * 画面の下の方に、短い時間だけ文字を出す。サーバー側で呼ぶ。クライアント側で呼んでも何も出ない。
     *
     * @param key  翻訳キー。文字は、見る人の言語で表示される
     * @param args 翻訳の {@code %s} に入れる値。文字列か整数
     */
    @Requires("player.actions")
    void showMessage(String key, Object... args);

    /**
     * 手に持って置いたときと同じ決まりで、ブロックを置く。サーバー側で呼ぶ。手に持っているアイテムは調べず、減らさない。
     * 場所は、{@code hit} のブロックが草や雪のように置き換えてよいものならその場所、そうでなければ {@code hit.side()} の隣。
     * 置いた音が鳴る。
     *
     * @return 置いた場所。{@link #mayEdit} が false の場所、置き換えられないブロックのある場所、生き物の体に重なる場所、
     *         読み込まれていない場所、クライアント側では、何もせずに空
     */
    @Requires("player.actions")
    Optional<BlockPosition> placeBlock(BlockHit hit, CrossBlockState state);
}
