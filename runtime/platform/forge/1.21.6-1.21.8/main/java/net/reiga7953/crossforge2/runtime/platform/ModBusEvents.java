package net.reiga7953.crossforge2.runtime.platform;

import net.minecraftforge.event.AddPackFindersEvent;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.eventbus.api.bus.BusGroup;

import java.util.function.Consumer;

/** {@link RegistrationEvents} と {@link MobSupport} のうち、受け取り口が MOD ごとのもの（getBus）から、全体で 1 つのもの（BUS）に替わったイベント。 */
final class ModBusEvents {
    private ModBusEvents() {
    }

    static void listen(BusGroup modBus, Consumer<AddPackFindersEvent> packs, Consumer<BuildCreativeModeTabContentsEvent> tabs) {
        AddPackFindersEvent.getBus(modBus).addListener(packs);
        BuildCreativeModeTabContentsEvent.getBus(modBus).addListener(tabs);
    }

    static void listenAttributes(BusGroup modBus, Consumer<EntityAttributeCreationEvent> attributes) {
        EntityAttributeCreationEvent.getBus(modBus).addListener(attributes);
    }
}
