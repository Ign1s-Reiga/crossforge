package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;

/** 歩いた量と、歩く速さ。1.19.4 で、入れ物のクラスができた。 */
final class WalkedDistance {
    private WalkedDistance() {
    }

    static float position(LivingEntity entity, float partialTick) {
        return entity.animationPosition - entity.animationSpeed * (1 - partialTick);
    }

    static float speed(LivingEntity entity, float partialTick) {
        return Mth.lerp(partialTick, entity.animationSpeedOld, entity.animationSpeed);
    }
}
