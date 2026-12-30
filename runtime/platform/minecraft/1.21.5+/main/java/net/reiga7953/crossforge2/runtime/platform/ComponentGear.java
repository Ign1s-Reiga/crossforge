package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.reiga7953.crossforge2.api.registry.ItemDef;
import net.reiga7953.crossforge2.spi.GearCore;

/** 最大耐久と能力値を、{@link GearComponents} が部品に書く道具と武器。耐久の減らし方は、ローダーごとの GearItem にある。 */
abstract class ComponentGear extends GearTool {
    ComponentGear(Properties properties, ItemDef def, GearCore core) {
        super(properties, def, core);
    }

    @Override
    public ItemStack getDefaultInstance() {
        ItemStack stack = super.getDefaultInstance();
        GearSupport.refresh(stack);
        return stack;
    }

    /** コマンド、レシピ、ほかの MOD が作ったものは、持ち物に入ってから直す。 */
    @Override
    public void inventoryTick(ItemStack stack, ServerLevel level, Entity holder, EquipmentSlot slot) {
        if (holder.tickCount % 20 == 0) {
            GearSupport.refresh(stack);
        }
    }

    @Override
    public void hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        struck(stack, target, attacker);
    }
}
