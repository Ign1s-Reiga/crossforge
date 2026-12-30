package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.block.BlockStone;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.chunk.IChunkProvider;
import net.minecraft.world.gen.IChunkGenerator;
import net.minecraftforge.fml.common.IWorldGenerator;
import net.reiga7953.crossforge2.api.world.CrossBlockState;
import net.reiga7953.crossforge2.runtime.CrossForgeRuntime;
import net.reiga7953.crossforge2.spi.ChunkWriter;

import java.util.Random;

/** すべての MOD の鉱石を書く。渡されたチャンクの中だけを読み書きするので、隣のチャンクを作らせる連鎖は起きない。 */
final class OreGenerator implements IWorldGenerator {
    @Override
    public void generate(Random random, int chunkX, int chunkZ, World world, IChunkGenerator generator, IChunkProvider provider) {
        if (!world.provider.isSurfaceWorld()) {
            return;
        }
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        CrossForgeRuntime.get().generateOres(new ChunkWriter() {
            @Override
            public boolean isStone(int x, int y, int z) {
                IBlockState state = world.getBlockState(pos.setPos(x, y, z));
                return state.getBlock() == Blocks.STONE && state.getValue(BlockStone.VARIANT).isNatural();
            }

            @Override
            public boolean isOpenGrass(int x, int y, int z) {
                return world.isAirBlock(pos.setPos(x, y, z)) && world.getBlockState(pos.setPos(x, y - 1, z)).getBlock() == Blocks.GRASS;
            }

            @Override
            public void set(int x, int y, int z, CrossBlockState state) {
                // 16 が無いと、隣のオブザーバーを調べて、まだ無い隣のチャンクを作らせる
                world.setBlockState(new BlockPos(x, y, z), BlockStates.toNative(state), 2 | 16);
            }
        }, world.getSeed(), chunkX, chunkZ);
    }
}
