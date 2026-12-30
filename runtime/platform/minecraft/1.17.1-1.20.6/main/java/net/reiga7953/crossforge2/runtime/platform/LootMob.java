package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.level.Level;

/** {@link CrossForgeMob} のうち、倒されたときに落とす所。1.21 で引数が変わった。 */
abstract class LootMob extends SavedMob {
    LootMob(EntityType<? extends Animal> type, Level level) {
        super(type, level);
    }

    @Override
    protected void dropCustomDeathLoot(DamageSource source, int looting, boolean byPlayer) {
        super.dropCustomDeathLoot(source, looting, byPlayer);
        core().dropped();
    }
}
