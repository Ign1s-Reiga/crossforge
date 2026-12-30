package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.world.item.ItemInstance;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.reiga7953.crossforge2.api.registry.ItemDef;

/** クラフトに使うと、消えずに耐久が 1 減るアイテム（{@link ItemDef#damagedByCrafting}）。 */
class WornItem extends DescribedItem {
    /** 2 つを合わせる修理では、合わせた 2 つも残って増えるので、できないようにする。 */
    WornItem(Properties properties, ItemDef def) {
        super(def.isDamagedByCrafting() ? properties.setNoCombineRepair() : properties, def);
    }

    /** 渡されたものは、同じ素材で何度も使われるので変えない。 */
    @Override
    public ItemStackTemplate getCraftingRemainder(ItemInstance instance) {
        if (!def.isDamagedByCrafting()) {
            return super.getCraftingRemainder(instance);
        }
        ItemStack worn = instance instanceof ItemStack stack ? stack.copyWithCount(1) : ((ItemStackTemplate) instance).withCount(1).create();
        if (worn.getDamageValue() + 1 >= worn.getMaxDamage()) {
            return null;
        }
        worn.setDamageValue(worn.getDamageValue() + 1);
        return ItemStackTemplate.fromNonEmptyStack(worn);
    }
}
