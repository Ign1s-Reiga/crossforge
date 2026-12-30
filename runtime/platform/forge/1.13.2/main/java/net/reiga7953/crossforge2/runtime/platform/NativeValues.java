package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.state.BooleanProperty;
import net.minecraft.state.EnumProperty;
import net.minecraft.state.IntegerProperty;
import net.minecraft.state.IProperty;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.math.BlockPos;
import net.reiga7953.crossforge2.api.event.Hand;
import net.reiga7953.crossforge2.api.event.UseResult;
import net.reiga7953.crossforge2.api.world.BlockPosition;
import net.reiga7953.crossforge2.api.world.BlockProperty;
import net.reiga7953.crossforge2.api.world.Direction;

/** API の値と Minecraft の値の対応。 */
final class NativeValues {
    private NativeValues() {
    }

    static Hand hand(net.minecraft.util.EnumHand hand) {
        return hand == net.minecraft.util.EnumHand.MAIN_HAND ? Hand.MAIN_HAND : Hand.OFF_HAND;
    }

    /** CONSUME は 1.15 から。それより前は SUCCESS にするので、腕を振るかどうかの差が残る（Capability Matrix の item.use.consume）。 */
    static EnumActionResult result(UseResult result) {
        for (EnumActionResult found : EnumActionResult.values()) {
            if (found.name().equals(result.name())) {
                return found;
            }
        }
        return EnumActionResult.SUCCESS;
    }

    static BlockPosition position(BlockPos pos) {
        return BlockPosition.of(pos.getX(), pos.getY(), pos.getZ());
    }

    static BlockPos position(BlockPosition pos) {
        return new BlockPos(pos.x(), pos.y(), pos.z());
    }

    static Direction direction(net.minecraft.util.EnumFacing direction) {
        return Direction.valueOf(direction.name());
    }

    static net.minecraft.util.EnumFacing direction(Direction direction) {
        return net.minecraft.util.EnumFacing.valueOf(direction.name());
    }

    static IProperty<?> property(BlockProperty<?> property) {
        Object first = property.values().get(0);
        if (first instanceof Boolean) {
            return BooleanProperty.create(property.name());
        }
        if (first instanceof Integer) {
            int min = (Integer) first;
            return IntegerProperty.create(property.name(), min, min + property.values().size() - 1);
        }
        return EnumProperty.create(property.name(), net.minecraft.util.EnumFacing.class,
                property.values().stream().map(value -> direction((Direction) value)).toArray(net.minecraft.util.EnumFacing[]::new));
    }
}
