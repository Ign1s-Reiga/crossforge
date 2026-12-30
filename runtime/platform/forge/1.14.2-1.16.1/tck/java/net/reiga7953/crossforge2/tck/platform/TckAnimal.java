package net.reiga7953.crossforge2.tck.platform;

import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.passive.AnimalEntity;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.reiga7953.crossforge2.api.world.BlockPosition;

import java.util.List;

/** ブロックの場所にいる動物の観測。 */
final class TckAnimal {
    private TckAnimal() {
    }

    /** 1.14.2 のクライアントは、消した生き物をチャンクの一覧に残すので、ワールドにいるものだけにする。 */
    private static List<AnimalEntity> at(World level, BlockPosition pos) {
        return level.getEntitiesWithinAABB(AnimalEntity.class, new AxisAlignedBB(new BlockPos(pos.x(), pos.y(), pos.z())),
                animal -> level.getEntityByID(animal.getEntityId()) == animal);
    }

    /** 例: {@code 1.0 0.8 at 8.5 101.0 8.5} */
    static String body(World level, BlockPosition pos) {
        for (AnimalEntity animal : at(level, pos)) {
            AxisAlignedBB body = animal.getBoundingBox();
            return round(body.maxX - body.minX) + " " + round(body.maxY - body.minY) + " at "
                    + round((body.minX + body.maxX) / 2) + " " + round(body.minY) + " " + round((body.minZ + body.maxZ) / 2);
        }
        return "";
    }

    private static double round(double value) {
        return Math.round(value * 100) / 100.0;
    }

    static String spawnable(World level, BlockPosition pos) {
        AnimalEntity animal = at(level, pos).get(0);
        int allowed = 0;
        for (int i = 0; i < 300; i++) {
            if (animal.canSpawn(level, SpawnReason.NATURAL)) {
                allowed++;
            }
        }
        return allowed == 0 ? "none" : allowed == 300 ? "all" : "some";
    }
}
