package net.reiga7953.crossforge2.tck.platform;

import net.minecraft.world.entity.LivingEntity;

/** とげの鎧のダメージ。 */
final class TckThorns {
    private TckThorns() {
    }

    static void hurt(LivingEntity target, LivingEntity wearer) {
        target.hurt(target.damageSources().thorns(wearer), 2);
    }
}
