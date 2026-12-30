package net.reiga7953.crossforge2.api.projectile;

/** 弾 1 つへの処理。 */
@FunctionalInterface
public interface ProjectileHandler {
    void handle(CrossProjectile projectile);
}
