package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.reiga7953.crossforge2.api.Id;
import net.reiga7953.crossforge2.spi.MobFactory;

/** {@link CrossForgeMob} のうち、1.21.2 で変わった所。種類と能力値の作り方、湧くときの条件、乗っている人のキー。 */
abstract class VersionedMob extends Animal {
    VersionedMob(EntityType<? extends Animal> type, Level level) {
        super(type, level);
    }

    static EntityType<CrossForgeMob> type(Id id, MobFactory factory) {
        EntityType.Builder<CrossForgeMob> builder = EntityType.Builder.of(CrossForgeMob::new, MobCategory.CREATURE)
                .sized((float) factory.width(), (float) factory.height()).clientTrackingRange(10);
        // 引数は、データ変換にある名前かの確認にだけ使われる。自分の名前を渡すと、無いという警告が出る
        return builder.build("chicken");
    }

    static AttributeSupplier attributes(MobFactory factory) {
        return createMobAttributes().add(Attributes.MAX_HEALTH, factory.health()).add(Attributes.MOVEMENT_SPEED, factory.speed()).build();
    }

    static CrossForgeMob create(EntityType<CrossForgeMob> type, Level level) {
        return type.create(level);
    }

    /** 前のキー。届かなくなると、少しずつ 0 に近づく。 */
    static boolean forward(ServerPlayer player) {
        return player.zza > 0.1F;
    }

    /** 親は、歩きやすさ（草の上か明るさ）だけを見る。山の石と雪では合わないので、呼ばない。 */
    @Override
    public boolean checkSpawnRules(LevelAccessor level, MobSpawnType reason) {
        return maySpawn(level, checkAnimalSpawnRules(CrossForgeMob.typeOf(this), level, reason, blockPosition(), getRandom()));
    }

    /** @param asAnimal バニラの動物なら湧ける場所か */
    abstract boolean maySpawn(LevelAccessor level, boolean asAnimal);
}
