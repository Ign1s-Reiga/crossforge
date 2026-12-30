package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.level.Level;
import net.reiga7953.crossforge2.spi.MobFactory;

/** {@link CrossForgeMob} のうち、1.20.5 で変わった所。送る値の宣言と、餌を持つ人に寄ってくる動き。 */
abstract class SyncedMob extends VersionedMob {
    static final EntityDataAccessor<String> SYNCED = SynchedEntityData.defineId(SyncedMob.class, EntityDataSerializers.STRING);

    SyncedMob(EntityType<? extends Animal> type, Level level) {
        super(type, level);
    }

    /** 親のコンストラクタからも呼ばれる。 */
    abstract MobFactory factory();

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(SYNCED, "");
    }

    /** 段の倍率。親のコンストラクタから聞かれる間は、送る値がまだ無い。 */
    final float stageScale() {
        return (float) factory().body(getEntityData() == null ? "" : getEntityData().get(SYNCED)).scale();
    }

    @Override
    protected EntityDimensions getDefaultDimensions(Pose pose) {
        return super.getDefaultDimensions(pose).scale(stageScale());
    }

    final Goal tempt(double speed) {
        return new TemptGoal(this, speed, this::isFood, false);
    }
}
