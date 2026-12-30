package net.reiga7953.crossforge2.tck.platform;

import net.minecraft.entity.EntityClassification;
import net.minecraft.entity.EntityType;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.server.ServerWorld;
import net.minecraftforge.event.ForgeEventFactory;

import java.util.List;
import java.util.stream.Collectors;

/** 時間で湧く動物の一覧。この版の前提MODは、一覧を使うときのイベントで足す。 */
final class TckSpawns {
    private TckSpawns() {
    }

    /** 例: {@code minecraft:cow 8 4-4} */
    static List<String> creatures(ServerWorld level, BlockPos pos) {
        return ForgeEventFactory.getPotentialSpawns(level, EntityClassification.CREATURE, pos,
                level.getBiome(pos).getMobSettings().getMobs(EntityClassification.CREATURE)).stream()
                .map(entry -> EntityType.getKey(entry.type) + " " + entry.weight + " " + entry.minCount + "-" + entry.maxCount).collect(Collectors.toList());
    }
}
