package dev.crossforge.runtime;

import dev.crossforge.api.event.Hand;
import dev.crossforge.api.event.ItemUseContext;
import dev.crossforge.api.item.CrossItemStack;
import dev.crossforge.api.world.CrossPlayer;
import dev.crossforge.api.world.CrossWorld;

/** 使用イベントの文脈。backend は包んだ値を渡すだけでよい。 */
public final class SimpleItemUseContext implements ItemUseContext {
    private final CrossPlayer player;
    private final CrossItemStack stack;
    private final Hand hand;
    private final CrossWorld world;

    public SimpleItemUseContext(CrossPlayer player, CrossItemStack stack, Hand hand, CrossWorld world) {
        this.player = player;
        this.stack = stack;
        this.hand = hand;
        this.world = world;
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
