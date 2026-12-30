package net.reiga7953.crossforge2.runtime.platform;

import net.minecraftforge.eventbus.api.IEventBus;
import net.reiga7953.crossforge2.spi.LootBackend;

import java.util.Optional;

/** チェストの戦利品の入口（設計書 43 章）。 */
final class LootSupport {
    private LootSupport() {
    }

    static Optional<LootBackend> backend() {
        return Optional.of(new ChestLoot());
    }

    /** この版の足し方には、登録するものが無い。 */
    static void listen(IEventBus modBus) {
    }
}
