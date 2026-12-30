package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.reiga7953.crossforge2.api.registry.ItemDef;

/** 色のある、道具でないアイテム。1.21.4 から、色は {@link ColorComponents} が部品に書く。 */
final class ColoredItem extends CrossForgeItem {
    ColoredItem(Properties properties, ItemDef def) {
        super(properties, def);
    }

    @Override
    public ItemStack getDefaultInstance() {
        ItemStack stack = super.getDefaultInstance();
        GearSupport.refresh(stack);
        return stack;
    }

    /** コマンド、レシピ、ほかの MOD が作ったものは、持ち物に入ってから直す。 */
    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity holder, int slot, boolean selected) {
        if (!level.isClientSide() && holder.tickCount % 20 == 0) {
            GearSupport.refresh(stack);
        }
    }
}
