package net.reiga7953.crossforge2.runtime.platform;

import net.reiga7953.crossforge2.api.Id;
import net.reiga7953.crossforge2.api.enchantment.EnchantmentDef;
import net.reiga7953.crossforge2.api.item.CrossItemStack;
import net.reiga7953.crossforge2.spi.EnchantmentBackend;

/** エンチャント。この版からはデータで決まるので、共通部が仮想のデータパックに書き、ここでは段だけを読む。 */
final class PlatformEnchantments implements EnchantmentBackend {
    @Override
    public Files files() {
        return Files.ALL;
    }

    @Override
    public void registerEnchantment(Id id, EnchantmentDef def) {
    }

    /** レジストリはワールドごとに作り直されるので、スタックに付いているものから、名前で探す。 */
    @Override
    public int level(Id id, CrossItemStack stack) {
        for (var entry : ((PlatformStack) stack).stack().getEnchantments().entrySet()) {
            if (entry.getKey().is(Locations.of(id))) {
                return entry.getIntValue();
            }
        }
        return 0;
    }
}
