package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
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
    private final World world;

    public PlatformWorld(World world) {
        this.world = world;
    }

    World world() {
        return world;
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof PlatformWorld && ((PlatformWorld) other).world == world;
    }

    @Override
    public int hashCode() {
        return world.hashCode();
    }

    @Override
    public boolean isClient() {
        return world.isRemote;
    }

    @Override
    public void playSound(Position pos, Handle<CrossSound> sound, SoundCategory category, float volume, float pitch) {
        world.playSound(null, pos.x(), pos.y(), pos.z(), ((PlatformSound) sound.get()).event(),
                net.minecraft.util.SoundCategory.valueOf(category.name()), volume, pitch);
    }

    @Override
    public Optional<CrossBlockState> blockState(BlockPosition pos) {
        BlockPos at = NativeValues.position(pos);
        return isLoaded(world, at) ? Optional.of(BlockStates.get(world, at)) : Optional.empty();
    }

    @Override
    public boolean setBlockState(BlockPosition pos, CrossBlockState state) {
        BlockPos at = NativeValues.position(pos);
        return !world.isRemote && isLoaded(world, at) && BlockStates.set(world, at, state);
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
                return PlatformWorld.isLoaded(world, new BlockPos(chunkX << 4, 0, chunkZ << 4));
            }

            @Override
            public int signal(BlockPosition from, Direction side) {
                return world.getRedstonePower(NativeValues.position(from), NativeValues.direction(side));
            }
        };
    }

    /** この版の粒は、数を 0 にしたときだけ、ずれを色として読む。1 つずつ送り、散らばりはここで決める。 */
    @Override
    public void showDust(Position center, int rgb, int count, double spread) {
        Arguments.dust(center, rgb, count, spread);
        if (!(world instanceof WorldServer)) {
            return;
        }
        // 赤が 0 だと、ゲームは真っ赤にする
        double red = Math.max(rgb >> 16, 1) / 255.0;
        for (int i = 0; i < count; i++) {
            ((WorldServer) world).spawnParticle(EnumParticleTypes.REDSTONE, center.x() + world.rand.nextGaussian() * spread / 2,
                    center.y() + world.rand.nextGaussian() * spread / 2, center.z() + world.rand.nextGaussian() * spread / 2,
                    0, red, (rgb >> 8 & 255) / 255.0, (rgb & 255) / 255.0, 1);
        }
    }

    @Override
    public boolean placeFluid(BlockPosition pos, Id fluid) {
        boolean lava = Arguments.isLava(fluid);
        BlockPos at = NativeValues.position(pos);
        return !world.isRemote && isLoaded(world, at) && WorldActions.placeFluid(world, at, lava);
    }

    @Override
    public boolean removeFluid(BlockPosition pos) {
        BlockPos at = NativeValues.position(pos);
        return !world.isRemote && isLoaded(world, at) && WorldActions.removeFluid(world, at);
    }

    @Override
    public boolean grow(BlockPosition pos) {
        BlockPos at = NativeValues.position(pos);
        // 木や花は隣のチャンクにはみ出す
        return !world.isRemote && isLoaded(world, at) && world.isAreaLoaded(at, 15, false) && WorldActions.grow(world, at);
    }

    @Override
    public long dayTime() {
        return world.getWorldTime();
    }

    @Override
    public long gameTime() {
        return world.getTotalWorldTime();
    }

    @Override
    public boolean canSeeSky(BlockPosition pos) {
        BlockPos at = NativeValues.position(pos);
        return world.provider.isSurfaceWorld() && isLoaded(world, at) && world.canSeeSky(at);
    }

    @Override
    public boolean isRaining() {
        return world.provider.isSurfaceWorld() && world.isRaining();
    }

    /** クライアントにも種の入れ物はあるが、届いていないので 0 が入っている。 */
    @Override
    public long seed() {
        if (world.isRemote) {
            throw new IllegalStateException("ワールドの種は、サーバー側だけで使えます");
        }
        return world.getSeed();
    }

    @Override
    public boolean breakBlock(BlockPosition pos) {
        BlockPos at = NativeValues.position(pos);
        return !world.isRemote && isLoaded(world, at) && WorldActions.breakBlock(world, at);
    }

    /** ワールドの高さの外と、読み込まれていない場所なら false。読み込みは起こさない。 */
    static boolean isLoaded(World world, BlockPos pos) {
        // 引数の false を省くと、クライアントでは、まだ届いていないチャンクも読み込み済みになる
        return !world.isOutsideBuildHeight(pos) && world.isBlockLoaded(pos, false);
    }
}
