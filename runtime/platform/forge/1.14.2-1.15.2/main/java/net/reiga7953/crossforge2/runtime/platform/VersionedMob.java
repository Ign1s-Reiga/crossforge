package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.passive.AnimalEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.Hand;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.reiga7953.crossforge2.api.event.UseResult;
import net.reiga7953.crossforge2.runtime.CrossForgeRuntime;
import net.reiga7953.crossforge2.spi.MobFactory;

/** {@link CrossForgeMob} のうち、1.16.1 で変わった所。能力値は、個体ではなく種類ごとに登録するようになった。 */
abstract class VersionedMob extends AnimalEntity {
    VersionedMob(EntityType<? extends AnimalEntity> type, World level) {
        super(type, level);
    }

    static void declareAttributes(EntityType<CrossForgeMob> type, MobKind kind) {
    }

    /** 親のコンストラクタから呼ばれる。 */
    @Override
    protected void registerAttributes() {
        super.registerAttributes();
        MobFactory factory = MobKind.of(getType()).factory;
        getAttribute(SharedMonsterAttributes.MAX_HEALTH).setBaseValue(factory.health());
        getAttribute(SharedMonsterAttributes.MOVEMENT_SPEED).setBaseValue(factory.speed());
    }

    /** 鞍などのバニラのアイテム。MOD のアイテムは、アイテムの側が受ける。 */
    @Override
    public boolean processInteract(PlayerEntity player, Hand hand) {
        UseResult result = CrossForgeRuntime.get().useVanillaItemOnMob(new PlatformPlayer(player), PlatformEntities.host(this),
                new PlatformStack(player.getHeldItem(hand)), NativeValues.hand(hand), new PlatformWorld(world));
        return result == UseResult.PASS ? super.processInteract(player, hand) : result != UseResult.FAIL;
    }

    /** 速さの型の名前が、1.16.1 で変わった。 */
    @Override
    public void travel(Vec3d input) {
        if (!carried()) {
            super.travel(input);
        }
    }

    abstract boolean carried();

    static boolean onGround(Entity entity) {
        return entity.onGround;
    }

    final void setBaseHealth(double max) {
        getAttribute(SharedMonsterAttributes.MAX_HEALTH).setBaseValue(max);
    }
}
