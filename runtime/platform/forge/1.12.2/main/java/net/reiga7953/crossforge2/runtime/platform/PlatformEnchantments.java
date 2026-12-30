package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.reiga7953.crossforge2.api.Id;
import net.reiga7953.crossforge2.api.enchantment.EnchantmentDef;
import net.reiga7953.crossforge2.api.item.CrossItemStack;
import net.reiga7953.crossforge2.spi.EnchantmentBackend;

import java.util.LinkedHashMap;
import java.util.Map;

/** 登録されたエンチャント。 */
public final class PlatformEnchantments implements EnchantmentBackend {
    private final Map<Id, Enchantment> all = new LinkedHashMap<>();

    @Override
    public Files files() {
        return Files.NONE;
    }

    /** 登録名は、MOD の preInit の間に付ける。あとで付けると、Forge が別の MOD の名前空間だと警告する。 */
    @Override
    public void registerEnchantment(Id id, EnchantmentDef def) {
        all.put(id, new CrossForgeEnchantment(id, def));
    }

    @Override
    public int level(Id id, CrossItemStack stack) {
        return EnchantmentHelper.getEnchantmentLevel(all.get(id), ((PlatformStack) stack).stack());
    }

    @SubscribeEvent
    public void onRegister(RegistryEvent.Register<Enchantment> event) {
        all.values().forEach(event.getRegistry()::register);
    }
}
