package net.reiga7953.crossforge2.runtime.platform;

import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.reiga7953.crossforge2.spi.EquipmentCore;

/** 体力が減る直前のイベント。1.21 で、前と後の 2 つに分かれた。 */
final class StrikeEvents {
    private StrikeEvents() {
    }

    static void listen(IEventBus bus, EquipmentCore core) {
        // 黄色いハートで受ける分は、まだ引かれていない
        bus.addListener(EventPriority.LOWEST, (LivingDamageEvent.Pre event) ->
                EquipmentActions.strike(core, event.getSource(), event.getEntity(), event.getNewDamage() - event.getEntity().getAbsorptionAmount()));
    }
}
