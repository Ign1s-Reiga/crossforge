package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.world.entity.LivingEntity;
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

    /** 作業台と砥石で、2 つを合わせて直せないようにする。1.21.11 までは {@link WornItem} がここを上書きするので、setNoCombineRepair では足りない。 */
    @Override
    public boolean isCombineRepairable(ItemStack stack) {
        return false;
    }

    /** @return ゲームに減らさせる分。いつも 0 */
    @Override
    public <T extends LivingEntity> int damageItem(ItemStack stack, int amount, T user, Consumer<Item> onBroken) {
        wear(stack, amount, user);
        return 0;
    }
}
