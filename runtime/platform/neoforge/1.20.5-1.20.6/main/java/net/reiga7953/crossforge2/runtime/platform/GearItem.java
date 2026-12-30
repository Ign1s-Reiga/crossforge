package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;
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

    /** @return ゲームに減らさせる分。いつも 0 */
    @Override
    public <T extends LivingEntity> int damageItem(ItemStack stack, int amount, T user, Runnable onBroken) {
        wear(stack, amount, user);
        return 0;
    }

    /** 作業台と砥石で、2 つを合わせて直せないようにする。 */
    @Override
    public boolean isRepairable(ItemStack stack) {
        return false;
    }

    /** この版は、攻撃力の名札を、値ではなく実体で見分ける。通信で届いたものは別の実体なので、書き直さないと、素手の分を足した合計が出ない。能力値の行は、このあとに足される。 */
    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        GearSupport.refresh(stack);
        super.appendHoverText(stack, context, lines, flag);
    }
}
