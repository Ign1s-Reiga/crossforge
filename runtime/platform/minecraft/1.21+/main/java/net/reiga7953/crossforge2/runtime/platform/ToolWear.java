package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;

/** 耐久を減らす呼び出し。壊れたときの処理の渡し方が、1.21 で変わった。 */
final class ToolWear {
    private ToolWear() {
    }

    /** @return 壊れたら true */
    static boolean hurt(ItemStack stack, int amount, ServerLevel level, ServerPlayer player, EquipmentSlot slot) {
        boolean[] broken = {false};
        stack.hurtAndBreak(amount, level, player, item -> {
            broken[0] = true;
            player.onEquippedItemBroken(item, slot);
        });
        return broken[0];
    }
}
