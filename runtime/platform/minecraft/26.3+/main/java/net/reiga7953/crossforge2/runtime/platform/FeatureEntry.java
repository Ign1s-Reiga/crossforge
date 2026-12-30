package net.reiga7953.crossforge2.runtime.platform;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.levelgen.feature.Feature;

/** 地物を登録するレジストリと、登録するもの。26.3 からは、地物そのものがデータになり、登録するのは種類（コーデック）。 */
final class FeatureEntry {
    static final ResourceKey<Registry<MapCodec<? extends Feature>>> REGISTRY = Registries.FEATURE_TYPE;

    private FeatureEntry() {
    }

    static MapCodec<? extends Feature> ores() {
        return OreFeature.CODEC;
    }
}
