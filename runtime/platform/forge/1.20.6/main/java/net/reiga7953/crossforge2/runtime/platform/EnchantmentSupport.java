package net.reiga7953.crossforge2.runtime.platform;

import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegisterEvent;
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
        modBus.addListener((RegisterEvent event) -> event.register(ForgeRegistries.Keys.ENCHANTMENTS,
                helper -> ENCHANTMENTS.register((id, enchantment) -> helper.register(Locations.of(id), enchantment))));
    }
}
