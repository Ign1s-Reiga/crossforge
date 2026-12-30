package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;

import java.nio.charset.StandardCharsets;
import java.util.UUID;

/** 能力値に足す値。印は名前で決まり、同じ印のものは 1 つだけになる。 */
final class BonusModifiers {
    private BonusModifiers() {
    }

    /**
     * @param ratio 元の値への割合として足す
     * @param saved 生き物と一緒に保存する
     */
    static void set(AttributeInstance attribute, String name, double amount, boolean ratio, boolean saved) {
        UUID id = UUID.nameUUIDFromBytes(("crossforge2:" + name).getBytes(StandardCharsets.UTF_8));
        AttributeModifier old = attribute.getModifier(id);
        if ((old == null ? 0 : old.amount()) == amount) {
            return;
        }
        attribute.removeModifier(id);
        if (amount == 0) {
            return;
        }
        AttributeModifier added = new AttributeModifier(id, "crossforge2:" + name, amount, ratio ? AttributeModifier.Operation.ADD_MULTIPLIED_BASE : AttributeModifier.Operation.ADD_VALUE);
        if (saved) {
            attribute.addPermanentModifier(added);
        } else {
            attribute.addTransientModifier(added);
        }
    }
}
