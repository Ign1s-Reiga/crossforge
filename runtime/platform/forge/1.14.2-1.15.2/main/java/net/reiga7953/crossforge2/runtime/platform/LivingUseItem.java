package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Hand;
import net.reiga7953.crossforge2.api.event.UseResult;
import net.reiga7953.crossforge2.runtime.CrossForgeRuntime;

/** 生き物を右クリックしたことを、MOD に渡すアイテム。戻り値の型が、1.16.1 で変わった。 */
abstract class LivingUseItem extends Item {
    LivingUseItem(Properties properties) {
        super(properties);
    }

    /** クリエイティブモードでは、渡されるスタックは写しで、書いたデータが捨てられる。手に持っている実物を使う。 */
    @Override
    public boolean itemInteractionForEntity(ItemStack stack, PlayerEntity player, LivingEntity target, Hand hand) {
        UseResult result = CrossForgeRuntime.get().useItemOnLiving(new PlatformPlayer(player), PlatformEntities.host(target),
                new PlatformStack(player.getHeldItem(hand)), NativeValues.hand(hand), new PlatformWorld(player.world));
        return result == UseResult.SUCCESS || result == UseResult.CONSUME;
    }
}
