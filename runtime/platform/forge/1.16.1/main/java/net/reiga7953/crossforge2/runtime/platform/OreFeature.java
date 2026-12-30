package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.ISeedReader;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.biome.Biomes;
import net.minecraft.world.gen.ChunkGenerator;
import net.minecraft.world.gen.GenerationStage;
import net.minecraft.world.gen.feature.ConfiguredFeature;
import net.minecraft.world.gen.feature.Feature;
import net.minecraft.world.gen.feature.IFeatureConfig;
import net.minecraft.world.gen.feature.NoFeatureConfig;
import net.minecraft.world.gen.feature.structure.StructureManager;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.DeferredWorkQueue;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.registries.ForgeRegistries;
import net.reiga7953.crossforge2.runtime.CrossForgeRuntime;

import java.util.Random;

/** すべての MOD の鉱石を書く地物。置く場所の条件が無いので、チャンク 1 つにつき 1 回、チャンクの角の位置で呼ばれる。 */
final class OreFeature extends Feature<NoFeatureConfig> {
    private OreFeature() {
        super(NoFeatureConfig.field_236558_a_);
    }

    static void listen(IEventBus modBus) {
        OreFeature feature = new OreFeature();
        modBus.addGenericListener(Feature.class, (RegistryEvent.Register<Feature<?>> event) ->
                event.getRegistry().register(feature.setRegistryName("crossforge2", "ores")));
        // バイオームはコードの中にある。このイベントは MOD ごとに並列に呼ばれるので、メインスレッドに移す
        modBus.addListener((FMLCommonSetupEvent event) -> DeferredWorkQueue.runLater(() -> {
            for (Biome biome : ForgeRegistries.BIOMES) {
                Biome.Category category = biome.getCategory();
                // 分類が NONE でも外さない。1.17.1 までの石の海岸と、分類を付けていない MOD のバイオームも NONE になる
                if (category != Biome.Category.NETHER && category != Biome.Category.THEEND && biome != Biomes.THE_VOID) {
                    biome.addFeature(GenerationStage.Decoration.UNDERGROUND_ORES, new ConfiguredFeature<>(feature, IFeatureConfig.NO_FEATURE_CONFIG));
                }
            }
        }));
    }

    /** 1.16.2 からのタグ base_stone_overworld と同じ。 */
    static boolean isStone(BlockState state) {
        Block block = state.getBlock();
        return block == Blocks.STONE || block == Blocks.GRANITE || block == Blocks.DIORITE || block == Blocks.ANDESITE;
    }

    static boolean isGrass(BlockState state) {
        return state.getBlock() == Blocks.GRASS_BLOCK;
    }

    @Override
    public boolean func_230362_a_(ISeedReader level, StructureManager structures, ChunkGenerator generator, Random random, BlockPos origin, NoFeatureConfig config) {
        CrossForgeRuntime.get().generateOres(new OreWriter(level), level.getSeed(), origin.getX() >> 4, origin.getZ() >> 4);
        return true;
    }
}
