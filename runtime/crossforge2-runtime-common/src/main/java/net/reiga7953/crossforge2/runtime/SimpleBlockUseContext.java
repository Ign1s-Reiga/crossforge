package net.reiga7953.crossforge2.runtime;

import net.reiga7953.crossforge2.api.event.BlockUseContext;
import net.reiga7953.crossforge2.api.event.Hand;
import net.reiga7953.crossforge2.api.item.CrossItemStack;
import net.reiga7953.crossforge2.api.world.BlockPosition;
import net.reiga7953.crossforge2.api.world.CrossPlayer;
import net.reiga7953.crossforge2.api.world.CrossWorld;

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
