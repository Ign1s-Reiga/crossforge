package net.reiga7953.crossforge2.runtime;

import net.reiga7953.crossforge2.api.entity.CrossLiving;
import net.reiga7953.crossforge2.api.gear.GearDropContext;
import net.reiga7953.crossforge2.api.gear.GearHitContext;
import net.reiga7953.crossforge2.api.gear.GearMinedContext;
import net.reiga7953.crossforge2.api.item.CrossItemStack;
import net.reiga7953.crossforge2.api.world.BlockPosition;
import net.reiga7953.crossforge2.api.world.CrossBlockState;
import net.reiga7953.crossforge2.api.world.CrossPlayer;
import net.reiga7953.crossforge2.api.world.CrossWorld;

/** 当てる、掘る、落とす物を変える、の文脈。渡すインターフェースに無い項目は null。 */
record SimpleGearContext(CrossPlayer player, CrossItemStack stack, CrossLiving target, CrossWorld world, BlockPosition position, CrossBlockState state)
        implements GearHitContext, GearMinedContext, GearDropContext {
    static SimpleGearContext hit(EventScope scope, CrossPlayer player, CrossItemStack stack, CrossLiving target, CrossWorld world) {
        return new SimpleGearContext(scope.bind(CrossPlayer.class, player), scope.bind(CrossItemStack.class, stack), target,
                scope.bind(CrossWorld.class, world), null, null);
    }

    static SimpleGearContext mined(EventScope scope, CrossPlayer player, CrossItemStack stack, CrossWorld world, BlockPosition position, CrossBlockState state) {
        return new SimpleGearContext(scope.bind(CrossPlayer.class, player), scope.bind(CrossItemStack.class, stack), null,
                scope.bind(CrossWorld.class, world), position, state);
    }

    static SimpleGearContext drop(EventScope scope, CrossItemStack tool, CrossWorld world, BlockPosition position, CrossBlockState state) {
        return new SimpleGearContext(null, scope.bind(CrossItemStack.class, tool), null, scope.bind(CrossWorld.class, world), position, state);
    }
}
