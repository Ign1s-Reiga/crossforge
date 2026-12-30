package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentCategory;
import net.reiga7953.crossforge2.api.Id;
import net.reiga7953.crossforge2.api.enchantment.EnchantmentDef;
import net.reiga7953.crossforge2.spi.EnchantmentBackend;

/** 共通コードで定義したエンチャント。 */
final class CrossForgeEnchantment extends Enchantment {
    static final EnchantmentBackend.Files FILES = EnchantmentBackend.Files.NONE;

    private final EnchantmentDef def;

    /** 分類は、クリエイティブの一覧で本を並べる所にだけ使われる。付けられる物は {@link #canApplyAtEnchantingTable} で決まる。 */
    private CrossForgeEnchantment(EnchantmentDef def) {
        super(Rarity.valueOf(def.rarity().name()), EnchantmentCategory.BREAKABLE, EquipmentSlot.values());
        this.def = def;
    }

    static Enchantment create(Id id, EnchantmentDef def) {
        return new CrossForgeEnchantment(def);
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
    public int getMinCost(int level) {
        return def.cost(level);
    }

    @Override
    public int getMaxCost(int level) {
        return def.cost(level) + 30;
    }
}
