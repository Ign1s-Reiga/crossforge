package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.ai.attributes.Attributes;
import net.minecraft.entity.ai.attributes.GlobalEntityTypeAttributes;
import net.minecraft.entity.passive.AnimalEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.ActionResultType;
import net.minecraft.util.Hand;
import net.minecraft.util.math.vector.Vector3d;
import net.minecraft.world.World;
import net.reiga7953.crossforge2.api.event.UseResult;
import net.reiga7953.crossforge2.runtime.CrossForgeRuntime;

/** {@link CrossForgeMob} のうち、1.16.1 で変わった所。能力値は、個体ではなく種類ごとに登録するようになった。 */
abstract class VersionedMob extends AnimalEntity {
    VersionedMob(EntityType<? extends AnimalEntity> type, World level) {
        super(type, level);
    }

    static void declareAttributes(EntityType<CrossForgeMob> type, MobKind kind) {
        // 順に、最大の体力と、動く速さ
        GlobalEntityTypeAttributes.put(type, func_233666_p_().func_233815_a_(Attributes.field_233818_a_, kind.factory.health())
                .func_233815_a_(Attributes.field_233821_d_, kind.factory.speed()).func_233813_a_());
    }

    /** 鞍などのバニラのアイテム。MOD のアイテムは、アイテムの側が受ける。 */
    @Override
    public ActionResultType func_230254_b_(PlayerEntity player, Hand hand) {
        UseResult result = CrossForgeRuntime.get().useVanillaItemOnMob(new PlatformPlayer(player), PlatformEntities.host(this),
                new PlatformStack(player.getHeldItem(hand)), NativeValues.hand(hand), new PlatformWorld(world));
        return result == UseResult.PASS ? super.func_230254_b_(player, hand) : NativeValues.result(result);
    }

    /** 速さの型の名前が、1.16.1 で変わった。 */
    @Override
    public void travel(Vector3d input) {
        if (!carried()) {
            super.travel(input);
        }
    }

    abstract boolean carried();

    static boolean onGround(Entity entity) {
        return entity.func_233570_aj_();
    }

    final void setBaseHealth(double max) {
        getAttribute(Attributes.field_233818_a_).setBaseValue(max);
    }
}
