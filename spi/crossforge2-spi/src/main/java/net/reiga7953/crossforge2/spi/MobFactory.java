package net.reiga7953.crossforge2.spi;

import net.reiga7953.crossforge2.api.Id;
import net.reiga7953.crossforge2.api.mob.MobBehavior;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.IntUnaryOperator;

/** 生き物の種類 1 つの定義。crossforge2-runtime-common が作る。どのスレッドから読んでもよい。 */
public interface MobFactory {
    /** 1 体ごとに呼ぶ。チャンクを作るスレッドから呼ばれることがあり、この中ではワールドにも MOD の処理にも触れない。 */
    MobCore create(MobHost host);

    /** 大人の体の、段を掛ける前の幅。 */
    double width();

    /** 大人の体の、段を掛ける前の高さ。 */
    double height();

    /** 生まれたときの、体力の最大。 */
    double health();

    double speed();

    /** 優先する順。 */
    List<MobBehavior> behaviors();

    /** 餌。{@code CrossItemStack.itemId()} と同じ形で、1.12.2 ではメタデータ値が付くことがある。 */
    Set<Id> food();

    /** 決めていなければ空。バニラの初めの音のままにする。 */
    Optional<Id> sound(Sound kind);

    /** この種類の、自然の湧き。バイオームに足すファイルを生成器が書くターゲットでは、使わない。 */
    List<Spawn> spawns();

    /**
     * 自然に湧いてよいか。バニラの動物が湧ける所なら、ground に草のブロック、light に 15 を渡す。
     *
     * @param ground 足の下のブロック
     * @param random 上限を渡すと、0 からその手前までの乱数を返す
     */
    boolean maySpawn(Id ground, int light, IntUnaryOperator random);

    /**
     * いまの体。サーバーとクライアントが同じ結果になるように、送る文字列だけから決める。
     *
     * @param synced {@link #texture} と同じ
     */
    Body body(String synced);

    /** 段を掛ける前の、影の半径（ブロック）。 */
    float shadow();

    /** @param synced {@link MobCore#synced} が返し、クライアントに届いたもの。壊れていてもよい */
    Id texture(String synced);

    /** モデルの頂点を、足元を原点にして書く。4 つで四角形 1 枚。外から見て反時計回り。クライアントだけで呼ぶ。 */
    void draw(MobPose pose, VertexSink out);

    enum Sound { AMBIENT, HURT, DEATH }

    /**
     * @param habitat 湧く場所。{@code plains}、{@code mountains}、{@code snowy} のどれか
     * @param rarity  選ばれたうち、この数に 1 回だけ湧く。{@link #maySpawn} が見る
     */
    record Spawn(String habitat, int weight, int min, int max, int rarity) {
    }

    /**
     * 大人の体。
     *
     * @param scale {@link #width} と {@link #height} への倍率。段が無ければ 1
     * @param seat  乗る人が座る高さ。足元から、段を掛けたもの。乗れなければ 0
     */
    record Body(double width, double height, double scale, double seat) {
    }
}
