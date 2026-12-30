package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.enchantment.Enchantment;
import net.reiga7953.crossforge2.api.Id;
import net.reiga7953.crossforge2.api.enchantment.EnchantmentDef;
import net.reiga7953.crossforge2.api.item.CrossItemStack;
import net.reiga7953.crossforge2.spi.EnchantmentBackend;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.BiConsumer;

/** 登録されたエンチャント。レジストリに入れるのは EnchantmentSupport。 */
final class PlatformEnchantments implements EnchantmentBackend {
    private final Map<Id, EnchantmentDef> defs = new LinkedHashMap<>();
    private final Map<Id, Enchantment> all = new HashMap<>();

    @Override
    public Files files() {
        return Files.NONE;
    }

    @Override
    public void registerEnchantment(Id id, EnchantmentDef def) {
        defs.put(id, def);
    }

    /** レジストリの順番が来たときに呼ぶ。 */
    void register(BiConsumer<Id, Enchantment> registry) {
        defs.forEach((id, def) -> {
            Enchantment enchantment = new CrossForgeEnchantment(def);
            all.put(id, enchantment);
            registry.accept(id, enchantment);
        });
    }

    @Override
    public int level(Id id, CrossItemStack stack) {
        return CrossForgeEnchantment.level(all.get(id), ((PlatformStack) stack).stack());
    }
}
