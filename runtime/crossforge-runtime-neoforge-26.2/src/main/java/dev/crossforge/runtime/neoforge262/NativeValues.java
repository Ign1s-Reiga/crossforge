package dev.crossforge.runtime.neoforge262;

import dev.crossforge.api.Id;
import dev.crossforge.api.event.Hand;
import dev.crossforge.api.event.UseResult;
import net.minecraft.resources.Identifier;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;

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
