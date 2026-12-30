package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.reiga7953.crossforge2.api.registry.ItemDef;
import net.reiga7953.crossforge2.spi.GearCore;

import java.util.function.Consumer;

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
    public int damageItem(ItemStack stack, int amount, ServerLevel level, ServerPlayer user, boolean canBreak, Consumer<Item> onBroken) {
        wear(stack, amount, user);
        return 0;
    }
}
