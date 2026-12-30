package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.level.Level;

/** {@link CrossForgeMob} のうち、乗る人の場所。1.20.2 と 1.20.5 で変わった。 */
abstract class SeatedMob extends LootMob {
    SeatedMob(EntityType<? extends Animal> type, Level level) {
        super(type, level);
    }

    /** 人は、この高さから 0.35 下に足が来る。1.20.2 からは 0.6 なので、合わせる。 */
    @Override
    public double getPassengersRidingOffset() {
        return factory().body(getEntityData().get(SYNCED)).seat() - 0.25;
    }
}
