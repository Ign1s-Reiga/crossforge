package net.reiga7953.crossforge2.tck.platform;

import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;

import java.util.List;
import java.util.function.Supplier;

/** 名前を指定したバイオームの湧き。1.19.3 からは、コマンドでバイオームを変えられる。 */
final class TckBiomes {
    private TckBiomes() {
    }

    /** @param changed コマンドで変えてから調べた結果。この版では使わない */
    static List<String> creatures(ServerLevel level, String biome, Supplier<List<String>> changed) {
        return level.registryAccess().registryOrThrow(Registry.BIOME_REGISTRY).getOptional(new ResourceLocation(biome)).stream()
                .flatMap(found -> found.getMobSettings().getMobs(MobCategory.CREATURE).unwrap().stream())
                .map(entry -> EntityType.getKey(entry.type) + " " + entry.getWeight().asInt() + " " + entry.minCount + "-" + entry.maxCount).toList();
    }
}
