package net.reiga7953.crossforge2.tck.platform;

import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;

/** とげの鎧のダメージ。作り方は 1.19.4 で変わった。 */
final class TckThorns {
    private TckThorns() {
    }

    static void hurt(LivingEntity target, LivingEntity wearer) {
        target.hurt(DamageSource.thorns(wearer), 2);
    }
}
