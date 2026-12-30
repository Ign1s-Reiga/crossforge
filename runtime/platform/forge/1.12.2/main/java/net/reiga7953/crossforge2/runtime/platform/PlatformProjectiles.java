package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.registry.EntityEntry;
import net.minecraftforge.fml.common.registry.EntityEntryBuilder;
import net.reiga7953.crossforge2.api.Id;
import net.reiga7953.crossforge2.api.world.CrossWorld;
import net.reiga7953.crossforge2.api.world.Position;
import net.reiga7953.crossforge2.spi.ProjectileBackend;

import java.util.function.Consumer;

/** 弾をワールドに出す。ゲームに登録する種類は 1 つだけ。 */
public final class PlatformProjectiles implements ProjectileBackend {
    /** 追跡は 64 ブロック。まっすぐ飛ぶだけなので、位置は 1 秒に 1 回で足りる。 */
    @SubscribeEvent
    public void onRegister(RegistryEvent.Register<EntityEntry> event) {
        Id id = Id.of("crossforge2", "projectile");
        event.getRegistry().register(EntityEntryBuilder.create().entity(CrossForgeProjectile.class).id(NativeValues.location(id), 0)
                .name(NativeValues.translationKey(id)).tracker(64, 20, true).build());
    }

    @Override
    public boolean launch(CrossWorld world, Position from, double x, double y, double z, int ticks, Consumer<Core> init) {
        World level = ((PlatformWorld) world).world();
        Vec3d at = new Vec3d(from.x(), from.y(), from.z());
        for (int i = 0; i <= ticks; i++) {
            if (!CrossForgeProjectile.isTicking(level, at)) {
                return false;
            }
            at = at.addVector(x, y, z);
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
