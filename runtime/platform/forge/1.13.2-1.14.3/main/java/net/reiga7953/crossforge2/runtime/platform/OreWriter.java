package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IWorld;
import net.minecraftforge.common.util.Constants;
import net.reiga7953.crossforge2.api.world.CrossBlockState;
import net.reiga7953.crossforge2.spi.ChunkWriter;

/** 作っている途中のチャンクに、鉱石を書く。 */
final class OreWriter implements ChunkWriter {
    private final IWorld level;

    OreWriter(IWorld level) {
        this.level = level;
    }

    @Override
    public boolean isStone(int x, int y, int z) {
        return OreFeature.isStone(level.getBlockState(new BlockPos(x, y, z)));
    }

    @Override
    public boolean isOpenGrass(int x, int y, int z) {
        return level.isAirBlock(new BlockPos(x, y, z)) && OreFeature.isGrass(level.getBlockState(new BlockPos(x, y - 1, z)));
    }

    @Override
    public void set(int x, int y, int z, CrossBlockState state) {
        level.setBlockState(new BlockPos(x, y, z), BlockStates.toNative(state), Constants.BlockFlags.NOTIFY_LISTENERS);
    }
}
