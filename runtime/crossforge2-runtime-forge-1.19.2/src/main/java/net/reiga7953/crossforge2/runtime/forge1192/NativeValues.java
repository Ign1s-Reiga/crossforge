package net.reiga7953.crossforge2.runtime.forge1192;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.reiga7953.crossforge2.api.Id;
import net.reiga7953.crossforge2.api.event.Hand;
import net.reiga7953.crossforge2.api.event.UseResult;

/** API の値と Minecraft の値の対応。 */
final class NativeValues {
    private NativeValues() {
    }

    static ResourceLocation location(Id id) {
        return new ResourceLocation(id.namespace(), id.path());
    }

    static Id id(ResourceLocation location) {
        return Id.of(location.getNamespace(), location.getPath());
    }

    static Hand hand(InteractionHand hand) {
        return hand == InteractionHand.MAIN_HAND ? Hand.MAIN_HAND : Hand.OFF_HAND;
    }

    /** ブロックでも同じ値を使う。1.19 の PASS は、ブロックの処理を飛ばして手に持ったアイテムの処理に進む。 */
    static InteractionResult result(UseResult result) {
        return switch (result) {
            case SUCCESS -> InteractionResult.SUCCESS;
            case CONSUME -> InteractionResult.CONSUME;
            case PASS -> InteractionResult.PASS;
            case FAIL -> InteractionResult.FAIL;
        };
    }
}
