package net.reiga7953.crossforge2.tck.platform;

import net.minecraft.entity.EntityClassification;
import net.minecraft.entity.EntityType;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

import java.util.List;
import java.util.stream.Collectors;

/** バイオームの湧きの一覧。バイオームを読むメソッドの名前が、1.15 で変わった。 */
final class TckSpawns {
    private TckSpawns() {
    }

    static List<String> list(World level, BlockPos pos) {
        return level.func_180494_b(pos).getSpawns(EntityClassification.CREATURE).stream()
                .map(entry -> EntityType.getKey(entry.entityType) + " " + entry.itemWeight + " " + entry.minGroupCount + "-" + entry.maxGroupCount)
                .collect(Collectors.toList());
    }
}
