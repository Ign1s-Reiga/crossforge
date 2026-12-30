package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.world.item.ItemStack;
import net.reiga7953.crossforge2.api.registry.ItemDef;

/** クラフトに使うと、消えずに耐久が 1 減るアイテム（{@link ItemDef#damagedByCrafting}）。 */
class WornItem extends DescribedItem {
    WornItem(Properties properties, ItemDef def) {
        super(properties, def);
    }

    /** 渡されたスタックは、同じ素材で何度も使われるので変えない。 */
    @Override
    public ItemStack getCraftingRemainder(ItemStack stack) {
        if (!def.isDamagedByCrafting()) {
            return super.getCraftingRemainder(stack);
        }
        if (stack.getDamageValue() + 1 >= stack.getMaxDamage()) {
            return ItemStack.EMPTY;
        }
        ItemStack worn = stack.copyWithCount(1);
        worn.setDamageValue(stack.getDamageValue() + 1);
        return worn;
    }

    /** 2 つを合わせる修理では、合わせた 2 つも残って増えるので、できないようにする。Forge では呼ばれない。1.21.3 までの NeoForge での名前は isRepairable。 */
    public boolean isCombineRepairable(ItemStack stack) {
        return !def.isDamagedByCrafting() && stack.isDamageableItem();
    }

    public boolean isRepairable(ItemStack stack) {
        return isCombineRepairable(stack);
    }
}
