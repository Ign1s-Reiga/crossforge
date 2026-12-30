package net.reiga7953.crossforge2.runtime.platform;

import net.reiga7953.crossforge2.spi.EnchantmentBackend;

import java.util.Optional;

/** エンチャントの入口（設計書 43 章）。 */
final class EnchantmentSupport {
    private EnchantmentSupport() {
    }

    static Optional<EnchantmentBackend> backend() {
        return Optional.of(new PlatformEnchantments());
    }

    /** データで決まるので、登録するものは無い。 */
    static void listen(Object modBus) {
    }
}
