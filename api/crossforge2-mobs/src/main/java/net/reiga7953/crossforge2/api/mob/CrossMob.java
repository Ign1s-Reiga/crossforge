package net.reiga7953.crossforge2.api.mob;

import net.reiga7953.crossforge2.api.Requires;
import net.reiga7953.crossforge2.api.blockentity.DataField;
import net.reiga7953.crossforge2.api.entity.CrossLiving;
import net.reiga7953.crossforge2.api.item.CrossItemStack;
import net.reiga7953.crossforge2.api.world.CrossPlayer;
import net.reiga7953.crossforge2.api.world.CrossWorld;
import net.reiga7953.crossforge2.api.world.Position;

import java.util.Optional;

/** 独自の生き物 1 体への窓口。処理 1 回の範囲でだけ有効で、保持してはいけない。サーバー側にだけある。 */
public interface CrossMob {
    CrossMobType type();

    CrossLiving living();

    CrossWorld world();

    /** @param field {@link MobDef#data} に渡したものと同じ実体 */
    <T> T get(DataField<T> field);

    /** @param value {@code synced()} を付けた文字列は 64 文字まで */
    <T> void set(DataField<T> field, T value);

    /** 負なら、大人になるまでの tick。正なら、次に繁殖できるまでの tick。 */
    int age();

    /** @param ticks 子にするなら負。バニラの子は -24,000 */
    void setAge(int ticks);

    /** 名札で名前を付けられているか。 */
    boolean hasCustomName();

    /** 足元に、このスタックの写しを落とす。空なら何もしない。 */
    void drop(CrossItemStack stack);

    /** 何も落とさず、死んだことにもせずに消す。 */
    void remove();

    /** 生きていて、間に壁が無く、攻撃してよい相手か。クリエイティブモードと観戦の人、難易度がピースフルのときの人には false。距離は、呼ぶ側が決める。 */
    @Requires("mob.combat")
    boolean canAttack(CrossLiving target);

    /**
     * 殴る。鎧で減り、殴られた相手の {@link CrossLiving#attacker} はこの生き物になる。届くかと、間隔をあけるかは、呼ぶ側が決める。
     *
     * @param amount 0 より大きく 1,000 以下
     * @return 実際に減った体力。数え方は {@link CrossLiving#damage} と同じ
     */
    @Requires("mob.combat")
    float strike(CrossLiving target, float amount);

    /**
     * そこへ歩く。着いたら、そこで待つ。次の指示まで続き、{@link MobDef#behaviors} より優先する。{@link MobBehavior#SWIM} だけは続ける。
     * 指示は保存されないので、読み込まれたあとは出し直す。同じ場所を毎 tick 渡してもよい。
     *
     * @param speed {@link MobDef#speed} への倍率。0 から 4
     */
    @Requires("mob.orders")
    void walkTo(Position feet, double speed);

    /** 次の指示まで、その場で止まる。 */
    @Requires("mob.orders")
    void stay();

    /** 指示をやめ、{@link MobDef#behaviors} に任せる。読み込まれた直後も、この状態。 */
    @Requires("mob.orders")
    void roam();

    /** その段の体が、いまの場所でブロックに当たらないか。段を上げる前に確かめる。{@link MobDef#stages} を使う生き物だけ。 */
    @Requires("mob.stages")
    boolean hasRoom(int stage);

    /**
     * 乗せる。だれを乗せてよいかは、呼ぶ側が決める。{@link MobDef#rideable} を使う大人だけ。
     * 空中で降りた人は、着地するまで（最長 200 tick）、落下のダメージを受けない。
     *
     * @return ほかのものが乗っている、その人が地面に立っていない、しゃがんでいる、降りてから 3 秒たっていない、
     *         背の上に 1.7 ブロックの空きが無いなら、何もせずに false
     */
    @Requires("mob.ride")
    boolean mount(CrossPlayer player);

    /** 乗っている人。 */
    @Requires("mob.ride")
    Optional<CrossPlayer> rider();
}
