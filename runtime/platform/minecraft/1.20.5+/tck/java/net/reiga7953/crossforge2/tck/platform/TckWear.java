package net.reiga7953.crossforge2.tck.platform;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;

/** ほかの MOD がアイテムの耐久を減らすときの口。1.20.5 で変わった。 */
final class TckWear {
    private TckWear() {
    }

    static void hurt(ItemStack stack, int amount, ServerPlayer player) {
        stack.hurtAndBreak(amount, player, EquipmentSlot.MAINHAND);
    }
}
