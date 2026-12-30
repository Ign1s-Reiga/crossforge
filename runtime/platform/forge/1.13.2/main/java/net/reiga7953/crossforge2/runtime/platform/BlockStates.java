package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.state.IProperty;
import net.reiga7953.crossforge2.api.world.CrossBlockState;
import net.reiga7953.crossforge2.runtime.SimpleBlockState;

import java.util.HashMap;
import java.util.Map;

/** API の状態と Minecraft の状態の対応。CrossForge のブロックは {@link StateBlock} の表を、ほかのブロックは名前を使う。 */
final class BlockStates {
    private BlockStates() {
    }

    static CrossBlockState of(IBlockState state) {
        if (state.getBlock() instanceof StateBlock) {
            return ((StateBlock) state.getBlock()).toCross(state);
        }
        Map<String, String> values = new HashMap<>();
        state.getProperties().forEach(property -> values.put(property.getName(), name(state, property)));
        return SimpleBlockState.foreign(BlockIds.of(state.getBlock()), values);
    }

    static IBlockState toNative(CrossBlockState state) {
        Block block = BlockIds.find(state.block());
        if (block instanceof StateBlock) {
            return ((StateBlock) block).toNative(state);
        }
        IBlockState result = block.getDefaultState();
        for (IProperty<?> property : block.getStateContainer().getProperties()) {
            // Registrar.vanillaBlock の状態は、書いていない項目がゲームの既定になる
            String value = state.value(property.getName()).orElse(null);
            result = value == null ? result : with(result, property, value);
        }
        return result;
    }

    /** @return その名前の性質が無ければ null */
    static Object value(IBlockState state, String name) {
        for (IProperty<?> property : state.getProperties()) {
            if (property.getName().equals(name)) {
                return state.get(property);
            }
        }
        return null;
    }

    private static <T extends Comparable<T>> String name(IBlockState state, IProperty<T> property) {
        return property.getName(state.get(property));
    }

    private static <T extends Comparable<T>> IBlockState with(IBlockState state, IProperty<T> property, String value) {
        return state.with(property, property.parseValue(value).get());
    }
}
