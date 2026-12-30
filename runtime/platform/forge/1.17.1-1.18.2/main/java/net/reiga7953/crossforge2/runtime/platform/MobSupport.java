package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.biome.MobSpawnSettings;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.event.world.BiomeLoadingEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.reiga7953.crossforge2.api.Side;
import net.reiga7953.crossforge2.spi.MobBackend;
import net.reiga7953.crossforge2.spi.MobFactory;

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
        modBus.addGenericListener(EntityType.class, (RegistryEvent.Register<EntityType<?>> event) ->
                MOBS.kinds.forEach((id, kind) -> Registration.register(event.getRegistry(), id, kind.create(id))));
        modBus.addListener((EntityAttributeCreationEvent event) -> MOBS.kinds.values().forEach(kind -> event.put(kind.type, VersionedMob.attributes(kind.factory))));
        MinecraftForge.EVENT_BUS.addListener(MobSupport::onBiome);
        if (PlatformEnvironment.side() == Side.CLIENT) {
            Client.listen(modBus);
        }
    }

    private static void onBiome(BiomeLoadingEvent event) {
        for (MobKind kind : MOBS.kinds.values()) {
            for (MobFactory.Spawn spawn : kind.factory.spawns()) {
                if (Habitats.contains(spawn.habitat(), event.getCategory())) {
                    event.getSpawns().addSpawn(MobCategory.CREATURE, new MobSpawnSettings.SpawnerData(kind.type, spawn.weight(), spawn.min(), spawn.max()));
                }
            }
        }
    }

    /** 専用サーバーでは読み込まれない。 */
    private static final class Client {
        static void listen(IEventBus modBus) {
            modBus.addListener((EntityRenderersEvent.RegisterRenderers event) -> MOBS.kinds.values()
                    .forEach(kind -> event.registerEntityRenderer(kind.type, context -> new CrossForgeMobRenderer(context, kind.factory))));
        }
    }
}
