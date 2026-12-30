package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.core.registries.Registries;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.eventbus.api.bus.BusGroup;
import net.minecraftforge.registries.RegisterEvent;
import net.reiga7953.crossforge2.api.Side;
import net.reiga7953.crossforge2.spi.MobBackend;

import java.util.Optional;

/** 独自の生き物を、ゲームに登録する。湧く条件は個体が見るので、配置は登録しない。 */
final class MobSupport {
    private static final PlatformMobs MOBS = new PlatformMobs();

    private MobSupport() {
    }

    static Optional<MobBackend> backend() {
        return Optional.of(MOBS);
    }

    static void listen(BusGroup modBus) {
        RegisterEvent.getBus(modBus).addListener(MobSupport::onRegister);
        ModBusEvents.listenAttributes(modBus, MobSupport::onAttributes);
        if (PlatformEnvironment.side() == Side.CLIENT) {
            ClientMobs.listen(modBus, MOBS);
        }
    }

    private static void onRegister(RegisterEvent event) {
        event.register(Registries.ENTITY_TYPE, helper -> MOBS.kinds.forEach((id, kind) -> helper.register(Locations.of(id), kind.create(id))));
    }

    private static void onAttributes(EntityAttributeCreationEvent event) {
        MOBS.kinds.values().forEach(kind -> event.put(kind.type, VersionedMob.attributes(kind.factory)));
    }
}
