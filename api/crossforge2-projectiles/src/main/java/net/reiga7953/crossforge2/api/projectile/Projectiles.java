package net.reiga7953.crossforge2.api.projectile;

import net.reiga7953.crossforge2.api.Handle;
import net.reiga7953.crossforge2.api.Requires;
import net.reiga7953.crossforge2.api.world.CrossWorld;
import net.reiga7953.crossforge2.api.world.Position;

/**
 * 飛んでいく弾の API の入口。{@code ctx.module(Projectiles.class)} で取得する。
 *
 * <p>弾は、まっすぐ同じ速さで飛び、ぶつかる形のあるブロックに当たると消える。生き物、水、草花は通り抜ける。
 * 飛んでいる間に保存されると、次に読み込まれたときに続きを飛ぶ。
 */
public interface Projectiles {
    /** 弾の種類を登録する。{@code ModInitializer.onInitialize} の中で呼ぶ。 */
    @Requires("projectile")
    Handle<CrossProjectileType> projectile(String path, ProjectileDef def);

    /**
     * 弾を 1 つ出す。サーバー側で呼ぶ。
     *
     * @param from 出す場所。ブロックの形の中から出すと、そのブロックに当たる
     * @param x    1 tick に進む距離。{@code y} と {@code z} と合わせた長さは 2 まで
     * @param init ワールドに入れる前に 1 回呼ぶ処理。値はここで入れる
     * @return 出したら true。寿命いっぱい飛んだ先までのどこかのチャンクが動いていないときと、クライアント側では、何もせず false
     */
    @Requires("projectile")
    boolean launch(CrossWorld world, CrossProjectileType type, Position from, double x, double y, double z, ProjectileHandler init);
}
