package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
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

import java.util.List;
import java.util.Optional;

public record PlatformWorld(Level level) implements CrossWorld {
    @Override
    public boolean isClient() {
        return level.isClientSide();
    }

    @Override
    public void playSound(Position pos, Handle<CrossSound> sound, SoundCategory category, float volume, float pitch) {
        level.playSound(null, pos.x(), pos.y(), pos.z(), ((PlatformSound) sound.get()).event(),
                SoundSource.valueOf(category.name()), volume, pitch);
    }

    @Override
    public Optional<CrossBlockState> blockState(BlockPosition pos) {
        BlockPos at = NativeValues.position(pos);
        return isLoaded(at) ? Optional.of(BlockStates.of(level.getBlockState(at))) : Optional.empty();
    }

    @Override
    public boolean setBlockState(BlockPosition pos, CrossBlockState state) {
        BlockPos at = NativeValues.position(pos);
        return !level.isClientSide() && isLoaded(at) && level.setBlock(at, BlockStates.toNative(state), Block.UPDATE_ALL);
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
                return level.getChunkSource().getChunkNow(chunkX, chunkZ) != null;
            }

            @Override
            public int signal(BlockPosition from, Direction side) {
                return level.getSignal(NativeValues.position(from), NativeValues.direction(side));
            }
        };
    }

    @Override
    public void showDust(Position center, int rgb, int count, double spread) {
        Arguments.dust(center, rgb, count, spread);
        if (level instanceof ServerLevel server) {
            // ゲームの散らばりは標準偏差なので、ほとんどが spread に収まるように半分にする
            server.sendParticles(Dust.of(rgb), center.x(), center.y(), center.z(), count, spread / 2, spread / 2, spread / 2, 0);
        }
    }

    @Override
    public boolean placeFluid(BlockPosition pos, Id fluid) {
        boolean lava = Arguments.isLava(fluid);
        BlockPos at = NativeValues.position(pos);
        return !level.isClientSide() && isLoaded(at) && WorldActions.placeFluid(level, at, lava);
    }

    @Override
    public boolean removeFluid(BlockPosition pos) {
        BlockPos at = NativeValues.position(pos);
        return !level.isClientSide() && isLoaded(at) && WorldActions.removeFluid(level, at);
    }

    @Override
    public boolean grow(BlockPosition pos) {
        BlockPos at = NativeValues.position(pos);
        // 木や花は隣のチャンクにはみ出す
        return level instanceof ServerLevel server && isLoaded(at) && areChunksLoaded(new AABB(at).inflate(15)) && WorldActions.grow(server, at);
    }

    @Override
    public long dayTime() {
        return DayTime.of(level);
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
        return level.dimensionType().hasSkyLight() && !level.dimensionType().hasFixedTime();
    }

    @Override
    public long seed() {
        if (level instanceof ServerLevel server) {
            return server.getSeed();
        }
        throw new IllegalStateException("ワールドの種は、サーバー側だけで使えます");
    }

    @Override
    public boolean breakBlock(BlockPosition pos) {
        BlockPos at = NativeValues.position(pos);
        if (!(level instanceof ServerLevel server) || !isLoaded(at)) {
            return false;
        }
        BlockState state = level.getBlockState(at);
        if (state.isAir() || state.getBlock() instanceof LiquidBlock || state.getDestroySpeed(level, at) < 0) {
            return false;
        }
        // 道具が足りるかは、ドロップの表には無い。表はブロックエンティティの中身も見るので、壊す前に引く
        ItemStack tool = new ItemStack(Items.IRON_PICKAXE);
        List<ItemStack> drops = state.requiresCorrectToolForDrops() && !tool.isCorrectToolForDrops(state) ? List.of()
                : Block.getDrops(state, server, at, level.getBlockEntity(at), null, tool);
        if (!level.destroyBlock(at, false)) {
            return false;
        }
        drops.forEach(stack -> Block.popResource(level, at, stack));
        return true;
    }

    /** 高さは調べない。読み込みは起こさない。 */
    boolean areChunksLoaded(AABB box) {
        for (int x = (int) Math.floor(box.minX) >> 4; x <= (int) Math.floor(box.maxX) >> 4; x++) {
            for (int z = (int) Math.floor(box.minZ) >> 4; z <= (int) Math.floor(box.maxZ) >> 4; z++) {
                if (level.getChunkSource().getChunkNow(x, z) == null) {
                    return false;
                }
            }
        }
        return true;
    }

    /** ワールドの高さの外と、読み込まれていない場所なら false。読み込みは起こさない。 */
    boolean isLoaded(BlockPos pos) {
        return !level.isOutsideBuildHeight(pos) && level.getChunkSource().getChunkNow(pos.getX() >> 4, pos.getZ() >> 4) != null;
    }
}
