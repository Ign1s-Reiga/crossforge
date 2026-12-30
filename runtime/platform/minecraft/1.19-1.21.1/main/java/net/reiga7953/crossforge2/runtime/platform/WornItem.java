package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.world.item.ItemStack;
import net.reiga7953.crossforge2.api.registry.ItemDef;

/** クラフトに使うと、消えずに耐久が 1 減るアイテム（{@link ItemDef#damagedByCrafting}）。 */
class WornItem extends DescribedItem {
    WornItem(Properties properties, ItemDef def) {
        super(properties, def);
    }

    @Override
    public boolean hasCraftingRemainingItem(ItemStack stack) {
        return def.isDamagedByCrafting() || super.hasCraftingRemainingItem(stack);
    }

    /** 渡されたスタックは、同じ素材で何度も使われるので変えない。 */
    @Override
    public ItemStack getCraftingRemainingItem(ItemStack stack) {
        if (!def.isDamagedByCrafting()) {
            return super.getCraftingRemainingItem(stack);
        }
        if (stack.getDamageValue() + 1 >= stack.getMaxDamage()) {
            return ItemStack.EMPTY;
        }
        ItemStack worn = stack.copy();
        worn.setCount(1);
        worn.setDamageValue(stack.getDamageValue() + 1);
        return worn;
    }

    /** 2 つを合わせる修理では、合わせた 2 つも残って増えるので、できないようにする。1.20.6 からの Forge では呼ばれない。 */
    public boolean isRepairable(ItemStack stack) {
        return !def.isDamagedByCrafting() && stack.isDamageableItem();
    }
}
