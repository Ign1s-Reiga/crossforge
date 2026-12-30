package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.block.BlockState;
import net.minecraft.block.SoundType;
import net.minecraft.entity.Entity;
import net.minecraft.entity.Pose;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.item.BlockItemUseContext;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Hand;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.BlockRayTraceResult;
import net.minecraft.util.math.RayTraceContext;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.shapes.ISelectionContext;
import net.minecraft.util.math.vector.Vector3d;
import net.minecraft.util.text.TranslationTextComponent;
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
    private PlayerActions() {
    }

    /** {@code getViewVector} は頭の向きを使うので 1 tick 遅れる。 */
    private static Vector3d sight(PlayerEntity player, double distance) {
        return player.getEyePosition(1).add(player.getLookAngle().scale(distance));
    }

    static Position pointInSight(PlayerEntity player, double distance) {
        Arguments.sight(distance);
        Vector3d point = sight(player, distance);
        return Position.of(point.x, point.y, point.z);
    }

    static Optional<BlockHit> lookedAtBlock(PlayerEntity player, boolean fluids) {
        Vector3d from = player.getEyePosition(1);
        Vector3d to = sight(player, Arguments.REACH);
        if (!new PlatformWorld(player.level).areChunksLoaded(new AxisAlignedBB(from, to))) {
            return Optional.empty();
        }
        BlockRayTraceResult hit = player.level.clip(new RayTraceContext(from, to, RayTraceContext.BlockMode.OUTLINE,
                fluids ? RayTraceContext.FluidMode.SOURCE_ONLY : RayTraceContext.FluidMode.NONE, player));
        return hit.getType() == RayTraceResult.Type.MISS ? Optional.empty()
                : Optional.of(new BlockHit(NativeValues.position(hit.getBlockPos()), NativeValues.direction(hit.getDirection())));
    }

    static void launch(PlayerEntity player, double x, double y, double z) {
        Arguments.speed(x, y, z);
        if (player instanceof ServerPlayerEntity) {
            player.setDeltaMovement(x, y, z);
            // 変えた速さを、本人のクライアントにも送る
            player.hurtMarked = true;
        }
    }

    static boolean teleport(PlayerEntity player, Position feet) {
        Arguments.position(feet);
        if (!(player instanceof ServerPlayerEntity) || !player.isAlive() || player.isSleeping()) {
            return false;
        }
        World level = player.level;
        AxisAlignedBB body = player.getDimensions(Pose.STANDING).makeBoundingBox(feet.x(), feet.y(), feet.z());
        if (!fits(level, player, body)) {
            return false;
        }
        player.stopRiding();
        player.teleportTo(feet.x(), feet.y(), feet.z());
        player.fallDistance = 0;
        return true;
    }

    /** 体が、読み込まれている場所の、何も無い所に入るか。 */
    static boolean fits(World level, Entity entity, AxisAlignedBB body) {
        return !World.isOutsideBuildHeight((int) Math.floor(body.minY)) && !World.isOutsideBuildHeight((int) Math.floor(body.maxY))
                && level.getWorldBorder().isWithinBounds(body) && new PlatformWorld(level).areChunksLoaded(body) && level.noCollision(entity, body);
    }

    static void showMessage(PlayerEntity player, String key, Object... args) {
        TranslatedText text = new TranslatedText(key, Arrays.asList(args));
        if (player instanceof ServerPlayerEntity) {
            player.displayClientMessage(new TranslationTextComponent(text.key(), text.args().toArray()), true);
        }
    }

    /** バニラのブロックのアイテムと同じ順に調べて置く。最後の {@code setPlacedBy} で、置いた人がブロックに伝わる。 */
    static Optional<BlockPosition> placeBlock(PlatformPlayer placer, BlockHit hit, CrossBlockState state) {
        PlayerEntity player = placer.player();
        World level = player.level;
        PlatformWorld world = new PlatformWorld(level);
        BlockPos clicked = NativeValues.position(hit.position());
        if (level.isClientSide() || !world.isLoaded(clicked)) {
            return Optional.empty();
        }
        BlockItemUseContext context = new BlockItemUseContext(player, Hand.MAIN_HAND, ItemStack.EMPTY,
                new BlockRayTraceResult(Vector3d.atCenterOf(clicked), NativeValues.direction(hit.side()), clicked, false));
        BlockPos pos = context.getClickedPos();
        BlockState placed = BlockStates.toNative(state);
        if (!world.isLoaded(pos) || !placer.mayEdit(NativeValues.position(pos)) || !context.canPlace() || !placed.canSurvive(level, pos)
                || !level.isUnobstructed(placed, pos, ISelectionContext.of(player))
                || !level.setBlock(pos, placed, Constants.BlockFlags.DEFAULT_AND_RERENDER)) {
            return Optional.empty();
        }
        BlockState now = level.getBlockState(pos);
        if (now.getBlock() == placed.getBlock()) {
            now.getBlock().setPlacedBy(level, pos, now, player, ItemStack.EMPTY);
        }
        SoundType sound = placed.getSoundType(level, pos, player);
        level.playSound(null, pos, sound.getPlaceSound(), SoundCategory.BLOCKS, (sound.getVolume() + 1) / 2, sound.getPitch() * 0.8F);
        return Optional.of(NativeValues.position(pos));
    }
}
