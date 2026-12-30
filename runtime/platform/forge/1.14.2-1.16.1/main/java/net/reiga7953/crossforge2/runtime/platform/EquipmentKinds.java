package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.inventory.EquipmentSlotType;
import net.minecraft.item.ArmorItem;
import net.minecraft.item.AxeItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.PickaxeItem;
import net.minecraft.item.ShovelItem;
import net.minecraft.item.SwordItem;
import net.reiga7953.crossforge2.api.equipment.EquipmentKind;

import java.util.Optional;

/** 装備の種類の見分け。性能がデータで決まる道具（GearItem）は、どのクラスでもないので入らない。 */
final class EquipmentKinds {
    private EquipmentKinds() {
    }

    static Optional<EquipmentKind> of(ItemStack stack) {
        Item item = stack.getItem();
        if (item instanceof ArmorItem) {
            EquipmentSlotType slot = ((ArmorItem) item).getEquipmentSlot();
            return Optional.of(slot == EquipmentSlotType.HEAD ? EquipmentKind.HELMET : slot == EquipmentSlotType.CHEST ? EquipmentKind.CHESTPLATE
                    : slot == EquipmentSlotType.LEGS ? EquipmentKind.LEGGINGS : EquipmentKind.BOOTS);
        }
        return Optional.ofNullable(item instanceof SwordItem ? EquipmentKind.SWORD : item instanceof AxeItem ? EquipmentKind.AXE
                : item instanceof PickaxeItem ? EquipmentKind.PICKAXE : item instanceof ShovelItem ? EquipmentKind.SHOVEL : null);
    }
}
