package net.reiga7953.crossforge2.runtime.platform;

import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import net.minecraft.entity.ai.attributes.Attribute;
import net.minecraft.entity.ai.attributes.AttributeModifier;
import net.minecraft.entity.ai.attributes.Attributes;
import net.minecraft.inventory.EquipmentSlotType;
import net.minecraft.item.ItemStack;
import net.reiga7953.crossforge2.api.registry.ItemDef;
import net.reiga7953.crossforge2.spi.GearState;

/** {@link GearItem} のうち、攻撃の能力値。鍵の型が、1.16.1 で変わった。 */
abstract class VersionedGear extends CrossForgeItem {
    VersionedGear(Properties properties, ItemDef def) {
        super(properties, def);
    }

    /** @return 使えない道具なら null */
    abstract GearState bonus(ItemStack stack);

    /** バニラの武器と同じ名札を使う。説明に、素手の分を足した合計が出る。 */
    @Override
    public Multimap<Attribute, AttributeModifier> getAttributeModifiers(EquipmentSlotType slot, ItemStack stack) {
        GearState state = slot == EquipmentSlotType.MAINHAND ? bonus(stack) : null;
        if (state == null) {
            return ImmutableMultimap.of();
        }
        return ImmutableMultimap.of(
                Attributes.field_233823_f_, new AttributeModifier(ATTACK_DAMAGE_MODIFIER, "Weapon modifier", state.attackDamage(), AttributeModifier.Operation.ADDITION),
                Attributes.field_233825_h_, new AttributeModifier(ATTACK_SPEED_MODIFIER, "Weapon modifier", state.attackSpeed(), AttributeModifier.Operation.ADDITION));
    }
}
