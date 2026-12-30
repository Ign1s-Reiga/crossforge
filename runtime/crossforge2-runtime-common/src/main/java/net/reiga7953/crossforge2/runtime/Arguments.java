package net.reiga7953.crossforge2.runtime;

import net.reiga7953.crossforge2.api.Id;
import net.reiga7953.crossforge2.api.world.Position;

/** backend が作る窓口（CrossPlayer と CrossWorld）の、引数の検査。どのターゲットでも同じ値を拒むように、backend は必ずここを通す。 */
public final class Arguments {
    /** {@code lookedAtBlock} が届く距離。 */
    public static final double REACH = 5;
    private static final double MAX_SIGHT = 256;
    /** 1.12.2 が、速さを送るときに切り詰める値。 */
    private static final double MAX_SPEED = 3.9;
    private static final int MAX_DUST = 16;
    private static final double MAX_SPREAD = 8;
    private static final Id WATER = Id.of("minecraft", "water");
    private static final Id LAVA = Id.of("minecraft", "lava");

    private Arguments() {
    }

    public static void sight(double distance) {
        check(distance >= 0 && distance <= MAX_SIGHT, "見ている先までの距離は 0 から " + MAX_SIGHT + " です: " + distance);
    }

    public static void speed(double x, double y, double z) {
        for (double speed : new double[] {x, y, z}) {
            check(Math.abs(speed) <= MAX_SPEED, "速さは -" + MAX_SPEED + " から " + MAX_SPEED + " です: " + speed);
        }
    }

    public static void position(Position position) {
        check(Double.isFinite(position.x()) && Double.isFinite(position.y()) && Double.isFinite(position.z()), "位置に使えない値です: " + position);
    }

    public static void dust(Position center, int rgb, int count, double spread) {
        position(center);
        check(rgb >= 0 && rgb <= 0xFFFFFF, "色は 0 から 0xFFFFFF です: " + rgb);
        check(count >= 1 && count <= MAX_DUST, "粉の数は 1 から " + MAX_DUST + " です: " + count);
        check(spread >= 0 && spread <= MAX_SPREAD, "粉の広がりは 0 から " + MAX_SPREAD + " です: " + spread);
    }

    /** @return 溶岩なら true、水なら false */
    public static boolean isLava(Id fluid) {
        check(fluid.equals(WATER) || fluid.equals(LAVA), "使える液体は " + WATER + " と " + LAVA + " だけです: " + fluid);
        return fluid.equals(LAVA);
    }

    private static void check(boolean allowed, String message) {
        if (!allowed) {
            throw new IllegalArgumentException(message);
        }
    }
}
