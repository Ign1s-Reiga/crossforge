package net.reiga7953.crossforge2.api.world;

/** ワールド内の座標。 */
public record Position(double x, double y, double z) {
    public static Position of(double x, double y, double z) {
        return new Position(x, y, z);
    }

    @Override
    public String toString() {
        return "(" + x + ", " + y + ", " + z + ")";
    }
}
