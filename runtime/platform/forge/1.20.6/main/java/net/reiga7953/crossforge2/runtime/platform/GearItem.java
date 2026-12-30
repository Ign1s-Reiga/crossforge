package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.reiga7953.crossforge2.api.registry.ItemDef;
import net.reiga7953.crossforge2.spi.GearCore;

import java.util.List;

/** 性能がデータで決まる道具と武器。 */
final class GearItem extends ComponentGear {
    GearItem(Properties properties, ItemDef def, GearCore core) {
        super(properties, def, core);
    }

    /**
     * @param user プレイヤーが使ったのでなければ null
     * @return ゲームに減らさせる分。いつも 0
     */
    @Override
    public int damageItem(ItemStack stack, int amount, RandomSource random, ServerPlayer user, Runnable onBroken) {
        wear(stack, amount, user);
        return 0;
    }

    /** この版は、攻撃力の名札を、値ではなく実体で見分ける。通信で届いたものは別の実体なので、書き直さないと、素手の分を足した合計が出ない。能力値の行は、このあとに足される。 */
    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        GearSupport.refresh(stack);
        super.appendHoverText(stack, context, lines, flag);
    }
}
