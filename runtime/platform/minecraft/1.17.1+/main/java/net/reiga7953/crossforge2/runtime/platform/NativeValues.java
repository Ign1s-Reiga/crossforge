package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.reiga7953.crossforge2.api.event.Hand;
import net.reiga7953.crossforge2.api.event.UseResult;
import net.reiga7953.crossforge2.api.world.BlockPosition;
import net.reiga7953.crossforge2.api.world.BlockProperty;
import net.reiga7953.crossforge2.api.world.Direction;

/** API の値と Minecraft の値の対応。 */
final class NativeValues {
    private NativeValues() {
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

    static BlockPosition position(BlockPos pos) {
        return BlockPosition.of(pos.getX(), pos.getY(), pos.getZ());
    }

    static BlockPos position(BlockPosition pos) {
        return new BlockPos(pos.x(), pos.y(), pos.z());
    }

    static Direction direction(net.minecraft.core.Direction direction) {
        return Direction.valueOf(direction.name());
    }

    static net.minecraft.core.Direction direction(Direction direction) {
        return net.minecraft.core.Direction.valueOf(direction.name());
    }

    static Property<?> property(BlockProperty<?> property) {
        Object first = property.values().get(0);
        if (first instanceof Boolean) {
            return BooleanProperty.create(property.name());
        }
        if (first instanceof Integer min) {
            return IntegerProperty.create(property.name(), min, min + property.values().size() - 1);
        }
        return EnumProperty.create(property.name(), net.minecraft.core.Direction.class,
                property.values().stream().map(value -> direction((Direction) value)).toArray(net.minecraft.core.Direction[]::new));
    }
}
