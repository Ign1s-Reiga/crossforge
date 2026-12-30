package net.reiga7953.crossforge2.api.world;

/** ブロックの座標。 */
public record BlockPosition(int x, int y, int z) {
    public static BlockPosition of(int x, int y, int z) {
        return new BlockPosition(x, y, z);
    }

    /** ブロックの中心。音を鳴らす位置などに使う。 */
    public Position center() {
        return Position.of(x + 0.5, y + 0.5, z + 0.5);
    }

    /** 隣のブロックの座標。 */
    public BlockPosition offset(Direction direction) {
        return switch (direction) {
            case DOWN -> of(x, y - 1, z);
            case UP -> of(x, y + 1, z);
            case NORTH -> of(x, y, z - 1);
            case SOUTH -> of(x, y, z + 1);
            case WEST -> of(x - 1, y, z);
            case EAST -> of(x + 1, y, z);
        };
    }

    @Override
    public String toString() {
        return "(" + x + ", " + y + ", " + z + ")";
    }
}
