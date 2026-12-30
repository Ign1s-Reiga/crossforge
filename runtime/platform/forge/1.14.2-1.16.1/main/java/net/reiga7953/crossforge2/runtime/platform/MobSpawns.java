package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.entity.EntityClassification;
import net.minecraft.world.biome.Biome;
import net.minecraftforge.registries.ForgeRegistries;
import net.reiga7953.crossforge2.spi.MobFactory;

import java.util.Collection;

/** 生き物の自然の湧き。 */
final class MobSpawns {
    private MobSpawns() {
    }

    static void add(Collection<MobKind> kinds) {
        for (MobKind kind : kinds) {
            MobPlacement.register(kind.type);
            for (Biome biome : ForgeRegistries.BIOMES) {
                for (MobFactory.Spawn spawn : kind.factory.spawns()) {
                    if (Habitats.contains(spawn.habitat(), biome.getCategory())) {
                        biome.getSpawns(EntityClassification.CREATURE).add(new Biome.SpawnListEntry(kind.type, spawn.weight(), spawn.min(), spawn.max()));
                    }
                }
            }
        }
    }
}
