package net.reiga7953.crossforge2.tck.platform;

import net.minecraft.entity.EntityClassification;
import net.minecraft.entity.EntityType;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.server.ServerWorld;

import java.util.List;
import java.util.stream.Collectors;

/** バイオームに自然に湧く動物の一覧。 */
final class TckSpawns {
    private TckSpawns() {
    }

    /** 例: {@code minecraft:cow 8 4-4} */
    static List<String> creatures(ServerWorld level, BlockPos pos) {
        return level.getBiome(pos).getMobSettings().getMobs(EntityClassification.CREATURE).stream()
                .map(entry -> EntityType.getKey(entry.type) + " " + entry.weight + " " + entry.minCount + "-" + entry.maxCount).collect(Collectors.toList());
    }
}
