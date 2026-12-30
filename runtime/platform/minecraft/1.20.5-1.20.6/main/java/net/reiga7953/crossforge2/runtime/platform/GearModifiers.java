package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.item.Item;

/** 道具の能力値の、バニラの武器と同じ名札を付けたもの。1.20.6 までは、名札が UUID。 */
final class GearModifiers {
    private GearModifiers() {
    }

    static AttributeModifier damage(double amount) {
        return new AttributeModifier(Item.BASE_ATTACK_DAMAGE_UUID, "Weapon modifier", amount, AttributeModifier.Operation.ADD_VALUE);
    }

    static AttributeModifier speed(double amount) {
        return new AttributeModifier(Item.BASE_ATTACK_SPEED_UUID, "Weapon modifier", amount, AttributeModifier.Operation.ADD_VALUE);
    }
}
