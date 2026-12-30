package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.block.Block;
import net.minecraft.block.SoundType;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraft.world.World;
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
        return player.getPositionEyes(1).add(Vec3d.fromPitchYaw(player.rotationPitch, player.rotationYaw).scale(distance));
    }

    static Position pointInSight(EntityPlayer player, double distance) {
        Arguments.sight(distance);
        Vec3d point = sight(player, distance);
        return Position.of(point.x, point.y, point.z);
    }

    static Optional<BlockHit> lookedAtBlock(EntityPlayer player, boolean fluids) {
        Vec3d from = player.getPositionEyes(1);
        Vec3d to = sight(player, Arguments.REACH);
        if (!isLoaded(player.world, new AxisAlignedBB(from.x, from.y, from.z, to.x, to.y, to.z))) {
            return Optional.empty();
        }
        RayTraceResult hit = player.world.rayTraceBlocks(from, to, fluids);
        return hit == null || hit.typeOfHit != RayTraceResult.Type.BLOCK ? Optional.empty()
                : Optional.of(new BlockHit(NativeValues.position(hit.getBlockPos()), NativeValues.direction(hit.sideHit)));
    }

    /** 高さは調べない。読み込みは起こさない。 */
    private static boolean isLoaded(World world, AxisAlignedBB box) {
        return world.isAreaLoaded(new BlockPos(box.minX, 64, box.minZ), new BlockPos(box.maxX, 64, box.maxZ), false);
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
        if (!(player instanceof EntityPlayerMP) || !player.isEntityAlive() || player.isPlayerSleeping()) {
            return false;
        }
        World world = player.world;
        AxisAlignedBB body = new AxisAlignedBB(feet.x() - HALF_WIDTH, feet.y(), feet.z() - HALF_WIDTH,
                feet.x() + HALF_WIDTH, feet.y() + HEIGHT, feet.z() + HALF_WIDTH);
        if (!fits(world, player, body)) {
            return false;
        }
        player.dismountRidingEntity();
        player.setPositionAndUpdate(feet.x(), feet.y(), feet.z());
        player.fallDistance = 0;
        return true;
    }

    /** 読み込まれた、ワールドの中の、ブロックにぶつからない場所か。 */
    static boolean fits(World world, Entity entity, AxisAlignedBB body) {
        // 境界の外にはみ出す箱でも、ゲームの contains(AxisAlignedBB) は true を返すので、角で調べる
        return !world.isOutsideBuildHeight(new BlockPos(body.minX, body.minY, body.minZ))
                && !world.isOutsideBuildHeight(new BlockPos(body.maxX, body.maxY, body.maxZ))
                && world.getWorldBorder().contains(new BlockPos(body.minX, 64, body.minZ))
                && world.getWorldBorder().contains(new BlockPos(body.maxX, 64, body.maxZ))
                && isLoaded(world, body) && world.getCollisionBoxes(entity, body).isEmpty();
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
        World world = player.world;
        BlockPos pos = NativeValues.position(hit.position());
        EnumFacing side = NativeValues.direction(hit.side());
        if (world.isRemote || !PlatformWorld.isLoaded(world, pos)) {
            return Optional.empty();
        }
        if (!world.getBlockState(pos).getBlock().isReplaceable(world, pos)) {
            pos = pos.offset(side);
        }
        Block block = Block.REGISTRY.getObject(NativeValues.location(state.block()));
        if (!PlatformWorld.isLoaded(world, pos) || !placer.mayEdit(NativeValues.position(pos)) || !world.mayPlace(block, pos, false, side, player)
                || !BlockStates.set(world, pos, state)) {
            return Optional.empty();
        }
        IBlockState now = world.getBlockState(pos);
        if (now.getBlock() == block) {
            block.onBlockPlacedBy(world, pos, now, player, ItemStack.EMPTY);
        }
        SoundType sound = now.getBlock().getSoundType(now, world, pos, player);
        world.playSound(null, pos, sound.getPlaceSound(), SoundCategory.BLOCKS, (sound.getVolume() + 1) / 2, sound.getPitch() * 0.8F);
        return Optional.of(NativeValues.position(pos));
    }
}
