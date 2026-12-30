package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.reiga7953.crossforge2.api.registry.ItemDef;

/** クラフトに使うと、消えずに耐久が 1 減るアイテム（{@link ItemDef#damagedByCrafting}）。2 つを合わせる修理は {@link RepairRecipe} が止める。 */
class WornItem extends DescribedItem {
    WornItem(Properties properties, ItemDef def) {
        super(properties, def);
    }

    /** 渡されたスタックは、同じ素材で何度も使われるので変えない。 */
    @Override
    public ItemStackTemplate getCraftingRemainder(ItemStack stack) {
        if (!def.isDamagedByCrafting()) {
            return super.getCraftingRemainder(stack);
        }
        if (stack.getDamageValue() + 1 >= stack.getMaxDamage()) {
            return null;
        }
        ItemStack worn = stack.copyWithCount(1);
        worn.setDamageValue(stack.getDamageValue() + 1);
        return ItemStackTemplate.fromNonEmptyStack(worn);
    }
}
