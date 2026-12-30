package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;

final class MagicDamage {
    private MagicDamage() {
    }

    /** 鎧で減らない、加害者の無いダメージ。サーバー側だけ。 */
    static void hurt(LivingEntity entity, float amount) {
        entity.hurt(DamageSource.MAGIC, amount);
    }

    /** 生き物が殴ったダメージ。鎧で減る。サーバー側だけ。 */
    static void strike(LivingEntity attacker, LivingEntity target, float amount) {
        target.hurt(DamageSource.mobAttack(attacker), amount);
    }
}
