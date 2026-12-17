package net.reiga7953.crossforge.api.world;

/** ワールド内の座標。 */
public final class Position {
    private final double x;
    private final double y;
    private final double z;

    private Position(double x, double y, double z) {
        this.x = x;
        this.y = y;
        this.z = z;
    }

    public static Position of(double x, double y, double z) {
        return new Position(x, y, z);
    }

    public double x() {
        return x;
    }

    public double y() {
        return y;
    }

    public double z() {
        return z;
    }

    @Override
    public String toString() {
        return "(" + x + ", " + y + ", " + z + ")";
    }
}
