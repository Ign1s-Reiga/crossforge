package net.reiga7953.crossforge2.runtime;

import net.reiga7953.crossforge2.api.mob.MobRide;
import net.reiga7953.crossforge2.spi.MobCore.Motion;
import net.reiga7953.crossforge2.spi.MobCore.Move;
import net.reiga7953.crossforge2.spi.MobCore.RideInput;

/**
 * 乗っている生き物の、1 tick の動き。サーバーだけで計算する。式は設計書 44 章、上限の決まりは 18 章。
 * 入力は改造したクライアントからも届くので、壊れた数は「何もしていない」とみなし、上限は計算の中で掛ける。
 */
final class MobFlight {
    /** 1 段上がる速さ。バニラの跳ぶ速さと同じ。 */
    static final double STEP = 0.42;
    private static final float TURN = 6;
    private static final float TAKE_OFF = -15;
    private static final double ACCELERATION = 0.04;
    private static final double TOP = 320;

    private MobFlight() {
    }

    /** いまの場所から (vx, vy, vz) 動く間、乗っている人がブロックに当たらないか。 */
    interface Room {
        boolean fits(double vx, double vy, double vz);
    }

    /** @param falling 飛んでいない。段を上がるために跳んだあと */
    static Move ride(Motion now, RideInput input, MobRide ride, boolean falling, Room room) {
        float from = finite(now.yaw());
        float yaw = from + clamp(wrap(finite(input.yaw(), from) - from), -TURN, TURN);
        float down = clamp(finite(input.pitch()), -45, 60);
        double pitch = Math.toRadians(down);
        boolean flies = ride.flySpeed() > 0 && (now.onGround() ? input.forward() && down < TAKE_OFF : !falling);
        double toX = -Math.sin(Math.toRadians(yaw));
        double toZ = Math.cos(Math.toRadians(yaw));
        double x;
        double y;
        double z;
        if (!flies) {
            double walk = input.forward() ? ride.walkSpeed() : 0;
            x = toX * walk;
            y = !now.onGround() ? (clamp(finite(now.vy()), -3.9, STEP) - 0.08) * 0.98 : input.forward() && now.bumped() ? STEP : -0.08;
            z = toZ * walk;
        } else {
            double fly = input.forward() ? ride.flySpeed() : 0;
            x = finite(now.vx());
            y = finite(now.vy());
            z = finite(now.vz());
            double dx = toX * Math.cos(pitch) * fly - x;
            double dy = -Math.sin(pitch) * fly - y;
            double dz = toZ * Math.cos(pitch) * fly - z;
            double part = Math.min(1, ACCELERATION / Math.max(ACCELERATION, length(dx, dy, dz)));
            x += dx * part;
            y += dy * part;
            z += dz * part;
            // 前の tick に、突き飛ばされて速くなっていることがある
            double limit = Math.min(1, ride.flySpeed() / Math.max(1e-9, length(x, y, z)));
            x *= limit;
            y *= limit;
            z *= limit;
        }
        if (now.feet().y() >= TOP) {
            y = Math.min(y, 0);
        }
        if (room.fits(x, y, z) || !room.fits(0, 0, 0)) {
            return new Move(x, y, z, yaw);
        }
        if (room.fits(x, 0, z)) {
            return new Move(x, 0, z, yaw);
        }
        return new Move(0, room.fits(0, y, 0) ? y : 0, 0, yaw);
    }

    /** 空中で人が降りたあと、地面か水に着くまで。 */
    static Move glide(Motion now) {
        return new Move(0, clamp(Math.min(finite(now.vy()), 0) - 0.02, -0.25, 0), 0, finite(now.yaw()));
    }

    /** 大きすぎる数でも、2 乗であふれない。 */
    private static double length(double x, double y, double z) {
        return Math.hypot(Math.hypot(x, y), z);
    }

    private static double finite(double value) {
        return Double.isFinite(value) ? value : 0;
    }

    private static float finite(float value) {
        return finite(value, 0);
    }

    private static float finite(float value, float otherwise) {
        return Float.isFinite(value) ? value : otherwise;
    }

    private static double clamp(double value, double min, double max) {
        return Math.max(min, Math.min(max, value));
    }

    private static float clamp(float value, float min, float max) {
        return Math.max(min, Math.min(max, value));
    }

    /** -180 から 180 に直す。 */
    private static float wrap(float degrees) {
        return (float) (degrees - 360 * Math.floor((degrees + 180.0) / 360));
    }
}
