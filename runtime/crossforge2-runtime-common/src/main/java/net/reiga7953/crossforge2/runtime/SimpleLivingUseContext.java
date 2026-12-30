package net.reiga7953.crossforge2.runtime;

import net.reiga7953.crossforge2.api.entity.CrossLiving;
import net.reiga7953.crossforge2.api.entity.LivingUseContext;
import net.reiga7953.crossforge2.api.event.Hand;
import net.reiga7953.crossforge2.api.item.CrossItemStack;
import net.reiga7953.crossforge2.api.world.CrossPlayer;
import net.reiga7953.crossforge2.api.world.CrossWorld;

/** 生き物を右クリックしたイベントの文脈。 */
final class SimpleLivingUseContext extends SimpleItemUseContext implements LivingUseContext {
    private final CrossLiving target;

    SimpleLivingUseContext(EventScope scope, CrossPlayer player, CrossLiving target, CrossItemStack stack, Hand hand, CrossWorld world) {
        super(scope, player, stack, hand, world);
        this.target = target;
    }

    @Override
    public CrossLiving target() {
        return target;
    }
}
