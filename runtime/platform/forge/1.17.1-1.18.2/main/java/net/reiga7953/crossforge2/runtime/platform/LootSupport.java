package net.reiga7953.crossforge2.runtime.platform;

import net.minecraftforge.common.loot.GlobalLootModifierSerializer;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.reiga7953.crossforge2.spi.LootBackend;

import java.util.Optional;

/** チェストの戦利品の入口（設計書 43 章）。 */
final class LootSupport {
    static final PlatformLoot LOOT = new PlatformLoot("forge");

    private LootSupport() {
    }

    static Optional<LootBackend> backend() {
        return Optional.of(LOOT);
    }

    static void listen(IEventBus modBus) {
        modBus.addGenericListener(GlobalLootModifierSerializer.class, LootSupport::onRegister);
    }

    /** 登録は、全 MOD の構築が終わったあとに来る。使う MOD が無ければ、何も登録しない。 */
    private static void onRegister(RegistryEvent.Register<GlobalLootModifierSerializer<?>> event) {
        if (LOOT.core != null) {
            Registration.register(event.getRegistry(), PlatformLoot.CHESTS, new ChestLoot.Serializer());
        }
    }
}
