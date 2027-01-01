package net.reiga7953.crossforge2.spi;

import net.reiga7953.crossforge2.api.item.CrossItemStack;
import net.reiga7953.crossforge2.api.world.CrossPlayer;
import net.reiga7953.crossforge2.api.world.CrossWorld;

import java.util.Optional;
import java.util.UUID;

/** {@link MobCore} から見た、ゲームの中の実体。backend が作る。 */
public interface MobHost {
    EntityBackend.LivingHost living();

    CrossWorld world();

    /** 負なら子、正なら次に繁殖できるまで。バニラの年齢と同じ。 */
    int age();

    void setAge(int ticks);

    boolean hasCustomName();

    /** {@link MobCore#synced} の結果が変わった。見えているクライアントに、この tick の終わりに送る。 */
    void syncedChanged();

    /** 足元に落とす。1 つの枠に収まる数で渡す。 */
    void drop(CrossItemStack stack);

    /** 何も落とさず、死んだことにもせずに消す。 */
    void remove();

    /** 間に壁が無く、攻撃してよい相手か。生きているものにだけ呼ぶ。 */
    boolean canAttack(EntityBackend.LivingHost target);

    /** この生き物が殴ったダメージを与える。 */
    void strike(EntityBackend.LivingHost target, float amount);

    /** 体力の最大を変える。いまの体力がそれを超えていれば、下げる。チャンクを作るスレッドから呼ばれることがある。 */
    void setMaxHealth(double max);

    /** 足元を (dx, dy, dz) ずらした、この大きさの体が、ブロックに当たらないか。 */
    boolean hasRoom(double dx, double dy, double dz, double width, double height);

    /** 乗せる。@param player 同じワールドで、地面に立っていなければ false */
    boolean mount(CrossPlayer player);

    Optional<CrossPlayer> rider();

    /** この人が次に着地したときの、落下のダメージを無くす。@return まだ空中なら true。同じワールドにいないか、地面、水、乗り物の上なら false */
    boolean softenFall(UUID player);
}
