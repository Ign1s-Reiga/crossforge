package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.phys.Vec3;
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

    /** 追跡は 64 ブロック。まっすぐ飛ぶだけなので、位置は 1 秒に 1 回で足りる。 */
    EntityType<CrossForgeProjectile> create() {
        type = ProjectileTypes.build(ID, EntityType.Builder.<CrossForgeProjectile>of(CrossForgeProjectile::new, MobCategory.MISC)
                .sized(0.25f, 0.25f).fireImmune().clientTrackingRange(4).updateInterval(20));
        return type;
    }

    @Override
    public boolean launch(CrossWorld world, Position from, double x, double y, double z, int ticks, Consumer<Core> init) {
        ServerLevel level = (ServerLevel) ((PlatformWorld) world).level();
        Vec3 start = new Vec3(from.x(), from.y(), from.z());
        Vec3 step = new Vec3(x, y, z);
        Vec3 at = start;
        for (int i = 0; i <= ticks; i++) {
            if (!CrossForgeProjectile.isTicking(level, at)) {
                return false;
            }
            at = at.add(step);
        }
        CrossForgeProjectile projectile = new CrossForgeProjectile(type, level);
        projectile.setPos(start);
        projectile.setDeltaMovement(step);
        init.accept(projectile.core());
        projectile.syncKind();
        return level.addFreshEntity(projectile);
    }
}
