package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.effect.MobEffectInstance;
import net.reiga7953.crossforge2.api.Id;

/** ポーション効果。1.20.5 で、種類を Holder で渡すようになった。 */
final class Effects {
    private Effects() {
    }

    static MobEffectInstance of(Id effect, int ticks, int amplifier) {
        return new MobEffectInstance(BuiltInRegistries.MOB_EFFECT.wrapAsHolder(BuiltInRegistries.MOB_EFFECT.getOptional(Locations.of(effect)).orElseThrow()), ticks, amplifier);
    }
}
