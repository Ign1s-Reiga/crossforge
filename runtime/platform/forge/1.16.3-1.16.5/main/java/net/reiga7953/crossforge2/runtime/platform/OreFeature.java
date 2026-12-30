package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.registry.Registry;
import net.minecraft.util.registry.WorldGenRegistries;
import net.minecraft.world.ISeedReader;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.biome.Biomes;
import net.minecraft.world.gen.ChunkGenerator;
import net.minecraft.world.gen.GenerationStage;
import net.minecraft.world.gen.feature.ConfiguredFeature;
import net.minecraft.world.gen.feature.Feature;
import net.minecraft.world.gen.feature.IFeatureConfig;
import net.minecraft.world.gen.feature.NoFeatureConfig;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.event.world.BiomeLoadingEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.reiga7953.crossforge2.runtime.CrossForgeRuntime;

import java.util.Random;

/** すべての MOD の鉱石を書く地物。置く場所の条件が無いので、チャンク 1 つにつき 1 回、チャンクの角の位置で呼ばれる。 */
final class OreFeature extends Feature<NoFeatureConfig> {
    private static ConfiguredFeature<?, ?> configured;

    private OreFeature() {
        super(NoFeatureConfig.CODEC);
    }

    static void listen(IEventBus modBus) {
        modBus.addGenericListener(Feature.class, OreFeature::onRegister);
        MinecraftForge.EVENT_BUS.addListener(OreFeature::onBiome);
    }

    static boolean isStone(BlockState state) {
        return state.is(BlockTags.BASE_STONE_OVERWORLD);
    }

    static boolean isGrass(BlockState state) {
        return state.getBlock() == Blocks.GRASS_BLOCK;
    }

    private static void onRegister(RegistryEvent.Register<Feature<?>> event) {
        OreFeature feature = new OreFeature();
        feature.setRegistryName("crossforge2", "ores");
        event.getRegistry().register(feature);
        configured = Registry.register(WorldGenRegistries.CONFIGURED_FEATURE, "crossforge2:ores", feature.configured(IFeatureConfig.NONE));
    }

    private static void onBiome(BiomeLoadingEvent event) {
        Biome.Category category = event.getCategory();
        // 分類が NONE でも外さない。1.17.1 までの石の海岸と、分類を付けていない MOD のバイオームも NONE になる
        if (category != Biome.Category.NETHER && category != Biome.Category.THEEND && !Biomes.THE_VOID.location().equals(event.getName())) {
            event.getGeneration().addFeature(GenerationStage.Decoration.UNDERGROUND_ORES, configured);
        }
    }

    @Override
    public boolean place(ISeedReader level, ChunkGenerator generator, Random random, BlockPos origin, NoFeatureConfig config) {
        CrossForgeRuntime.get().generateOres(new OreWriter(level), level.getSeed(), origin.getX() >> 4, origin.getZ() >> 4);
        return true;
    }
}
