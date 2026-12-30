package net.reiga7953.crossforge2.runtime;

import net.reiga7953.crossforge2.api.mob.MobRide;
import net.reiga7953.crossforge2.api.world.Position;
import net.reiga7953.crossforge2.spi.MobCore.Motion;
import net.reiga7953.crossforge2.spi.MobCore.Move;
import net.reiga7953.crossforge2.spi.MobCore.RideInput;
import org.junit.jupiter.api.Test;

import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** 乗っている生き物の動き。入力は改造したクライアントからも届くので、上限はでたらめな値で調べる。 */
class MobFlightTest {
    private static final MobRide RIDE = new MobRide(1.2, 0.3, 0.6);
    private static final MobFlight.Room OPEN = (x, y, z) -> true;

    private double x;
    private double y;
    private double z;
    private Move last = new Move(0, 0, 0, 0);

    private void fly(int ticks, boolean forward, float yaw, float pitch) {
        for (int i = 0; i < ticks; i++) {
            last = MobFlight.ride(motion(y, last, false, false), new RideInput(forward, yaw, pitch), RIDE, false, OPEN);
            x += last.vx();
            y += last.vy();
            z += last.vz();
        }
    }

    private static Motion motion(double y, Move last, boolean onGround, boolean bumped) {
        return new Motion(Position.of(0, y, 0), last.vx(), last.vy(), last.vz(), last.yaw(), onGround, false, bumped);
    }

    private static double speed(Move move) {
        return Math.sqrt(move.vx() * move.vx() + move.vy() * move.vy() + move.vz() * move.vz());
    }

    private static Move ground(boolean forward, float pitch, boolean bumped) {
        return MobFlight.ride(motion(64, new Move(0, 0, 0, 0), true, bumped), new RideInput(forward, 0, pitch), RIDE, false, OPEN);
    }

    @Test
    void reachesTheTopSpeedAndClimbs() {
        fly(14, true, 0, -30);
        assertTrue(speed(last) < 0.6);
        fly(1, true, 0, -30);
        assertEquals(0.6, speed(last), 1e-6);
        fly(25, true, 0, -30);
        assertEquals(9.9, y, 0.05);
        assertEquals(17.1, z, 0.05);
        double from = z;
        fly(100, true, 0, 0);
        assertEquals(59.7, z - from, 0.05);
        fly(20, false, 0, 0);
        assertEquals(0, speed(last), 1e-9, "キーを離すと、その場に浮く");
    }

    @Test
    void walksOnTheGroundUntilTheRiderLooksUp() {
        assertEquals(0, ground(false, -60, false).vz());
        assertEquals(0.3, ground(true, -15, false).vz());
        assertEquals(-0.08, ground(true, -15, false).vy());
        assertEquals(0.42, ground(true, 0, true).vy());
        assertTrue(ground(true, -16, false).vy() > 0, "上を見て進むと飛び立つ");
    }

    /** 段を上がる間と、飛べない生き物。 */
    @Test
    void fallsWhenItIsNotFlying() {
        Move now = new Move(0, 0.42, 0, 0);
        double height = 0;
        double top = 0;
        for (int i = 0; i < 12; i++) {
            height += now.vy();
            top = Math.max(top, height);
            now = MobFlight.ride(motion(64, now, false, false), new RideInput(true, 0, 0), RIDE, true, OPEN);
            assertEquals(0.3, now.vz(), 1e-6);
        }
        assertEquals(1.25, top, 0.01);
        assertTrue(height < 0.3);
        assertTrue(MobFlight.ride(motion(64, now, false, false), new RideInput(true, 0, -60), new MobRide(1, 0.3, 0), false, OPEN).vy() < now.vy());
    }

    @Test
    void turnsSixDegreesATick() {
        fly(1, false, 90, 0);
        assertEquals(6, last.yaw());
        fly(14, false, 90, 0);
        assertEquals(90, last.yaw(), 1e-3);
        last = new Move(0, 0, 0, 175);
        fly(1, false, -175, 0);
        assertEquals(181, last.yaw(), 1e-3, "近いほうへ回る");
    }

    @Test
    void stopsOnlyTheBlockedDirection() {
        Motion now = motion(64, new Move(0, 0.3, 0.5, 0), false, false);
        RideInput input = new RideInput(true, 0, -45);
        Move under = MobFlight.ride(now, input, RIDE, false, (dx, dy, dz) -> dy <= 0);
        assertEquals(0, under.vy());
        assertTrue(under.vz() > 0);
        Move wall = MobFlight.ride(now, input, RIDE, false, (dx, dy, dz) -> dz <= 0);
        assertEquals(0, wall.vz());
        assertTrue(wall.vy() > 0);
        Move corner = MobFlight.ride(now, input, RIDE, false, (dx, dy, dz) -> dy <= 0 && dz <= 0);
        assertEquals(0, speed(corner));
        assertTrue(speed(MobFlight.ride(now, input, RIDE, false, (dx, dy, dz) -> false)) > 0, "もう埋まっていれば、抜け出せる");
    }

    @Test
    void landsSlowlyWithoutARider() {
        double height = 30;
        int ticks = 0;
        Move now = new Move(0.6, 0, 0, 40);
        while (height > 0) {
            now = MobFlight.glide(motion(height, now, false, false));
            height += now.vy();
            ticks++;
        }
        assertEquals(126, ticks);
        assertEquals(new Move(0, -0.25, 0, 40), now);
    }

    @Test
    void staysWithinTheLimitsWhateverArrives() {
        Random random = new Random(44);
        Move now = new Move(0, 0, 0, 0);
        double height = 64;
        for (int i = 0; i < 100_000; i++) {
            float from = now.yaw();
            boolean onGround = random.nextInt(8) == 0;
            now = MobFlight.ride(motion(height, now, onGround, random.nextBoolean()), new RideInput(random.nextInt(4) > 0, wild(random), wild(random)),
                    RIDE, false, OPEN);
            assertTrue(speed(now) <= 0.6 + 1e-6, "速さ " + now);
            assertTrue(Math.abs(now.yaw() - from) <= 6.0001f, "向き " + from + " -> " + now);
            height += now.vy();
            assertTrue(height < 321, "高さ " + height);
        }
        Motion broken = new Motion(Position.of(0, 64, 0), Double.NaN, Double.POSITIVE_INFINITY, 1e300, Float.NaN, false, false, false);
        Move mended = MobFlight.ride(broken, new RideInput(true, Float.NaN, Float.NEGATIVE_INFINITY), RIDE, false, OPEN);
        assertTrue(speed(mended) <= 0.6 + 1e-6 && Float.isFinite(mended.yaw()), mended.toString());
    }

    private static float wild(Random random) {
        switch (random.nextInt(6)) {
            case 0:
                return Float.NaN;
            case 1:
                return Float.POSITIVE_INFINITY;
            case 2:
                return Float.NEGATIVE_INFINITY;
            case 3:
                return Float.intBitsToFloat(random.nextInt());
            default:
                return -90 + 30 * random.nextFloat();
        }
    }
}
