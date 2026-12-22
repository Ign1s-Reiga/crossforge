package net.reiga7953.crossforge2.runtime.neoforge262;

import net.minecraft.resources.Identifier;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.reiga7953.crossforge2.api.Id;
import net.reiga7953.crossforge2.api.event.Hand;
import net.reiga7953.crossforge2.api.event.UseResult;

/** API の値と Minecraft の値の対応。 */
final class NativeValues {
    private NativeValues() {
    }

    static Identifier identifier(Id id) {
        return Identifier.fromNamespaceAndPath(id.namespace(), id.path());
    }

    static Hand hand(InteractionHand hand) {
        return hand == InteractionHand.MAIN_HAND ? Hand.MAIN_HAND : Hand.OFF_HAND;
    }

    static InteractionResult result(UseResult result) {
        return switch (result) {
            case SUCCESS -> InteractionResult.SUCCESS;
            case CONSUME -> InteractionResult.CONSUME;
            case PASS -> InteractionResult.PASS;
            case FAIL -> InteractionResult.FAIL;
        };
    }
}
