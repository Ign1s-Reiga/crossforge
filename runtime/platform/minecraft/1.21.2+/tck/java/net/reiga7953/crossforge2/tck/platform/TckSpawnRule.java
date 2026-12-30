package net.reiga7953.crossforge2.tck.platform;

import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.Level;

/** 湧いてよい場所かの判定。1.21.2 で、理由の型の名前が変わった。 */
final class TckSpawnRule {
    private TckSpawnRule() {
    }

    static boolean allows(Mob mob, Level level) {
        return mob.checkSpawnRules(level, EntitySpawnReason.NATURAL);
    }
}
