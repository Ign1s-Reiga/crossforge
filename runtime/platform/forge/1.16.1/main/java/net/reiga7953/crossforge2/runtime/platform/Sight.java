package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.Direction;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.BlockRayTraceResult;
import net.minecraft.util.math.RayTraceContext;
import net.minecraft.util.math.vector.Vector3d;
import net.reiga7953.crossforge2.api.world.Position;
import net.reiga7953.crossforge2.runtime.Arguments;

/** プレイヤーの視線。向きと位置のクラスの名前は、1.16 で変わる。 */
final class Sight {
    private Sight() {
    }

    /** {@code getLook} は頭の向きを使うので 1 tick 遅れる。 */
    private static Vector3d end(PlayerEntity player, double distance) {
        return player.getEyePosition(1).add(player.getLookVec().scale(distance));
    }

    static Position point(PlayerEntity player, double distance) {
        Vector3d point = end(player, distance);
        return Position.of(point.x, point.y, point.z);
    }

    /** 視線の通るチャンクがそろっていなければ null。 */
    static BlockRayTraceResult block(PlayerEntity player, boolean fluids) {
        Vector3d from = player.getEyePosition(1);
        Vector3d to = end(player, Arguments.REACH);
        if (!new PlatformWorld(player.world).areChunksLoaded(new AxisAlignedBB(from, to))) {
            return null;
        }
        return player.world.rayTraceBlocks(new RayTraceContext(from, to, RayTraceContext.BlockMode.OUTLINE,
                fluids ? RayTraceContext.FluidMode.SOURCE_ONLY : RayTraceContext.FluidMode.NONE, player));
    }

    static BlockRayTraceResult click(BlockPos pos, Direction side) {
        return new BlockRayTraceResult(new Vector3d(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5), side, pos, false);
    }
}
