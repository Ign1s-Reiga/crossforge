package net.reiga7953.crossforge2.runtime.platform;

import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.reiga7953.crossforge2.api.registry.ItemDef;
import net.reiga7953.crossforge2.spi.GearCore;
import net.reiga7953.crossforge2.spi.GearState;

import java.util.function.Consumer;

/** 性能がデータで決まる道具と武器。1.20.4 までは、最大耐久と能力値を、聞かれるたびに答える。 */
final class GearItem extends GearTool {
    GearItem(Properties properties, ItemDef def, GearCore core) {
        super(properties, def, core);
    }

    @Override
    public int getMaxDamage(ItemStack stack) {
        PlatformStack read = new PlatformStack(stack);
        return core.state(read).maxDamage(read.rawDamage());
    }

    /** バニラの武器と同じ名札を使う。説明に、素手の分を足した合計が出る。 */
    @Override
    public Multimap<Attribute, AttributeModifier> getAttributeModifiers(EquipmentSlot slot, ItemStack stack) {
        GearState state = core.state(new PlatformStack(stack));
        if (slot != EquipmentSlot.MAINHAND || !works(state, stack)) {
            return ImmutableMultimap.of();
        }
        return ImmutableMultimap.of(
                Attributes.ATTACK_DAMAGE, new AttributeModifier(BASE_ATTACK_DAMAGE_UUID, "Weapon modifier", state.attackDamage(), AttributeModifier.Operation.ADDITION),
                Attributes.ATTACK_SPEED, new AttributeModifier(BASE_ATTACK_SPEED_UUID, "Weapon modifier", state.attackSpeed(), AttributeModifier.Operation.ADDITION));
    }

    @Override
    public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        struck(stack, target, attacker);
        return true;
    }

    /** @return ゲームに減らさせる分。いつも 0 */
    @Override
    public <T extends LivingEntity> int damageItem(ItemStack stack, int amount, T user, Consumer<T> onBroken) {
        wear(stack, amount, user);
        return 0;
    }

    /** 作業台と砥石で、2 つを合わせて直せないようにする。 */
    @Override
    public boolean isRepairable(ItemStack stack) {
        return false;
    }
}
