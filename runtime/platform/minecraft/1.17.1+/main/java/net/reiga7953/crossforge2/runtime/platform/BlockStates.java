package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;
import net.reiga7953.crossforge2.api.world.CrossBlockState;
import net.reiga7953.crossforge2.runtime.SimpleBlockState;

import java.util.HashMap;
import java.util.Map;

/** API の状態と Minecraft の状態の対応。CrossForge のブロックは {@link StateBlock} の表を、ほかのブロックは名前を使う。 */
final class BlockStates {
    private BlockStates() {
    }

    static CrossBlockState of(BlockState state) {
        if (state.getBlock() instanceof StateBlock block) {
            return block.toCross(state);
        }
        Map<String, String> values = new HashMap<>();
        state.getProperties().forEach(property -> values.put(property.getName(), name(state, property)));
        return SimpleBlockState.foreign(BlockIds.of(state.getBlock()), values);
    }

    static BlockState toNative(CrossBlockState state) {
        Block block = BlockIds.find(state.block());
        if (block instanceof StateBlock own) {
            return own.toNative(state);
        }
        BlockState result = block.defaultBlockState();
        for (Property<?> property : block.getStateDefinition().getProperties()) {
            // Registrar.vanillaBlock の状態は、書いていない項目がゲームの既定になる
            String value = state.value(property.getName()).orElse(null);
            result = value == null ? result : with(result, property, value);
        }
        return result;
    }

    private static <T extends Comparable<T>> String name(BlockState state, Property<T> property) {
        return property.getName(state.getValue(property));
    }

    private static <T extends Comparable<T>> BlockState with(BlockState state, Property<T> property, String value) {
        return state.setValue(property, property.getValue(value).get());
    }
}
