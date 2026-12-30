package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.entity.EntitySpawnPlacementRegistry;
import net.minecraft.entity.EntityType;
import net.minecraft.world.gen.Heightmap;

/** 生き物が湧く場所の条件のうち、1.14.3 で変わったもの。 */
final class MobPlacement {
    private MobPlacement() {
    }

    /** 登録が無いと、時間がたって湧く処理が null で止まる。 */
    static void register(EntityType<CrossForgeMob> type) {
        EntitySpawnPlacementRegistry.register(type, EntitySpawnPlacementRegistry.PlacementType.ON_GROUND, Heightmap.Type.MOTION_BLOCKING_NO_LEAVES);
    }
}
