package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.core.Registry;
import net.minecraft.world.effect.MobEffectInstance;
import net.reiga7953.crossforge2.api.Id;

/** ポーション効果。1.19.3 で、レジストリの置き場所が移った。 */
final class Effects {
    private Effects() {
    }

    static MobEffectInstance of(Id effect, int ticks, int amplifier) {
        return new MobEffectInstance(Registry.MOB_EFFECT.get(Locations.of(effect)), ticks, amplifier);
    }
}
