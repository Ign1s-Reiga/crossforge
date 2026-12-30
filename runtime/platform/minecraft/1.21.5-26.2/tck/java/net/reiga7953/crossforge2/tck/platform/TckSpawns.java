package net.reiga7953.crossforge2.tck.platform;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;

import java.util.List;

/** バイオームに自然に湧く動物の一覧。版で形が違う。 */
final class TckSpawns {
    private TckSpawns() {
    }

    /** 例: {@code minecraft:cow 8 4-4} */
    static List<String> creatures(ServerLevel level, BlockPos pos) {
        return level.getBiome(pos).value().getMobSettings().getMobs(MobCategory.CREATURE).unwrap().stream()
                .map(entry -> EntityType.getKey(entry.value().type()) + " " + entry.weight() + " " + entry.value().minCount() + "-" + entry.value().maxCount())
                .toList();
    }
}
