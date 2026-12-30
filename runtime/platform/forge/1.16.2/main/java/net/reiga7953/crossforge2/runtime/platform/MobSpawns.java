package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.entity.EntityClassification;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.biome.MobSpawnInfo;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.world.WorldEvent;
import net.reiga7953.crossforge2.spi.MobFactory;

import java.util.Collection;

/**
 * 生き物の自然の湧き。BiomeLoadingEvent は 1.16.3 からで、この版のバイオームは変えられない。
 * 時間で湧くときに、一覧に足す。チャンクを作るときの群れには効かない。
 */
final class MobSpawns {
    private MobSpawns() {
    }

    static void listen(Collection<MobKind> kinds) {
        MinecraftForge.EVENT_BUS.addListener((WorldEvent.PotentialSpawns event) -> {
            if (event.getType() != EntityClassification.CREATURE) {
                return;
            }
            Biome.Category category = event.getWorld().getBiome(event.getPos()).getBiomeCategory();
            for (MobKind kind : kinds) {
                for (MobFactory.Spawn spawn : kind.factory.spawns()) {
                    if (Habitats.contains(spawn.habitat(), category)) {
                        event.getList().add(new MobSpawnInfo.Spawners(kind.type, spawn.weight(), spawn.min(), spawn.max()));
                    }
                }
            }
        });
    }
}
