package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.core.Holder;
import net.minecraft.data.BuiltinRegistries;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import net.minecraft.world.level.levelgen.feature.configurations.FeatureConfiguration;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;
import net.minecraftforge.event.world.BiomeLoadingEvent;

import java.util.List;

/** {@link OreFeature} を、オーバーワールドのバイオームに足す。1.19 からは、バイオームの変更（biome modifier）の JSON で足す。 */
final class OreBiomes {
    private static Holder<PlacedFeature> placed;

    private OreBiomes() {
    }

    static void register(OreFeature feature) {
        Holder<ConfiguredFeature<?, ?>> configured = BuiltinRegistries.register(BuiltinRegistries.CONFIGURED_FEATURE, "crossforge2:ores",
                new ConfiguredFeature<>(feature, FeatureConfiguration.NONE));
        placed = BuiltinRegistries.register(BuiltinRegistries.PLACED_FEATURE, "crossforge2:ores", new PlacedFeature(configured, List.of()));
    }

    static void onBiome(BiomeLoadingEvent event) {
        Biome.BiomeCategory category = event.getCategory();
        // 分類が NONE でも外さない。分類を付けていない MOD のバイオームも NONE になる
        if (category != Biome.BiomeCategory.NETHER && category != Biome.BiomeCategory.THEEND && !Biomes.THE_VOID.location().equals(event.getName())) {
            event.getGeneration().addFeature(GenerationStep.Decoration.UNDERGROUND_ORES, placed);
        }
    }
}
