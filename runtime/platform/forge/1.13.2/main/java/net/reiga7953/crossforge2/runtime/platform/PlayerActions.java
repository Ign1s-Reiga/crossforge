package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.block.state.IBlockState;
import net.minecraft.block.SoundType;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Items;
import net.minecraft.item.BlockItemUseContext;
import net.minecraft.item.ItemStack;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceFluidMode;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraft.world.World;
import net.minecraftforge.common.util.Constants;
import net.reiga7953.crossforge2.api.world.BlockHit;
import net.reiga7953.crossforge2.api.world.BlockPosition;
import net.reiga7953.crossforge2.api.world.CrossBlockState;
import net.reiga7953.crossforge2.api.world.Position;
import net.reiga7953.crossforge2.runtime.Arguments;
import net.reiga7953.crossforge2.runtime.TranslatedText;

import java.util.Arrays;
import java.util.Optional;

/** {@link PlatformPlayer} の処理。 */
final class PlayerActions {
    /** 立っているときの、体の幅の半分と高さ。 */
    private static final double HALF_WIDTH = 0.3;
    private static final double HEIGHT = 1.8;

    private PlayerActions() {
    }

    /** {@code getLook} は頭の向きを使うので 1 tick 遅れる。 */
    private static Vec3d sight(EntityPlayer player, double distance) {
        return player.getEyePosition(1).add(player.getLookVec().scale(distance));
    }

    static Position pointInSight(EntityPlayer player, double distance) {
        Arguments.sight(distance);
        Vec3d point = sight(player, distance);
        return Position.of(point.x, point.y, point.z);
    }

    static Optional<BlockHit> lookedAtBlock(EntityPlayer player, boolean fluids) {
        Vec3d from = player.getEyePosition(1);
        Vec3d to = sight(player, Arguments.REACH);
        if (!new PlatformWorld(player.world).areChunksLoaded(new AxisAlignedBB(from.x, from.y, from.z, to.x, to.y, to.z))) {
            return Optional.empty();
        }
        RayTraceResult hit = player.world.rayTraceBlocks(from, to, fluids ? RayTraceFluidMode.SOURCE_ONLY : RayTraceFluidMode.NEVER);
        return hit == null || hit.type != RayTraceResult.Type.BLOCK ? Optional.empty()
                : Optional.of(new BlockHit(NativeValues.position(hit.getBlockPos()), NativeValues.direction(hit.sideHit)));
    }

    static void launch(EntityPlayer player, double x, double y, double z) {
        Arguments.speed(x, y, z);
        if (player instanceof EntityPlayerMP) {
            player.motionX = x;
            player.motionY = y;
            player.motionZ = z;
            // 変えた速さを、本人のクライアントにも送る
            player.velocityChanged = true;
        }
    }

    static boolean teleport(EntityPlayer player, Position feet) {
        Arguments.position(feet);
        if (!(player instanceof EntityPlayerMP) || !player.isAlive() || player.isPlayerSleeping()) {
            return false;
        }
        World level = player.world;
        AxisAlignedBB body = new AxisAlignedBB(feet.x() - HALF_WIDTH, feet.y(), feet.z() - HALF_WIDTH,
                feet.x() + HALF_WIDTH, feet.y() + HEIGHT, feet.z() + HALF_WIDTH);
        if (!fits(level, player, body)) {
            return false;
        }
        player.stopRiding();
        player.setPositionAndUpdate(feet.x(), feet.y(), feet.z());
        player.fallDistance = 0;
        return true;
    }

    /** 体が、読み込まれている場所の、何も無い所に入るか。 */
    static boolean fits(World level, Entity entity, AxisAlignedBB body) {
        return !World.isOutsideBuildHeight(new BlockPos(body.minX, body.minY, body.minZ)) && !World.isOutsideBuildHeight(new BlockPos(body.maxX, body.maxY, body.maxZ))
                && level.getWorldBorder().contains(body) && new PlatformWorld(level).areChunksLoaded(body) && level.isCollisionBoxesEmpty(entity, body);
    }

    static void showMessage(EntityPlayer player, String key, Object... args) {
        TranslatedText text = new TranslatedText(key, Arrays.asList(args));
        if (player instanceof EntityPlayerMP) {
            player.sendStatusMessage(new TextComponentTranslation(text.key(), text.args().toArray()), true);
        }
    }

    /** バニラのブロックのアイテムと同じ順に調べて置く。最後の {@code onBlockPlacedBy} で、置いた人がブロックに伝わる。 */
    static Optional<BlockPosition> placeBlock(PlatformPlayer placer, BlockHit hit, CrossBlockState state) {
        EntityPlayer player = placer.player();
        World level = player.world;
        PlatformWorld world = new PlatformWorld(level);
        BlockPos clicked = NativeValues.position(hit.position());
        if (level.isRemote() || !world.isLoaded(clicked)) {
            return Optional.empty();
        }
        // 空のアイテムを渡すと、この版の空気は「同じブロックを重ねて置く」と見て、置かせない
        BlockItemUseContext context = new BlockItemUseContext(level, player, new ItemStack(Items.STICK), clicked, NativeValues.direction(hit.side()), 0.5f, 0.5f, 0.5f);
        BlockPos pos = context.getPos();
        IBlockState placed = BlockStates.toNative(state);
        if (!world.isLoaded(pos) || !placer.mayEdit(NativeValues.position(pos)) || !context.canPlace() || !placed.isValidPosition(level, pos)
                || !level.checkNoEntityCollision(placed, pos)
                || !level.setBlockState(pos, placed, Constants.BlockFlags.DEFAULT_AND_RERENDER)) {
            return Optional.empty();
        }
        IBlockState now = level.getBlockState(pos);
        if (now.getBlock() == placed.getBlock()) {
            now.getBlock().onBlockPlacedBy(level, pos, now, player, ItemStack.EMPTY);
        }
        SoundType sound = placed.getSoundType(level, pos, player);
        level.playSound(null, pos, sound.getPlaceSound(), SoundCategory.BLOCKS, (sound.getVolume() + 1) / 2, sound.getPitch() * 0.8F);
        return Optional.of(NativeValues.position(pos));
    }
}
