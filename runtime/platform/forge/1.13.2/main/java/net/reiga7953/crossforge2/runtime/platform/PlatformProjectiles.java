package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.entity.EntityType;
import net.minecraft.util.math.Vec3d;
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
        type = EntityType.Builder.create(CrossForgeProjectile.class, CrossForgeProjectile::new).tracker(64, 20, true).build("snowball");
        return type;
    }

    @Override
    public boolean launch(CrossWorld world, Position from, double x, double y, double z, int ticks, Consumer<Core> init) {
        World level = ((PlatformWorld) world).level();
        Vec3d at = new Vec3d(from.x(), from.y(), from.z());
        for (int i = 0; i <= ticks; i++) {
            if (!CrossForgeProjectile.isTicking(level, at)) {
                return false;
            }
            at = at.add(x, y, z);
        }
        CrossForgeProjectile projectile = new CrossForgeProjectile(level);
        projectile.setPosition(from.x(), from.y(), from.z());
        projectile.motionX = x;
        projectile.motionY = y;
        projectile.motionZ = z;
        init.accept(projectile.core);
        projectile.syncKind();
        return level.spawnEntity(projectile);
    }
}
