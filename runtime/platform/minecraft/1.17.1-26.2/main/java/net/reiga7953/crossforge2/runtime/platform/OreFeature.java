package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.reiga7953.crossforge2.api.world.CrossBlockState;
import net.reiga7953.crossforge2.runtime.CrossForgeRuntime;
import net.reiga7953.crossforge2.spi.ChunkWriter;

/**
 * すべての MOD の鉱石を書く地物。オーバーワールドのバイオームに、バイオームの変更（biome modifier）の JSON で足す。1.18.2 までは OreBiomes が足す。
 * 置く場所の条件が無いので、チャンク 1 つにつき 1 回、チャンクの角の位置で呼ばれる。26.3 で Feature は interface に変わった。
 */
final class OreFeature extends Feature<NoneFeatureConfiguration> {
    OreFeature() {
        super(NoneFeatureConfiguration.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        ChunkAccess chunk = level.getChunk(context.origin());
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        CrossForgeRuntime.get().generateOres(new ChunkWriter() {
            @Override
            public boolean isStone(int x, int y, int z) {
                return chunk.getBlockState(pos.set(x, y, z)).is(BlockTags.STONE_ORE_REPLACEABLES);
            }

            @Override
            public boolean isOpenGrass(int x, int y, int z) {
                return chunk.getBlockState(pos.set(x, y, z)).isAir() && chunk.getBlockState(pos.set(x, y - 1, z)).is(Blocks.GRASS_BLOCK);
            }

            @Override
            public void set(int x, int y, int z, CrossBlockState state) {
                level.setBlock(pos.set(x, y, z), BlockStates.toNative(state), Block.UPDATE_CLIENTS);
            }
        }, level.getSeed(), context.origin().getX() >> 4, context.origin().getZ() >> 4);
        return true;
    }
}
