package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.world.entity.ai.goal.Goal;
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
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        return mob.core.order().active();
    }

    @Override
    public void start() {
        next = 0;
    }

    @Override
    public void tick() {
        MobCore.Order order = mob.core.order();
        if (order.target().isEmpty()) {
            mob.getNavigation().stop();
        } else if (mob.tickCount >= next) {
            next = mob.tickCount + INTERVAL;
            Position to = order.target().get();
            mob.getNavigation().moveTo(to.x(), to.y(), to.z(), order.speed());
        }
    }

    @Override
    public void stop() {
        mob.getNavigation().stop();
    }
}
