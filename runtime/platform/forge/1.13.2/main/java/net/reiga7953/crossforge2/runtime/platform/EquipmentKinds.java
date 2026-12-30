package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.inventory.EntityEquipmentSlot;
import net.minecraft.item.Item;
import net.minecraft.item.ItemArmor;
import net.minecraft.item.ItemAxe;
import net.minecraft.item.ItemPickaxe;
import net.minecraft.item.ItemSpade;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemSword;
import net.reiga7953.crossforge2.api.equipment.EquipmentKind;

import java.util.Optional;

/** 装備の種類の見分け。性能がデータで決まる道具（GearItem）は、どのクラスでもないので入らない。 */
final class EquipmentKinds {
    private EquipmentKinds() {
    }

    static Optional<EquipmentKind> of(ItemStack stack) {
        Item item = stack.getItem();
        if (item instanceof ItemArmor) {
            EntityEquipmentSlot slot = ((ItemArmor) item).getEquipmentSlot();
            return Optional.of(slot == EntityEquipmentSlot.HEAD ? EquipmentKind.HELMET : slot == EntityEquipmentSlot.CHEST ? EquipmentKind.CHESTPLATE
                    : slot == EntityEquipmentSlot.LEGS ? EquipmentKind.LEGGINGS : EquipmentKind.BOOTS);
        }
        return Optional.ofNullable(item instanceof ItemSword ? EquipmentKind.SWORD : item instanceof ItemAxe ? EquipmentKind.AXE
                : item instanceof ItemPickaxe ? EquipmentKind.PICKAXE : item instanceof ItemSpade ? EquipmentKind.SHOVEL : null);
    }
}
