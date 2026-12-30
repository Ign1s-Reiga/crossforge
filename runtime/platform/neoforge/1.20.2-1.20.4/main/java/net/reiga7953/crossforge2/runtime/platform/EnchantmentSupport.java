package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.core.registries.Registries;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.RegisterEvent;
import net.reiga7953.crossforge2.spi.EnchantmentBackend;

import java.util.Optional;

/** エンチャントの入口（設計書 43 章）。 */
final class EnchantmentSupport {
    private static final PlatformEnchantments ENCHANTMENTS = new PlatformEnchantments();

    private EnchantmentSupport() {
    }

    static Optional<EnchantmentBackend> backend() {
        return Optional.of(ENCHANTMENTS);
    }

    static void listen(IEventBus modBus) {
        modBus.addListener((RegisterEvent event) -> event.register(Registries.ENCHANTMENT,
                helper -> ENCHANTMENTS.register((id, enchantment) -> helper.register(Locations.of(id), enchantment))));
    }
}
