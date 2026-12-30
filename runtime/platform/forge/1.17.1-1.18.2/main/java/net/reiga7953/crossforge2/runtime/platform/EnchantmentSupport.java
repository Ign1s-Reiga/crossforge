package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.eventbus.api.IEventBus;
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
        modBus.addGenericListener(Enchantment.class, EnchantmentSupport::onRegister);
    }

    private static void onRegister(RegistryEvent.Register<Enchantment> event) {
        ENCHANTMENTS.register((id, enchantment) -> Registration.register(event.getRegistry(), id, enchantment));
    }
}
