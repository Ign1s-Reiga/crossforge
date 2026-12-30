package net.reiga7953.crossforge2.runtime.platform;

import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.level.block.BreakBlockEvent;
import net.reiga7953.crossforge2.spi.EquipmentCore;

/** ブロックが壊れる直前のイベント。 */
final class BreakEvents {
    private BreakEvents() {
    }

    static void listen(IEventBus bus, EquipmentCore core) {
        bus.addListener(EventPriority.LOWEST, (BreakBlockEvent event) -> EquipmentActions.breaking(core, event.getPlayer(), event.getPos(), event.getState()));
    }
}
