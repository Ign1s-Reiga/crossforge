package net.reiga7953.crossforge2.runtime.platform;

import net.minecraftforge.eventbus.api.bus.BusGroup;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegisterEvent;
import net.reiga7953.crossforge2.spi.LootBackend;

import java.util.Optional;

/** チェストの戦利品の入口（設計書 43 章）。 */
final class LootSupport {
    static final PlatformLoot LOOT = new PlatformLoot(GearDrops.LIST);

    private LootSupport() {
    }

    static Optional<LootBackend> backend() {
        return Optional.of(LOOT);
    }

    /** 登録は、全 MOD の構築が終わったあとに来る。使う MOD が無ければ、何も登録しない。 */
    static void listen(BusGroup modBus) {
        RegisterEvent.getBus(modBus).addListener((RegisterEvent event) -> event.register(ForgeRegistries.Keys.GLOBAL_LOOT_MODIFIER_SERIALIZERS, helper -> {
            if (LOOT.core != null) {
                helper.register(Locations.of(PlatformLoot.CHESTS), ChestLoot.CODEC);
            }
        }));
    }
}
