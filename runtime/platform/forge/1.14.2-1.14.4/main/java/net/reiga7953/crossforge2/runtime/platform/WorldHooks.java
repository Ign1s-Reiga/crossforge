package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.block.BlockState;
import net.minecraft.block.IGrowable;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.shapes.ISelectionContext;
import net.minecraft.world.IWorld;
import net.minecraft.world.World;

/** ワールドの呼び出しのうち、1.15 で変わったもの。 */
final class WorldHooks {
    private WorldHooks() {
    }

    /** 体が何にも当たらないか。 */
    static boolean isFree(World level, Entity entity, AxisAlignedBB body) {
        return level.func_195586_b(entity, body);
    }

    /** 置くブロックが、生き物などに重ならないか。 */
    static boolean fits(World level, BlockState placed, BlockPos pos, PlayerEntity player) {
        return level.func_217350_a(placed, pos, ISelectionContext.forEntity(player));
    }

    /** サーバーの側だけで呼ぶ。 */
    static void grow(IGrowable block, World level, BlockPos pos, BlockState state) {
        block.func_176474_b(level, level.getRandom(), pos, state);
    }

    static boolean canSeeSky(World level, BlockPos pos) {
        return level.func_217337_f(pos);
    }

    /** 時刻と天気で暗くしない明るさ。 */
    static int light(IWorld level, BlockPos pos) {
        return level.func_201669_a(pos, 0);
    }
}
