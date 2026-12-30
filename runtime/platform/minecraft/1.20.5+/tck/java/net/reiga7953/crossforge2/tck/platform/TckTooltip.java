package net.reiga7953.crossforge2.tck.platform;

import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

/** アイテムの説明を集める方法が、Minecraft の版で違う。 */
final class TckTooltip {
    private TckTooltip() {
    }

    static List<Component> lines(ItemStack stack, Player player) {
        return stack.getTooltipLines(Item.TooltipContext.EMPTY, player, TooltipFlag.NORMAL);
    }
}
