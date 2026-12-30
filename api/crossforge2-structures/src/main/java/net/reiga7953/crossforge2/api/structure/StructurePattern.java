package net.reiga7953.crossforge2.api.structure;

import net.reiga7953.crossforge2.api.Requires;
import net.reiga7953.crossforge2.api.world.BlockPosition;
import net.reiga7953.crossforge2.api.world.CrossBlockState;
import net.reiga7953.crossforge2.api.world.CrossWorld;
import net.reiga7953.crossforge2.api.world.Direction;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.TreeMap;

/**
 * ブロックを組んで作る設備の形。変わらないので、使い回してよい。
 *
 * <pre>{@code
 * StructurePattern.create()
 *         .layer("bbb", "bbb", "bbb")
 *         .layer("bCb", "b b", "bbb")       // 正面が上。C が制御ブロック
 *         .layer("bbb", "bbb", "bbb")
 *         .where('b', BlockMatch.block(bricks))
 *         .where(' ', BlockMatch.air())
 *         .controller('C');
 * }</pre>
 *
 * <p>図の誤りは、作ったときに {@link IllegalArgumentException} になる。
 */
public final class StructurePattern {
    /** 1 回に調べる場所の上限。 */
    private static final int MAX_BLOCKS = 4096;

    private final List<Layer> layers;
    private final Map<Character, BlockMatch> matches;
    private final List<Count> counts;
    /** 繰り返す段の番号。無ければ -1。 */
    private final int repeated;
    /** 制御ブロックの段の番号（繰り返しを 1 回と数える）、行、列。 */
    private final int controllerLayer;
    private final int controllerRow;
    private final int controllerColumn;

    private record Layer(String[] rows, int min, int max) {
    }

    private record Count(BlockMatch match, int min, int max) {
    }

    private StructurePattern(Builder builder, char controller) {
        layers = List.copyOf(builder.layers);
        matches = Map.copyOf(builder.matches);
        counts = List.copyOf(builder.counts);
        int blocks = 0;
        int repeats = -1;
        int[] found = null;
        for (int number = 0; number < layers.size(); number++) {
            Layer layer = layers.get(number);
            repeats = layer.max() > 1 ? number : repeats;
            for (int row = 0; row < layer.rows().length; row++) {
                blocks += layer.rows()[row].length() * layer.max();
                for (int column = 0; column < layer.rows()[row].length(); column++) {
                    char symbol = layer.rows()[row].charAt(column);
                    if (symbol == controller) {
                        if (found != null) {
                            throw new IllegalArgumentException("制御ブロック '" + controller + "' は、図に 1 つだけ書きます");
                        }
                        if (layer.max() > 1) {
                            throw new IllegalArgumentException("制御ブロック '" + controller + "' のある段は、繰り返せません");
                        }
                        found = new int[] {number, row, column};
                    } else if (!matches.containsKey(symbol)) {
                        throw new IllegalArgumentException("図の記号 '" + symbol + "' に、where がありません");
                    }
                }
            }
        }
        if (found == null) {
            throw new IllegalArgumentException("制御ブロック '" + controller + "' が、図にありません");
        }
        if (matches.containsKey(controller)) {
            throw new IllegalArgumentException("制御ブロック '" + controller + "' は調べないので、where を書きません");
        }
        if (blocks > MAX_BLOCKS) {
            throw new IllegalArgumentException("形が大きすぎます。" + blocks + " ブロックありますが、" + MAX_BLOCKS + " までです");
        }
        repeated = repeats;
        controllerLayer = found[0];
        controllerRow = found[1];
        controllerColumn = found[2];
    }

    /** 図を書き始める。{@link Builder#controller} で終える。 */
    public static Builder create() {
        return new Builder();
    }

    /** 形を組み立てる途中。 */
    public static final class Builder {
        private final List<Layer> layers = new ArrayList<>();
        private final Map<Character, BlockMatch> matches = new HashMap<>();
        private final List<Count> counts = new ArrayList<>();

        private Builder() {
        }

        /**
         * 下から順に、1 段を足す。正面を上にして、上から見下ろした図を書く。初めの行が正面で、正面が北なら列は西から東。
         * 大きさは、どの段も同じにする。
         */
        public Builder layer(String... rows) {
            if (rows.length == 0 || rows[0].isEmpty()) {
                throw new IllegalArgumentException("段には、1 文字以上の行を 1 つ以上書きます");
            }
            String[] first = layers.isEmpty() ? rows : layers.get(0).rows();
            for (String row : rows) {
                if (rows.length != first.length || row.length() != first[0].length()) {
                    throw new IllegalArgumentException("段の大きさが違います。" + first[0].length() + " 文字の行を " + first.length + " 行書きます: "
                            + String.join(" / ", rows));
                }
            }
            layers.add(new Layer(rows.clone(), 1, 1));
            return this;
        }

        /** 直前の段を、min から max 回まで繰り返してよい。1 つの形に 1 回だけ。合う中でいちばん多い回数を選ぶ。 */
        public Builder repeat(int min, int max) {
            if (layers.isEmpty() || min < 1 || max <= min) {
                throw new IllegalArgumentException("repeat は layer のあとに書き、1 以上の、小さいほうを先に渡します: " + min + " から " + max);
            }
            if (layers.stream().anyMatch(layer -> layer.max() > 1)) {
                throw new IllegalArgumentException("繰り返せる段は、1 つの形に 1 つだけです");
            }
            Layer last = layers.remove(layers.size() - 1);
            layers.add(new Layer(last.rows(), min, max));
            return this;
        }

