package net.reiga7953.crossforge2.api.registry;

import net.reiga7953.crossforge2.api.world.BlockProperty;
import net.reiga7953.crossforge2.api.world.CrossBlockState;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * ブロックの当たり判定と、選んだときの枠。箱を重ねて作る。変わらないので、定数に置いてよい。
 * 座標は 0 から 16 で、ブロックの西、下、北の角が 0。ブロックモデルと同じ向き。
 *
 * <pre>{@code
 * BlockShape.box(5, 5, 5, 11, 11, 11)              // いつもある芯
 *         .and(NORTH, 5, 5, 0, 11, 11, 5)          // NORTH が true の間だけある腕
 * }</pre>
 */
public final class BlockShape {
    /** 箱 1 つ。 */
    public record Box(int x0, int y0, int z0, int x1, int y1, int z1) {
        public Box {
            if (x0 < 0 || y0 < 0 || z0 < 0 || x1 > 16 || y1 > 16 || z1 > 16 || x0 >= x1 || y0 >= y1 || z0 >= z1) {
                throw new IllegalArgumentException("箱の座標は 0 から 16 で、小さいほうを先に書きます: ("
                        + x0 + ", " + y0 + ", " + z0 + ") から (" + x1 + ", " + y1 + ", " + z1 + ")");
            }
        }
    }

    /** @param when いつもある箱なら null */
    private record Part(BlockProperty<Boolean> when, Box box) {
    }

    private final List<Part> parts;

    private BlockShape(List<Part> parts) {
        this.parts = parts;
    }

    /** いつもある箱。 */
    public static BlockShape box(int x0, int y0, int z0, int x1, int y1, int z1) {
        return new BlockShape(List.of(new Part(null, new Box(x0, y0, z0, x1, y1, z1))));
    }

    /** when が true の状態でだけある箱を足した、新しい形を返す。when は、{@link BlockDef#property} に渡したものと同じ実体。 */
    public BlockShape and(BlockProperty<Boolean> when, int x0, int y0, int z0, int x1, int y1, int z1) {
        List<Part> all = new ArrayList<>(parts);
        all.add(new Part(Objects.requireNonNull(when, "when"), new Box(x0, y0, z0, x1, y1, z1)));
        return new BlockShape(List.copyOf(all));
    }

    /** その状態での箱。1 つ以上ある。 */
    public List<Box> boxes(CrossBlockState state) {
        return parts.stream().filter(part -> part.when() == null || state.get(part.when())).map(Part::box).toList();
    }
}
