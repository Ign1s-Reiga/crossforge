package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.reiga7953.crossforge2.api.equipment.EquipmentKind;

import java.util.Map;
import java.util.Optional;

/** 装備の種類の見分け。エンチャントの付けられる装備と同じタグを使う。剣や防具のクラスは、1.21.2 からの版で形が変わり、消えた。 */
final class EquipmentKinds {
    private static final Map<EquipmentKind, TagKey<Item>> TAGS = Map.of(
            EquipmentKind.SWORD, ItemTags.SWORDS, EquipmentKind.AXE, ItemTags.AXES,
            EquipmentKind.PICKAXE, ItemTags.PICKAXES, EquipmentKind.SHOVEL, ItemTags.SHOVELS,
            EquipmentKind.HELMET, ItemTags.HEAD_ARMOR, EquipmentKind.CHESTPLATE, ItemTags.CHEST_ARMOR,
            EquipmentKind.LEGGINGS, ItemTags.LEG_ARMOR, EquipmentKind.BOOTS, ItemTags.FOOT_ARMOR);

    private EquipmentKinds() {
    }

    static Optional<EquipmentKind> of(ItemStack stack) {
        if (GearTool.core(stack) != null) {
            return Optional.empty();
        }
        for (EquipmentKind kind : EquipmentKind.values()) {
            if (stack.is(TAGS.get(kind))) {
                return Optional.of(kind);
            }
        }
        return Optional.empty();
    }
}
