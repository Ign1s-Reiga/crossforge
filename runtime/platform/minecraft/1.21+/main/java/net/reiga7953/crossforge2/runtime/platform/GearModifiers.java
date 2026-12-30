package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.item.Item;

/** 道具の能力値の、バニラの武器と同じ名札を付けたもの。1.21 から、名札が名前。 */
final class GearModifiers {
    private GearModifiers() {
    }

    static AttributeModifier damage(double amount) {
        return new AttributeModifier(Item.BASE_ATTACK_DAMAGE_ID, amount, AttributeModifier.Operation.ADD_VALUE);
    }

    static AttributeModifier speed(double amount) {
        return new AttributeModifier(Item.BASE_ATTACK_SPEED_ID, amount, AttributeModifier.Operation.ADD_VALUE);
    }
}
