package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.block.BlockState;
import net.minecraft.block.SoundType;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntitySize;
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
import net.minecraft.util.math.RayTraceResult;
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

    static Position pointInSight(PlayerEntity player, double distance) {
        Arguments.sight(distance);
        return Sight.point(player, distance);
    }

    static Optional<BlockHit> lookedAtBlock(PlayerEntity player, boolean fluids) {
        BlockRayTraceResult hit = Sight.block(player, fluids);
        return hit == null || hit.getType() == RayTraceResult.Type.MISS ? Optional.empty()
                : Optional.of(new BlockHit(NativeValues.position(hit.getPos()), NativeValues.direction(hit.getFace())));
    }

    static void launch(PlayerEntity player, double x, double y, double z) {
        Arguments.speed(x, y, z);
        if (player instanceof ServerPlayerEntity) {
            player.setMotion(x, y, z);
            // 変えた速さを、本人のクライアントにも送る
            player.velocityChanged = true;
        }
    }

    static boolean teleport(PlayerEntity player, Position feet) {
        Arguments.position(feet);
        if (!(player instanceof ServerPlayerEntity) || !player.isAlive() || player.isSleeping()) {
            return false;
        }
        World level = player.world;
        EntitySize size = player.getSize(Pose.STANDING);
        AxisAlignedBB body = new AxisAlignedBB(feet.x() - size.width / 2, feet.y(), feet.z() - size.width / 2,
                feet.x() + size.width / 2, feet.y() + size.height, feet.z() + size.width / 2);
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
        return !World.isYOutOfBounds((int) Math.floor(body.minY)) && !World.isYOutOfBounds((int) Math.floor(body.maxY))
                && level.getWorldBorder().contains(body) && new PlatformWorld(level).areChunksLoaded(body) && WorldHooks.isFree(level, entity, body);
    }

    static void showMessage(PlayerEntity player, String key, Object... args) {
        TranslatedText text = new TranslatedText(key, Arrays.asList(args));
        if (player instanceof ServerPlayerEntity) {
            player.sendStatusMessage(new TranslationTextComponent(text.key(), text.args().toArray()), true);
        }
    }

    /** バニラのブロックのアイテムと同じ順に調べて置く。最後の {@code onBlockPlacedBy} で、置いた人がブロックに伝わる。 */
    static Optional<BlockPosition> placeBlock(PlatformPlayer placer, BlockHit hit, CrossBlockState state) {
        PlayerEntity player = placer.player();
        World level = player.world;
        PlatformWorld world = new PlatformWorld(level);
        BlockPos clicked = NativeValues.position(hit.position());
        if (level.isRemote() || !world.isLoaded(clicked)) {
            return Optional.empty();
        }
        // 手に持ったもの以外を渡すコンストラクタは、1.15.2 まで外に見せていない
        BlockItemUseContext context = new BlockItemUseContext(level, player, Hand.MAIN_HAND, ItemStack.EMPTY,
                Sight.click(clicked, NativeValues.direction(hit.side()))) {
        };
        BlockPos pos = context.getPos();
        BlockState placed = BlockStates.toNative(state);
        if (!world.isLoaded(pos) || !placer.mayEdit(NativeValues.position(pos)) || !context.canPlace() || !placed.isValidPosition(level, pos)
                || !WorldHooks.fits(level, placed, pos, player)
                || !level.setBlockState(pos, placed, Constants.BlockFlags.DEFAULT_AND_RERENDER)) {
            return Optional.empty();
        }
        BlockState now = level.getBlockState(pos);
        if (now.getBlock() == placed.getBlock()) {
            now.getBlock().onBlockPlacedBy(level, pos, now, player, ItemStack.EMPTY);
        }
        SoundType sound = placed.getSoundType(level, pos, player);
        level.playSound(null, pos, sound.getPlaceSound(), SoundCategory.BLOCKS, (sound.getVolume() + 1) / 2, sound.getPitch() * 0.8F);
        return Optional.of(NativeValues.position(pos));
    }
}
