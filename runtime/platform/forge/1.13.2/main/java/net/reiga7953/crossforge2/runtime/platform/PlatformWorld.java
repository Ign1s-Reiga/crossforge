package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.particles.RedstoneParticleData;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.util.Constants;
import net.reiga7953.crossforge2.api.Handle;
import net.reiga7953.crossforge2.api.Id;
import net.reiga7953.crossforge2.api.world.BlockPosition;
import net.reiga7953.crossforge2.api.world.CrossBlockState;
import net.reiga7953.crossforge2.api.world.CrossSound;
import net.reiga7953.crossforge2.api.world.CrossWorld;
import net.reiga7953.crossforge2.api.world.Direction;
import net.reiga7953.crossforge2.api.world.Position;
import net.reiga7953.crossforge2.api.world.SoundCategory;
import net.reiga7953.crossforge2.runtime.Arguments;
import net.reiga7953.crossforge2.runtime.RedstoneInput;

import java.util.Optional;

public final class PlatformWorld implements CrossWorld {
    private final World level;

    public PlatformWorld(World level) {
        this.level = level;
    }

    World level() {
        return level;
    }

    /** 同じワールドを指す窓口は等しい。record が使えないので書く。 */
    @Override
    public boolean equals(Object other) {
        return other instanceof PlatformWorld && ((PlatformWorld) other).level == level;
    }

    @Override
    public int hashCode() {
        return level.hashCode();
    }

    @Override
    public boolean isClient() {
        return level.isRemote();
    }

    @Override
    public void playSound(Position pos, Handle<CrossSound> sound, SoundCategory category, float volume, float pitch) {
        level.playSound(null, pos.x(), pos.y(), pos.z(), ((PlatformSound) sound.get()).event(),
                net.minecraft.util.SoundCategory.valueOf(category.name()), volume, pitch);
    }

    @Override
    public Optional<CrossBlockState> blockState(BlockPosition pos) {
        BlockPos at = NativeValues.position(pos);
        return isLoaded(at) ? Optional.of(BlockStates.of(level.getBlockState(at))) : Optional.empty();
    }

    @Override
    public boolean setBlockState(BlockPosition pos, CrossBlockState state) {
        BlockPos at = NativeValues.position(pos);
        return !level.isRemote() && isLoaded(at) && level.setBlockState(at, BlockStates.toNative(state), Constants.BlockFlags.DEFAULT);
    }

    @Override
    public int redstonePower(BlockPosition pos) {
        return RedstoneInput.power(pos, redstone());
    }

    @Override
    public int redstonePower(BlockPosition pos, Direction side) {
        return RedstoneInput.power(pos, side, redstone());
    }

    private RedstoneInput.Source redstone() {
        return new RedstoneInput.Source() {
            @Override
            public boolean isLoaded(int chunkX, int chunkZ) {
                return level.getChunkProvider().provideChunk(chunkX, chunkZ, false, false) != null;
            }

            @Override
            public int signal(BlockPosition from, Direction side) {
                return level.getRedstonePower(NativeValues.position(from), NativeValues.direction(side));
            }
        };
    }

    @Override
    public void showDust(Position center, int rgb, int count, double spread) {
        Arguments.dust(center, rgb, count, spread);
        if (level instanceof WorldServer) {
            RedstoneParticleData dust = new RedstoneParticleData((rgb >> 16) / 255f, (rgb >> 8 & 255) / 255f, (rgb & 255) / 255f, 1);
            // ゲームの散らばりは標準偏差なので、ほとんどが spread に収まるように半分にする
            ((WorldServer) level).spawnParticle(dust, center.x(), center.y(), center.z(), count, spread / 2, spread / 2, spread / 2, 0);
        }
    }

    @Override
    public boolean placeFluid(BlockPosition pos, Id fluid) {
        boolean lava = Arguments.isLava(fluid);
        BlockPos at = NativeValues.position(pos);
        return !level.isRemote() && isLoaded(at) && WorldActions.placeFluid(level, at, lava);
    }

    @Override
    public boolean removeFluid(BlockPosition pos) {
        BlockPos at = NativeValues.position(pos);
        return !level.isRemote() && isLoaded(at) && WorldActions.removeFluid(level, at);
    }

    @Override
    public boolean grow(BlockPosition pos) {
        BlockPos at = NativeValues.position(pos);
        // 木や花は隣のチャンクにはみ出す
        return !level.isRemote() && isLoaded(at) && areChunksLoaded(new AxisAlignedBB(at).grow(15))
                && WorldActions.grow(level, at);
    }

    @Override
    public long dayTime() {
        return level.getDayTime();
    }

    @Override
    public long gameTime() {
        return level.getGameTime();
    }

    @Override
    public boolean canSeeSky(BlockPosition pos) {
        BlockPos at = NativeValues.position(pos);
        return hasDays() && isLoaded(at) && level.canSeeSky(at);
    }

    @Override
    public boolean isRaining() {
        return hasDays() && level.isRaining();
    }

    private boolean hasDays() {
        return level.dimension.isSurfaceWorld();
    }

    @Override
    public long seed() {
        if (level instanceof WorldServer) {
            return ((WorldServer) level).getSeed();
        }
        throw new IllegalStateException("ワールドの種は、サーバー側だけで使えます");
    }

    @Override
    public boolean breakBlock(BlockPosition pos) {
        BlockPos at = NativeValues.position(pos);
        return level instanceof WorldServer && isLoaded(at) && WorldActions.breakBlock((WorldServer) level, at);
    }

    /** 高さは調べない。読み込みは起こさない。 */
    boolean areChunksLoaded(AxisAlignedBB box) {
        for (int x = (int) Math.floor(box.minX) >> 4; x <= (int) Math.floor(box.maxX) >> 4; x++) {
            for (int z = (int) Math.floor(box.minZ) >> 4; z <= (int) Math.floor(box.maxZ) >> 4; z++) {
                if (level.getChunkProvider().provideChunk(x, z, false, false) == null) {
                    return false;
                }
            }
        }
        return true;
    }

    /** ワールドの高さの外と、読み込まれていない場所なら false。読み込みは起こさない。 */
    boolean isLoaded(BlockPos pos) {
        return !World.isOutsideBuildHeight(pos) && level.getChunkProvider().provideChunk(pos.getX() >> 4, pos.getZ() >> 4, false, false) != null;
    }
}
