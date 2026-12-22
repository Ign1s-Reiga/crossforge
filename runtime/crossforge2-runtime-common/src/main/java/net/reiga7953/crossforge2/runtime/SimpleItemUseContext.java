package net.reiga7953.crossforge2.runtime;

import net.reiga7953.crossforge2.api.event.Hand;
import net.reiga7953.crossforge2.api.event.ItemUseContext;
import net.reiga7953.crossforge2.api.item.CrossItemStack;
import net.reiga7953.crossforge2.api.world.CrossPlayer;
import net.reiga7953.crossforge2.api.world.CrossWorld;

/** 使用イベントの文脈。 */
class SimpleItemUseContext implements ItemUseContext {
    private final CrossPlayer player;
    private final CrossItemStack stack;
    private final Hand hand;
    private final CrossWorld world;

    SimpleItemUseContext(EventScope scope, CrossPlayer player, CrossItemStack stack, Hand hand, CrossWorld world) {
        this.player = scope.bind(CrossPlayer.class, player);
        this.stack = scope.bind(CrossItemStack.class, stack);
        this.hand = hand;
        this.world = scope.bind(CrossWorld.class, world);
    }

    @Override
    public CrossPlayer player() {
        return player;
    }

    @Override
    public CrossItemStack stack() {
        return stack;
    }

    @Override
    public Hand hand() {
        return hand;
    }

    @Override
    public CrossWorld world() {
        return world;
    }

    @Override
    public boolean isClientWorld() {
        return world.isClient();
    }
}
