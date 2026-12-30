package net.reiga7953.crossforge2.runtime.platform;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.reiga7953.crossforge2.api.world.CrossBlockState;
import net.reiga7953.crossforge2.runtime.CrossForgeRuntime;
import net.reiga7953.crossforge2.spi.ChunkWriter;

/**
 * すべての MOD の鉱石を書く地物。オーバーワールドのバイオームに、バイオームの変更（biome modifier）の JSON で足す。
 * 置く場所の条件が無いので、チャンク 1 つにつき 1 回、チャンクの角の位置で呼ばれる。
 */
final class OreFeature implements Feature {
    static final MapCodec<OreFeature> CODEC = MapCodec.unit(OreFeature::new);

    @Override
    public MapCodec<OreFeature> codec() {
        return CODEC;
    }

    @Override
    public boolean place(WorldGenLevel level, ChunkGenerator generator, RandomSource random, BlockPos origin) {
        ChunkAccess chunk = level.getChunk(origin);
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
        }, level.getSeed(), origin.getX() >> 4, origin.getZ() >> 4);
        return true;
    }
}
