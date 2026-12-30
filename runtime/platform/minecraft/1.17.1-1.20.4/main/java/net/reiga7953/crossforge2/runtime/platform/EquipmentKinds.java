package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.PickaxeItem;
import net.minecraft.world.item.ShovelItem;
import net.minecraft.world.item.SwordItem;
import net.reiga7953.crossforge2.api.equipment.EquipmentKind;

import java.util.Optional;

/** 装備の種類の見分け。この版までは、すべての種類にそろったタグが無いので、クラスで見分ける。性能がデータで決まる道具（GearItem）は、どのクラスでもないので入らない。 */
final class EquipmentKinds {
    private EquipmentKinds() {
    }

    static Optional<EquipmentKind> of(ItemStack stack) {
        Item item = stack.getItem();
        if (item instanceof ArmorItem) {
            return switch (LivingEntity.getEquipmentSlotForItem(stack)) {
                case HEAD -> Optional.of(EquipmentKind.HELMET);
                case CHEST -> Optional.of(EquipmentKind.CHESTPLATE);
                case LEGS -> Optional.of(EquipmentKind.LEGGINGS);
                case FEET -> Optional.of(EquipmentKind.BOOTS);
                default -> Optional.empty();
            };
        }
        return Optional.ofNullable(item instanceof SwordItem ? EquipmentKind.SWORD : item instanceof AxeItem ? EquipmentKind.AXE
                : item instanceof PickaxeItem ? EquipmentKind.PICKAXE : item instanceof ShovelItem ? EquipmentKind.SHOVEL : null);
    }
}
