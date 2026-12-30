package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.levelgen.feature.Feature;

/** 地物を登録するレジストリと、登録するもの。 */
final class FeatureEntry {
    static final ResourceKey<Registry<Feature<?>>> REGISTRY = Registries.FEATURE;

    private FeatureEntry() {
    }

    static Feature<?> ores() {
        return new OreFeature();
    }
}