        /** 図の記号の意味。制御ブロックのほかは、使った記号すべてに書く。 */
        public Builder where(char symbol, BlockMatch match) {
            if (matches.put(symbol, Objects.requireNonNull(match, "match")) != null) {
                throw new IllegalArgumentException("記号 '" + symbol + "' の where が 2 つあります");
            }
            return this;
        }

        /** match に合うブロックが、形の中に min 個から max 個まで要る。{@link BlockMatch#any()} の場所と制御ブロックは数えない。 */
        public Builder count(BlockMatch match, int min, int max) {
            Objects.requireNonNull(match, "match");
            if (min < 0 || max < min) {
                throw new IllegalArgumentException("部品の数は 0 以上で、小さいほうを先に渡します: " + min + " から " + max);
            }
            counts.add(new Count(match, min, max));
            return this;
        }

        /** 図の中の、制御ブロックの記号。座標の基準になり、そこにあるブロックは調べない。これで形ができあがる。 */
        public StructurePattern controller(char symbol) {
            return new StructurePattern(this, symbol);
        }
    }

    /**
     * 組み上がっているか。チャンクは読み込まない。毎 tick ではなく、使う前と、20 tick ごとに調べる。鏡に映した形は合わない。
     *
     * @param controller 制御ブロックの場所
     * @param front      正面の向き。水平
     */
    @Requires("block.state")
    public StructureResult check(CrossWorld world, BlockPosition controller, Direction front) {
        if (!front.isHorizontal()) {
            throw new IllegalArgumentException("正面は、水平の向きで渡します: " + front);
        }
        // 繰り返しの回数を変えて調べ直すときに、同じ場所を読み直さない
        Map<BlockPosition, Optional<CrossBlockState>> seen = new HashMap<>();
        Layer layer = repeated < 0 ? null : layers.get(repeated);
        Attempt best = null;
        for (int times = layer == null ? 1 : layer.max(); times >= (layer == null ? 1 : layer.min()); times--) {
            Attempt attempt = new Attempt(world, controller, front, seen);
            StructureResult result = attempt.run(times);
            if (result.status() != StructureResult.Status.BROKEN) {
                return result;
            }
            // 違う場所は、いちばん先まで合っていた回数のものを知らせる
            best = best == null || attempt.matched > best.matched ? attempt : best;
        }
        return new StructureResult(StructureResult.Status.BROKEN, Optional.ofNullable(best.mismatch), Map.of());
    }

    /** 繰り返しの回数を 1 つに決めて調べる。 */
    private final class Attempt {
        private final CrossWorld world;
        private final BlockPosition controller;
        private final Direction front;
        private final Map<BlockPosition, Optional<CrossBlockState>> seen;
        private final List<CrossBlockState> states = new ArrayList<>();
        private final Map<Character, List<BlockPosition>> positions = new TreeMap<>();
        private int matched;
        private int unloaded;
        private BlockPosition mismatch;

        Attempt(CrossWorld world, BlockPosition controller, Direction front, Map<BlockPosition, Optional<CrossBlockState>> seen) {
            this.world = world;
            this.controller = controller;
            this.front = front;
            this.seen = seen;
        }

        StructureResult run(int times) {
            int bottom = controller.y() - controllerLayer - (repeated >= 0 && repeated < controllerLayer ? times - 1 : 0);
            for (int number = 0; number < layers.size(); number++) {
                for (int time = 0; time < (number == repeated ? times : 1); time++) {
                    if (!layer(layers.get(number).rows(), bottom++)) {
                        return new StructureResult(StructureResult.Status.BROKEN, Optional.of(mismatch), Map.of());
                    }
                }
            }
            for (Count count : counts) {
                long found = states.stream().filter(count.match()::test).count();
                if (found > count.max() || found + unloaded < count.min()) {
                    return new StructureResult(StructureResult.Status.BROKEN, Optional.empty(), Map.of());
                }
            }
            if (unloaded > 0) {
                return new StructureResult(StructureResult.Status.UNKNOWN, Optional.empty(), Map.of());
            }
            positions.replaceAll((symbol, all) -> List.copyOf(all));
            return new StructureResult(StructureResult.Status.FORMED, Optional.empty(), Map.copyOf(positions));
        }

        /** 読み込まれていない場所に当たっても、違うブロックが無いかを最後まで調べる。 */
        private boolean layer(String[] rows, int y) {
            Direction right = front.clockwise();
            for (int row = 0; row < rows.length; row++) {
                for (int column = 0; column < rows[row].length(); column++) {
                    BlockMatch match = matches.get(rows[row].charAt(column));
                    if (match == null || match.isAny()) {
                        continue;
                    }
                    int back = row - controllerRow;
                    int side = column - controllerColumn;
                    BlockPosition pos = BlockPosition.of(controller.x() + dx(right) * side - dx(front) * back, y,
                            controller.z() + dz(right) * side - dz(front) * back);
                    CrossBlockState state = seen.computeIfAbsent(pos, world::blockState).orElse(null);
                    if (state == null) {
                        unloaded++;
                    } else if (match.test(state)) {
                        states.add(state);
                    } else {
                        mismatch = pos;
                        return false;
                    }
                    matched++;
                    positions.computeIfAbsent(rows[row].charAt(column), symbol -> new ArrayList<>()).add(pos);
                }
            }
            return true;
        }
    }

    private static int dx(Direction direction) {
        return direction == Direction.EAST ? 1 : direction == Direction.WEST ? -1 : 0;
    }

    private static int dz(Direction direction) {
        return direction == Direction.SOUTH ? 1 : direction == Direction.NORTH ? -1 : 0;
    }
}
