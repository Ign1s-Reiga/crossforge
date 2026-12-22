package net.reiga7953.crossforge2.api.world;

/** ブロックの座標。 */
public final class BlockPosition {
    private final int x;
    private final int y;
    private final int z;

    private BlockPosition(int x, int y, int z) {
        this.x = x;
        this.y = y;
        this.z = z;
    }

    public static BlockPosition of(int x, int y, int z) {
        return new BlockPosition(x, y, z);
    }

    public int x() {
        return x;
    }

    public int y() {
        return y;
    }

    public int z() {
        return z;
    }

    /** ブロックの中心。音を鳴らす位置などに使う。 */
    public Position center() {
        return Position.of(x + 0.5, y + 0.5, z + 0.5);
    }

    @Override
    public boolean equals(Object other) {
        if (!(other instanceof BlockPosition)) return false;
        BlockPosition that = (BlockPosition) other;
        return x == that.x && y == that.y && z == that.z;
    }

    @Override
    public int hashCode() {
        return 31 * (31 * x + y) + z;
    }

    @Override
    public String toString() {
        return "(" + x + ", " + y + ", " + z + ")";
    }
}
