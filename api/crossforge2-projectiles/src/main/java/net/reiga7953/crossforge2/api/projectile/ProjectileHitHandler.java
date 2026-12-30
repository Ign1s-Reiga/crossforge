package net.reiga7953.crossforge2.api.projectile;

import net.reiga7953.crossforge2.api.world.BlockHit;

/** 弾がブロックに当たったときの処理。 */
@FunctionalInterface
public interface ProjectileHitHandler {
    /** @param hit 当たったブロックと面 */
    void hit(CrossProjectile projectile, BlockHit hit);
}
