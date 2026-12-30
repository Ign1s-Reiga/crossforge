package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent;
import net.neoforged.neoforge.registries.RegisterEvent;
import net.reiga7953.crossforge2.api.Side;
import net.reiga7953.crossforge2.spi.MobBackend;

import java.util.Optional;

/** 独自の生き物を、ゲームに登録する。 */
final class MobSupport {
    private static final PlatformMobs MOBS = new PlatformMobs();

    private MobSupport() {
    }

    static Optional<MobBackend> backend() {
        return Optional.of(MOBS);
    }

    static void listen(IEventBus modBus) {
        modBus.addListener((RegisterEvent event) -> event.register(Registries.ENTITY_TYPE,
                helper -> MOBS.kinds.forEach((id, kind) -> helper.register(Locations.of(id), kind.create(id)))));
        modBus.addListener((EntityAttributeCreationEvent event) -> MOBS.kinds.values().forEach(kind -> event.put(kind.type, VersionedMob.attributes(kind.factory))));
        // 湧く条件は、個体が見る。登録しないと、NeoForge が起動のたびに ERROR を書く
        modBus.addListener((RegisterSpawnPlacementsEvent event) -> MOBS.kinds.values().forEach(kind -> event.register(kind.type, SpawnPlacementTypes.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, (type, level, reason, pos, random) -> true, RegisterSpawnPlacementsEvent.Operation.REPLACE)));
        if (PlatformEnvironment.side() == Side.CLIENT) {
            ClientMobs.listen(modBus, MOBS);
        }
    }
}
