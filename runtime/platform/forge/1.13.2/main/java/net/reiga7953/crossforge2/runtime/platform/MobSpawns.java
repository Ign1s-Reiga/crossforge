package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.entity.EntitySpawnPlacementRegistry;
import net.minecraft.entity.EnumCreatureType;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.gen.Heightmap;
import net.minecraftforge.registries.ForgeRegistries;
import net.reiga7953.crossforge2.spi.MobFactory;

import java.util.Collection;

/** 生き物の自然の湧き。 */
final class MobSpawns {
    private MobSpawns() {
    }

    static void add(Collection<MobKind> kinds) {
        for (MobKind kind : kinds) {
            // 登録が無いと、時間がたって湧く処理が null で止まる
            EntitySpawnPlacementRegistry.register(kind.type, EntitySpawnPlacementRegistry.SpawnPlacementType.ON_GROUND, Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, null);
            for (Biome biome : ForgeRegistries.BIOMES) {
                for (MobFactory.Spawn spawn : kind.factory.spawns()) {
                    if (Habitats.contains(spawn.habitat(), biome.getCategory())) {
                        biome.getSpawns(EnumCreatureType.CREATURE).add(new Biome.SpawnListEntry(kind.type, spawn.weight(), spawn.min(), spawn.max()));
                    }
                }
            }
        }
    }
}
