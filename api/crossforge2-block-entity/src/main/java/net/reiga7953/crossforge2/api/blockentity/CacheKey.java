package net.reiga7953.crossforge2.api.blockentity;

import java.util.Objects;
import java.util.function.Supplier;

/**
 * 保存しない計算結果。ブロックエンティティごとに 1 つ作られ、外れると捨てられる。変わらないので、定数に置いてよい。
 * 作り直せるものだけを入れる。中に {@link CrossBlockEntity} や {@code CrossWorld} を入れてはいけない。入れてよいのは座標や数など。
 */
public final class CacheKey<T> {
    private final Supplier<T> initial;

    private CacheKey(Supplier<T> initial) {
        this.initial = Objects.requireNonNull(initial, "initial");
    }

    /** @param initial 初めて使うときに、ブロックエンティティごとに 1 回呼ばれる */
    public static <T> CacheKey<T> of(Supplier<T> initial) {
        return new CacheKey<>(initial);
    }

    /** 初めの中身を新しく作る。 */
    public T create() {
        return Objects.requireNonNull(initial.get(), "initial が null を返しました");
    }
}
