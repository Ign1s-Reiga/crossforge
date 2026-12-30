package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.attributes.AttributeModifier;
import net.minecraft.entity.ai.attributes.IAttributeInstance;
import net.reiga7953.crossforge2.api.equipment.BonusKind;

import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.UUID;

/** 能力値に足す値。印は名前で決まり、同じ印のものは 1 つだけになる。 */
final class BonusModifiers {
    private BonusModifiers() {
    }

    /** その生き物に無い能力値なら null。 */
    private static IAttributeInstance attribute(LivingEntity entity, BonusKind kind) {
        switch (kind) {
            case ATTACK_DAMAGE:
                return entity.getAttribute(SharedMonsterAttributes.ATTACK_DAMAGE);
            case ATTACK_SPEED:
                return entity.getAttribute(SharedMonsterAttributes.ATTACK_SPEED);
            case ARMOR:
                return entity.getAttribute(SharedMonsterAttributes.ARMOR);
            case MAX_HEALTH:
                return entity.getAttribute(SharedMonsterAttributes.MAX_HEALTH);
            case MOVEMENT_SPEED:
                return entity.getAttribute(SharedMonsterAttributes.MOVEMENT_SPEED);
            default:
                return null;
        }
    }

    /** @param saved 生き物と一緒に保存する */
    static void set(LivingEntity entity, String owner, BonusKind kind, double amount, boolean saved) {
        IAttributeInstance attribute = attribute(entity, kind);
        if (attribute == null) {
            return;
        }
        String name = "crossforge2:" + owner + "/" + kind.name().toLowerCase(Locale.ROOT);
        UUID id = UUID.nameUUIDFromBytes(name.getBytes(StandardCharsets.UTF_8));
        AttributeModifier old = attribute.getModifier(id);
        if ((old == null ? 0 : old.getAmount()) == amount) {
            return;
        }
        attribute.removeModifier(id);
        if (amount == 0) {
            return;
        }
        attribute.applyModifier(new AttributeModifier(id, name, amount, 
                kind == BonusKind.MOVEMENT_SPEED ? AttributeModifier.Operation.MULTIPLY_BASE : AttributeModifier.Operation.ADDITION).setSaved(saved));
    }
}
