package net.reiga7953.crossforge2.runtime;

import net.reiga7953.crossforge2.api.Id;
import net.reiga7953.crossforge2.api.world.BlockProperty;
import net.reiga7953.crossforge2.api.world.CrossBlockState;
import net.reiga7953.crossforge2.api.world.Direction;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

/** ブロックの状態の共通実装。backend は、起動時にプラットフォームの状態との対応表を作る。 */
public final class SimpleBlockState implements CrossBlockState {
    private final Id block;
    /** この MOD のブロックの値。ほかのブロックなら空。 */
    private final Map<BlockProperty<?>, Object> values;
    /** ほかの MOD とバニラのブロックの値。この MOD のブロックなら空。 */
    private final Map<String, String> foreign;

    private SimpleBlockState(Id block, Map<BlockProperty<?>, Object> values, Map<String, String> foreign) {
        this.block = block;
        this.values = values;
        this.foreign = foreign;
    }

    /** CrossForge で定義したブロックの、どの項目も初めの値の状態。ほかの状態は {@link #with} で作る。 */
    public static CrossBlockState initial(Id block, List<BlockProperty<?>> properties) {
        Map<BlockProperty<?>, Object> values = new LinkedHashMap<>();
        properties.forEach(property -> values.put(property, property.values().get(0)));
        return new SimpleBlockState(block, values, Map.of());
    }

    /** CrossForge で定義していないブロックの状態。名前で読むことしかできない。 */
    public static CrossBlockState foreign(Id block, Map<String, String> values) {
        return new SimpleBlockState(block, Map.of(), Map.copyOf(values));
    }

    @Override
    public Id block() {
        return block;
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T> T get(BlockProperty<T> property) {
        Object value = values.get(property);
        if (value == null) {
            throw new IllegalArgumentException(block + " の定義に、状態 '" + property + "' がありません。BlockDef.property に渡したものと同じ実体を使います");
        }
        return (T) value;
    }

    @Override
    public <T> CrossBlockState with(BlockProperty<T> property, T value) {
        if (get(property).equals(value)) {
            return this;
        }
        if (value == null || !property.values().contains(value)) {
            throw new IllegalArgumentException(block + " の状態 '" + property + "' に、範囲の外の値を入れようとしました: " + value);
        }
        Map<BlockProperty<?>, Object> changed = new LinkedHashMap<>(values);
        changed.put(property, value);
        return new SimpleBlockState(block, changed, foreign);
    }

    @Override
    public Optional<String> value(String property) {
        for (Map.Entry<BlockProperty<?>, Object> entry : values.entrySet()) {
            if (entry.getKey().name().equals(property)) {
                Object value = entry.getValue();
                return Optional.of(value instanceof Direction ? ((Direction) value).name().toLowerCase(Locale.ROOT) : value.toString());
            }
        }
        return Optional.ofNullable(foreign.get(property));
    }

    /** 同じブロックか。{@link #foreign} で作ったものなら、そこに渡した値も比べる。 */
    boolean isSameBlock(CrossBlockState state) {
        return block.equals(state.block()) && foreign.entrySet().stream().allMatch(entry -> state.value(entry.getKey()).equals(Optional.of(entry.getValue())));
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof SimpleBlockState && block.equals(((SimpleBlockState) other).block)
                && values.equals(((SimpleBlockState) other).values) && foreign.equals(((SimpleBlockState) other).foreign);
    }

    @Override
    public int hashCode() {
        return 31 * block.hashCode() + values.hashCode() + foreign.hashCode();
    }

    @Override
    public String toString() {
        return block + (values.isEmpty() ? foreign : values).toString();
    }
}
