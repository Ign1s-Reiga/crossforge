package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.level.Level;
import org.joml.Vector3f;

/** {@link CrossForgeMob} のうち、乗る人の場所。1.20.2 と 1.20.5 で変わった。 */
abstract class SeatedMob extends LootMob {
    SeatedMob(EntityType<? extends Animal> type, Level level) {
        super(type, level);
    }

    @Override
    protected Vector3f getPassengerAttachmentPoint(Entity passenger, EntityDimensions size, float scale) {
        return new Vector3f(0, (float) factory().body(getEntityData().get(SYNCED)).seat(), 0);
    }
}
