package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.world.item.ItemStack;
import net.reiga7953.crossforge2.api.registry.ItemDef;

/** クラフトに使うと、消えずに耐久が 1 減るアイテム（{@link ItemDef#damagedByCrafting}）。 */
class WornItem extends DescribedItem {
    WornItem(Properties properties, ItemDef def) {
        super(properties, def);
    }

    @Override
    public boolean hasContainerItem(ItemStack stack) {
        return def.isDamagedByCrafting() || super.hasContainerItem(stack);
    }

    /** 渡されたスタックは、同じ素材で何度も使われるので変えない。 */
    @Override
    public ItemStack getContainerItem(ItemStack stack) {
        if (!def.isDamagedByCrafting()) {
            return super.getContainerItem(stack);
        }
        if (stack.getDamageValue() + 1 >= stack.getMaxDamage()) {
            return ItemStack.EMPTY;
        }
        ItemStack worn = stack.copy();
        worn.setCount(1);
        worn.setDamageValue(stack.getDamageValue() + 1);
        return worn;
    }

    /** 2 つを合わせる修理では、合わせた 2 つも残って増えるので、できないようにする。 */
    @Override
    public boolean isRepairable(ItemStack stack) {
        return !def.isDamagedByCrafting() && stack.isDamageableItem();
    }
}
