package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.entity.EntityClassification;
import net.minecraft.world.biome.MobSpawnInfo;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.world.BiomeLoadingEvent;
import net.reiga7953.crossforge2.spi.MobFactory;

import java.util.Collection;

/** 生き物の自然の湧き。 */
final class MobSpawns {
    private MobSpawns() {
    }

    static void listen(Collection<MobKind> kinds) {
        MinecraftForge.EVENT_BUS.addListener((BiomeLoadingEvent event) -> {
            for (MobKind kind : kinds) {
                for (MobFactory.Spawn spawn : kind.factory.spawns()) {
                    if (Habitats.contains(spawn.habitat(), event.getCategory())) {
                        event.getSpawns().addSpawn(EntityClassification.CREATURE, new MobSpawnInfo.Spawners(kind.type, spawn.weight(), spawn.min(), spawn.max()));
                    }
                }
            }
        });
    }
}
