package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.entity.ai.goal.Goal;
import net.reiga7953.crossforge2.api.world.Position;
import net.reiga7953.crossforge2.spi.MobCore;

import java.util.EnumSet;

/** 共通部が持つ指示のとおりに、歩くか止まる。 */
final class OrderGoal extends Goal {
    /** 道を探し直す間隔。 */
    private static final int INTERVAL = 10;

    private final CrossForgeMob mob;
    private int next;

    OrderGoal(CrossForgeMob mob) {
        this.mob = mob;
        setMutexFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean shouldExecute() {
        return mob.core.order().active();
    }

    @Override
    public void startExecuting() {
        next = 0;
    }

    @Override
    public void tick() {
        MobCore.Order order = mob.core.order();
        if (!order.target().isPresent()) {
            mob.getNavigator().clearPath();
        } else if (mob.ticksExisted >= next) {
            next = mob.ticksExisted + INTERVAL;
            Position to = MobCore.Order.step(Position.of(mob.getPositionVec().x, mob.getPositionVec().y, mob.getPositionVec().z), order.target().get());
            mob.getNavigator().tryMoveToXYZ(to.x(), to.y(), to.z(), order.speed());
        }
    }

    @Override
    public void resetTask() {
        mob.getNavigator().clearPath();
    }
}
