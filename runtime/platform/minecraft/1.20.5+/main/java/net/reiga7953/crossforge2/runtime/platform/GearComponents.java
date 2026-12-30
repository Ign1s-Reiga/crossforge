package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.reiga7953.crossforge2.spi.GearCore;
import net.reiga7953.crossforge2.spi.GearState;

/** 道具の最大耐久と能力値を、部品に書く。正しいのは MOD のデータで、部品はその写し。 */
final class GearComponents {
    private GearComponents() {
    }

    /** 道具でなければ何もしない。 */
    static void write(ItemStack stack) {
        GearCore core = GearTool.core(stack);
        if (core == null) {
            return;
        }
        PlatformStack read = new PlatformStack(stack);
        GearState state = core.state(read);
        // 最大以上のまま残すと、ゲームが壊れたものと見なす
        int damage = state.clamp(read.rawDamage());
        stack.set(DataComponents.MAX_DAMAGE, state.maxDamage(damage));
        stack.set(DataComponents.DAMAGE, damage);
        stack.set(DataComponents.ATTRIBUTE_MODIFIERS, state.works(damage) ? modifiers(state) : ItemAttributeModifiers.EMPTY);
    }

    /** バニラの武器と同じ名札を使う。説明に、素手の分を足した合計が出る。 */
    private static ItemAttributeModifiers modifiers(GearState state) {
        return ItemAttributeModifiers.builder()
                .add(Attributes.ATTACK_DAMAGE, GearModifiers.damage(state.attackDamage()), EquipmentSlotGroup.MAINHAND)
                .add(Attributes.ATTACK_SPEED, GearModifiers.speed(state.attackSpeed()), EquipmentSlotGroup.MAINHAND)
                .build();
    }
}
