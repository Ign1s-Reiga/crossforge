package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.enchantment.EnchantmentType;
import net.minecraft.inventory.EquipmentSlotType;
import net.minecraft.item.ItemStack;
import net.reiga7953.crossforge2.api.enchantment.EnchantmentDef;

/** 共通コードで定義したエンチャント。 */
final class CrossForgeEnchantment extends Enchantment {
    private final EnchantmentDef def;

    /** 分類は、クリエイティブの一覧で本を並べる所にだけ使われる。付けられる物は {@link #canApplyAtEnchantingTable} で決まる。 */
    CrossForgeEnchantment(EnchantmentDef def) {
        super(Rarity.valueOf(def.rarity().name()), EnchantmentType.BREAKABLE, EquipmentSlotType.values());
        this.def = def;
    }

    /** 台だけでなく、金床とコマンドもここを通る。 */
    @Override
    public boolean canApplyAtEnchantingTable(ItemStack stack) {
        return EquipmentKinds.of(stack).filter(def.kinds()::contains).isPresent();
    }

    @Override
    public int getMaxLevel() {
        return def.maxLevel();
    }

    @Override
    public int getMinEnchantability(int level) {
        return def.cost(level);
    }

    /** 1.14.2 には上限が無く、呼ばれない。{@code @Override} を付けると、そこでコンパイルできない。 */
    public int getMaxEnchantability(int level) {
        return def.cost(level) + 30;
    }

    static int level(Enchantment enchantment, ItemStack stack) {
        return EnchantmentHelper.getEnchantmentLevel(enchantment, stack);
    }
}
