package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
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
        return builder.build(ResourceKey.create(Registries.ENTITY_TYPE, Locations.of(id)));
    }

    static AttributeSupplier attributes(MobFactory factory) {
        return createAnimalAttributes().add(Attributes.MAX_HEALTH, factory.health()).add(Attributes.MOVEMENT_SPEED, factory.speed()).build();
    }

    static CrossForgeMob create(EntityType<CrossForgeMob> type, Level level) {
        return type.create(level, EntitySpawnReason.MOB_SUMMONED);
    }

    /** 前のキー。1.21.2 からは、変わったときだけ届く。 */
    static boolean forward(ServerPlayer player) {
        return player.getLastClientInput().forward();
    }

    /** 親は、歩きやすさ（草の上か明るさ）だけを見る。山の石と雪では合わないので、呼ばない。 */
    @Override
    public boolean checkSpawnRules(LevelAccessor level, EntitySpawnReason reason) {
        return maySpawn(level, checkAnimalSpawnRules(CrossForgeMob.typeOf(this), level, reason, blockPosition(), getRandom()));
    }

    /** @param asAnimal バニラの動物なら湧ける場所か */
    abstract boolean maySpawn(LevelAccessor level, boolean asAnimal);
}
