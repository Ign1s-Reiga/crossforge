package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.world.entity.EntityType;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.reiga7953.crossforge2.api.Side;
import net.reiga7953.crossforge2.spi.ProjectileBackend;

import java.util.Optional;

/** 飛んでいく弾を、ゲームに登録する。 */
final class ProjectileSupport {
    private static final PlatformProjectiles PROJECTILES = new PlatformProjectiles();

    private ProjectileSupport() {
    }

    static Optional<ProjectileBackend> backend() {
        return Optional.of(PROJECTILES);
    }

    static void listen(IEventBus modBus) {
        modBus.addGenericListener(EntityType.class, (RegistryEvent.Register<EntityType<?>> event) ->
                Registration.register(event.getRegistry(), PlatformProjectiles.ID, PROJECTILES.create()));
        if (PlatformEnvironment.side() == Side.CLIENT) {
            ClientProjectiles.listen(modBus, PROJECTILES);
        }
    }
}
