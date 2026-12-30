package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.enchantment.Enchantment;
import net.reiga7953.crossforge2.api.Id;
import net.reiga7953.crossforge2.api.enchantment.EnchantmentDef;
import net.reiga7953.crossforge2.spi.EnchantmentBackend;

/** 共通コードで定義したエンチャント。付けられる物は、共通部がデータパックに書くタグで決まる。 */
final class CrossForgeEnchantment {
    static final EnchantmentBackend.Files FILES = EnchantmentBackend.Files.TAGS;

    private CrossForgeEnchantment() {
    }

    /** 重みと金床の費用は、バニラの同じ珍しさのものに合わせる。 */
    static Enchantment create(Id id, EnchantmentDef def) {
        int rarity = def.rarity().ordinal();
        int perLevel = def.cost(2) - def.cost(1);
        return new Enchantment(Enchantment.definition(TagKey.create(Registries.ITEM, Locations.of(id.namespace(), "enchantable/" + id.path())),
                new int[] {10, 5, 2, 1}[rarity], def.maxLevel(), Enchantment.dynamicCost(def.cost(1), perLevel), Enchantment.dynamicCost(def.cost(1) + 30, perLevel),
                1 << rarity, EquipmentSlot.values()));
    }
}
