package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.entity.EntityClassification;
import net.minecraft.entity.EntityType;
import net.minecraft.world.World;
import net.reiga7953.crossforge2.api.Id;
import net.reiga7953.crossforge2.api.world.CrossWorld;
import net.reiga7953.crossforge2.api.world.Position;
import net.reiga7953.crossforge2.spi.ProjectileBackend;

import java.util.function.Consumer;

/** 弾をワールドに出す。ゲームに登録する種類は 1 つだけ。 */
final class PlatformProjectiles implements ProjectileBackend {
    static final Id ID = Id.of("crossforge2", "projectile");

    /** ゲームに登録するまでは null。 */
    EntityType<CrossForgeProjectile> type;

    /** 追跡は 64 ブロック。まっすぐ飛ぶだけなので、位置は 1 秒に 1 回で足りる。build の名前は、データ変換の確認にだけ使われる。 */
    EntityType<CrossForgeProjectile> create() {
        type = EntityType.Builder.<CrossForgeProjectile>of(CrossForgeProjectile::new, EntityClassification.MISC)
                .sized(0.25f, 0.25f).fireImmune().clientTrackingRange(4).updateInterval(20).build("snowball");
        return type;
    }

    @Override
    public boolean launch(CrossWorld world, Position from, double x, double y, double z, int ticks, Consumer<Core> init) {
        World level = ((PlatformWorld) world).level();
        for (int i = 0; i <= ticks; i++) {
            if (!CrossForgeProjectile.isTicking(level, from.x() + x * i, from.z() + z * i)) {
                return false;
            }
        }
        CrossForgeProjectile projectile = new CrossForgeProjectile(type, level);
        projectile.setPos(from.x(), from.y(), from.z());
        projectile.setDeltaMovement(x, y, z);
        init.accept(projectile.core);
        projectile.syncKind();
        return level.addFreshEntity(projectile);
    }
}
