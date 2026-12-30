package net.reiga7953.crossforge2.api.world;

import java.util.List;
import java.util.regex.Pattern;
import java.util.stream.IntStream;

/**
 * ブロックの状態の 1 項目。向きや、動作中かどうかなど。変わらないので、定数に置いてよい。
 * 状態を読み書きするときは、ブロックの定義に渡したものと同じ実体を使う。
 *
 * <p>名前と値はワールドに保存されるので、MOD を公開したあとは変えない。
 */
public final class BlockProperty<T> {
    private static final Pattern NAME = Pattern.compile("[a-z0-9_]+");

    private final String name;
    private final List<T> values;

    private BlockProperty(String name, List<T> values) {
        if (name == null || !NAME.matcher(name).matches()) {
            throw new IllegalArgumentException("状態の名前に使えるのは、小文字、数字、アンダースコアだけです: " + name);
        }
        this.name = name;
        this.values = values;
    }

    /** 真偽値。初めの値は false。 */
    public static BlockProperty<Boolean> bool(String name) {
        return new BlockProperty<>(name, List.of(false, true));
    }

    /** min から max までの整数。初めの値は min。 */
    public static BlockProperty<Integer> integer(String name, int min, int max) {
        // 上限は、1 つのブロックの状態の組み合わせの上限と同じ
        if (min < 0 || max <= min || max - min >= 1024) {
            throw new IllegalArgumentException("整数の状態は 0 以上で、最大値を最小値より大きくし、1024 通りまでにします: " + min + " から " + max);
        }
        return new BlockProperty<>(name, IntStream.rangeClosed(min, max).boxed().toList());
    }

    /** 水平の 4 方向。初めの値は北。 */
    public static BlockProperty<Direction> horizontal(String name) {
        return new BlockProperty<>(name, List.of(Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST));
    }

    /** 上と下を含む 6 方向。初めの値は北。 */
    public static BlockProperty<Direction> direction(String name) {
        return new BlockProperty<>(name, List.of(Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST, Direction.DOWN, Direction.UP));
    }

    public String name() {
        return name;
    }

    /** とりうる値。先頭が初めの値。 */
    public List<T> values() {
        return values;
    }

    @Override
    public String toString() {
        return name;
    }
}
