package net.reiga7953.crossforge2.api.structure;

import net.reiga7953.crossforge2.api.Handle;
import net.reiga7953.crossforge2.api.registry.CrossBlock;
import net.reiga7953.crossforge2.api.world.CrossBlockState;

import java.util.Objects;
import java.util.Set;
import java.util.function.Predicate;

/** 構造の 1 か所に置いてよいブロック。変わらないので、使い回してよい。 */
public final class BlockMatch {
    /** 調べなくてよいので、読み込まれていなくても合う。 */
    private static final BlockMatch ANY = new BlockMatch(state -> true);
    private static final Set<String> AIR = Set.of("minecraft:air", "minecraft:cave_air", "minecraft:void_air");

    private final Predicate<CrossBlockState> test;

    private BlockMatch(Predicate<CrossBlockState> test) {
        this.test = Objects.requireNonNull(test, "test");
    }

    /** そのブロック。向きなどの状態は問わない。{@code Registrar.vanillaBlock} の結果も渡せる。 */
    public static BlockMatch block(Handle<CrossBlock> block) {
        Objects.requireNonNull(block, "block");
        return new BlockMatch(state -> block.get().matches(state));
    }

    /** 何も無い所。水は含まない。 */
    public static BlockMatch air() {
        return new BlockMatch(state -> AIR.contains(state.block().toString()));
    }

    /** 何でもよい。調べないので、結果の {@code positions} にも入らない。 */
    public static BlockMatch any() {
        return ANY;
    }

    /** 条件に合うブロック。同じ場所について何度も呼ばれるので、状態だけで決める。 */
    public static BlockMatch where(Predicate<CrossBlockState> test) {
        return new BlockMatch(test);
    }

    /** どちらかに合えばよい、新しい条件を返す。 */
    public BlockMatch or(BlockMatch other) {
        return this == ANY || other == ANY ? ANY : new BlockMatch(test.or(other.test));
    }

    boolean isAny() {
        return this == ANY;
    }

    boolean test(CrossBlockState state) {
        return test.test(state);
    }
}
