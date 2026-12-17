package dev.crossforge.runtime;

import dev.crossforge.api.event.BlockUseContext;
import dev.crossforge.api.event.Hand;
import dev.crossforge.api.item.CrossItemStack;
import dev.crossforge.api.world.BlockPosition;
import dev.crossforge.api.world.CrossPlayer;
import dev.crossforge.api.world.CrossWorld;

/** ブロックの使用イベントの文脈。 */
final class SimpleBlockUseContext extends SimpleItemUseContext implements BlockUseContext {
    private final BlockPosition position;

    SimpleBlockUseContext(EventScope scope, CrossPlayer player, CrossItemStack stack, Hand hand, CrossWorld world, BlockPosition position) {
        super(scope, player, stack, hand, world);
        this.position = position;
    }

    @Override
    public BlockPosition position() {
        return position;
    }
}
