package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.core.BlockPos;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.reiga7953.crossforge2.api.world.BlockHit;
import net.reiga7953.crossforge2.api.world.BlockPosition;
import net.reiga7953.crossforge2.api.world.CrossBlockState;
import net.reiga7953.crossforge2.api.world.Position;
import net.reiga7953.crossforge2.runtime.Arguments;
import net.reiga7953.crossforge2.runtime.TranslatedText;

import java.util.List;
import java.util.Optional;

/** {@link PlatformPlayer} の処理のうち、どの版でも同じところ。 */
final class PlayerActions {
    private PlayerActions() {
    }

    /** {@code getViewVector} は頭の向きを使うので 1 tick 遅れる。 */
    private static Vec3 sight(Player player, double distance) {
        return player.getEyePosition().add(player.getLookAngle().scale(distance));
    }

    static Position pointInSight(Player player, double distance) {
        Arguments.sight(distance);
        Vec3 point = sight(player, distance);
        return Position.of(point.x, point.y, point.z);
    }

    static Optional<BlockHit> lookedAtBlock(Player player, boolean fluids) {
        Level level = Levels.of(player);
        Vec3 from = player.getEyePosition();
        Vec3 to = sight(player, Arguments.REACH);
        if (!new PlatformWorld(level).areChunksLoaded(new AABB(from, to))) {
            return Optional.empty();
        }
        BlockHitResult hit = level.clip(new ClipContext(from, to, ClipContext.Block.OUTLINE,
                fluids ? ClipContext.Fluid.SOURCE_ONLY : ClipContext.Fluid.NONE, player));
        return hit.getType() == HitResult.Type.MISS ? Optional.empty()
                : Optional.of(new BlockHit(NativeValues.position(hit.getBlockPos()), NativeValues.direction(hit.getDirection())));
    }

    static void launch(Player player, double x, double y, double z) {
        Arguments.speed(x, y, z);
        if (player instanceof ServerPlayer) {
            player.setDeltaMovement(x, y, z);
            Motion.sync(player);
        }
    }

    static boolean teleport(Player player, Position feet) {
        Arguments.position(feet);
        if (!(player instanceof ServerPlayer server) || !player.isAlive() || player.isSleeping()) {
            return false;
        }
        Level level = Levels.of(player);
        AABB body = player.getDimensions(Pose.STANDING).makeBoundingBox(feet.x(), feet.y(), feet.z());
        if (!fits(level, player, body)) {
            return false;
        }
        player.stopRiding();
        // 1.21.2 からは、瞬間移動しても、クライアントは動いていた速さのまま進み続ける。先に止めておく
        player.setDeltaMovement(Vec3.ZERO);
        server.connection.send(new ClientboundSetEntityMotionPacket(player));
        server.teleportTo(feet.x(), feet.y(), feet.z());
        player.fallDistance = 0;
        return true;
    }

    /** 体が、読み込まれている場所の、何も無い所に入るか。 */
    static boolean fits(Level level, Entity entity, AABB body) {
        return !level.isOutsideBuildHeight((int) Math.floor(body.minY)) && !level.isOutsideBuildHeight((int) Math.floor(body.maxY))
                && level.getWorldBorder().isWithinBounds(body) && new PlatformWorld(level).areChunksLoaded(body) && level.noCollision(entity, body);
    }

    static void showMessage(Player player, String key, Object... args) {
        TranslatedText text = new TranslatedText(key, List.of(args));
        if (player instanceof ServerPlayer server) {
            OverlayMessage.show(server, Texts.of(text));
        }
    }

    /** バニラのブロックのアイテムと同じ順に調べて置く。最後の {@code setPlacedBy} で、置いた人がブロックに伝わる。 */
    static Optional<BlockPosition> placeBlock(PlatformPlayer placer, BlockHit hit, CrossBlockState state) {
        Player player = placer.player();
        Level level = Levels.of(player);
        PlatformWorld world = new PlatformWorld(level);
        BlockPos clicked = NativeValues.position(hit.position());
        if (level.isClientSide() || !world.isLoaded(clicked)) {
            return Optional.empty();
        }
        BlockPlaceContext context = new BlockPlaceContext(player, InteractionHand.MAIN_HAND, ItemStack.EMPTY,
                new BlockHitResult(Vec3.atCenterOf(clicked), NativeValues.direction(hit.side()), clicked, false));
        BlockPos pos = context.getClickedPos();
        BlockState placed = BlockStates.toNative(state);
        if (!world.isLoaded(pos) || !placer.mayEdit(NativeValues.position(pos)) || !context.canPlace() || !placed.canSurvive(level, pos)
                || !level.isUnobstructed(placed, pos, CollisionContext.of(player)) || !level.setBlock(pos, placed, Block.UPDATE_ALL_IMMEDIATE)) {
            return Optional.empty();
        }
        BlockState now = level.getBlockState(pos);
        if (now.getBlock() == placed.getBlock()) {
            now.getBlock().setPlacedBy(level, pos, now, player, ItemStack.EMPTY);
        }
        PlacementSound.play(level, pos, placed, player);
        level.gameEvent(player, GameEvent.BLOCK_PLACE, pos);
        return Optional.of(NativeValues.position(pos));
    }
}
