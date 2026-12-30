package net.reiga7953.crossforge2.api.world;

/** ブロックの 6 つの向き。 */
public enum Direction {
    DOWN,
    UP,
    NORTH,
    SOUTH,
    WEST,
    EAST;

    public Direction opposite() {
        return switch (this) {
            case DOWN -> UP;
            case UP -> DOWN;
            case NORTH -> SOUTH;
            case SOUTH -> NORTH;
            case WEST -> EAST;
            case EAST -> WEST;
        };
    }

    /** 上から見て時計回りに 90 度回した向き。上と下はそのまま。 */
    public Direction clockwise() {
        return switch (this) {
            case DOWN, UP -> this;
            case NORTH -> EAST;
            case EAST -> SOUTH;
            case SOUTH -> WEST;
            case WEST -> NORTH;
        };
    }

    public boolean isHorizontal() {
        return this != DOWN && this != UP;
    }
}
