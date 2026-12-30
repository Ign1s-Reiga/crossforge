package net.reiga7953.crossforge2.tck.platform;

import net.minecraft.entity.passive.EntityAnimal;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.event.ForgeEventFactory;
import net.minecraftforge.fml.common.eventhandler.Event;
import net.reiga7953.crossforge2.api.world.BlockPosition;

import java.util.List;

/** ブロックの場所にいる動物の観測。 */
final class TckAnimal {
    private TckAnimal() {
    }

    private static List<EntityAnimal> at(World level, BlockPosition pos) {
        return level.getEntitiesWithinAABB(EntityAnimal.class, new AxisAlignedBB(new BlockPos(pos.x(), pos.y(), pos.z())));
    }

    /** 例: {@code 1.0 0.8 at 8.5 101.0 8.5} */
    static String body(World level, BlockPosition pos) {
        for (EntityAnimal animal : at(level, pos)) {
            AxisAlignedBB body = animal.getEntityBoundingBox();
            return round(body.maxX - body.minX) + " " + round(body.maxY - body.minY) + " at "
                    + round((body.minX + body.maxX) / 2) + " " + round(body.minY) + " " + round((body.minZ + body.maxZ) / 2);
        }
        return "";
    }

    private static double round(double value) {
        return Math.round(value * 100) / 100.0;
    }

    static String spawnable(World level, BlockPosition pos) {
        EntityAnimal animal = at(level, pos).get(0);
        int allowed = 0;
        for (int i = 0; i < 300; i++) {
            if (allows(animal)) {
                allowed++;
            }
        }
        return allowed == 0 ? "none" : allowed == 300 ? "all" : "some";
    }

    /** チャンクができる時は、イベントだけで決まる。時間で湧く時は、個体の判定も見る。バニラの動物なら、時間で湧く時の場所の条件が先に落とす。 */
    private static boolean allows(EntityAnimal animal) {
        if (ForgeEventFactory.canEntitySpawn(animal, animal.world, (float) animal.posX, (float) animal.posY, (float) animal.posZ, false) == Event.Result.DENY) {
            return false;
        }
        if (!animal.getCanSpawnHere()) {
            throw new IllegalStateException("チャンクができる時だけ湧ける場所です: " + animal.getPosition());
        }
        return true;
    }
}
