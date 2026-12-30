package net.reiga7953.crossforge2.spi;

import net.reiga7953.crossforge2.api.world.Position;

import java.util.Optional;

/** 生き物 1 体の中身。crossforge2-runtime-common が作り、backend の実体が持つ。 */
public interface MobCore {
    /** チャンクを作るスレッドから呼ばれることがある。MOD の処理は呼ばない。 */
    void load(SaveReader in);

    void save(SaveWriter out);

    /** サーバー側で、生きている間、毎 tick 1 回呼ぶ。 */
    void serverTick();

    /** クライアントに送る 1 本の文字列。変わったときは {@link MobHost#syncedChanged} で知らせる。 */
    String synced();

    /** 繁殖で生まれた子に、ワールドに入れる前に 1 回呼ぶ。 */
    void born(MobCore first, MobCore second);

    /** いまの指示。動きの処理が、毎 tick 読む。 */
    Order order();

    /**
     * サーバー側で、体を動かすときに、毎 tick 呼ぶ。値が返ったら、バニラの動きの代わりに、その速さで動かし、落ちた距離を 0 にする。
     *
     * @param rider 乗っている人の入力。人が乗っていなければ空
     * @return いつもの動きなら空
     */
    Optional<Move> move(Motion now, Optional<RideInput> rider);

    /** 倒されて、バニラが落とす物を出すときに、サーバー側で 1 回呼ぶ。 */
    void dropped();

    /** いまの動き。@param bumped 前の tick に、横がつかえた */
    record Motion(Position feet, double vx, double vy, double vz, float yaw, boolean onGround, boolean inWater, boolean bumped) {
    }

    /**
     * クライアントから届いたもの。位置と速さは、届いても使わない。
     *
     * @param forward 前のキーを押している
     * @param pitch   下を向くと正
     */
    record RideInput(boolean forward, float yaw, float pitch) {
    }

    /** ブロック/tick。 */
    record Move(double vx, double vy, double vz, float yaw) {
    }

    /**
     * @param active 指示があるか。無ければ {@link MobFactory#behaviors} に任せる
     * @param target 歩いて行く足元。無ければ、その場で止まる
     * @param speed  速さへの倍率
     */
    record Order(boolean active, Optional<Position> target, double speed) {
        /** 1 回に探す道の長さ。バニラの動物が探せる 16 より短くする。 */
        private static final double REACH = 12;

        /**
         * {@code to} へ向かう途中で、次に道を探す先。近ければ {@code to} のまま。
         * 1.14.3 までのバニラは、16 ブロックより遠い所への道を、途中までも返さない。
         */
        public static Position step(Position from, Position to) {
            double x = to.x() - from.x();
            double y = to.y() - from.y();
            double z = to.z() - from.z();
            double part = REACH / Math.sqrt(x * x + y * y + z * z);
            return part >= 1 ? to : Position.of(from.x() + x * part, from.y() + y * part, from.z() + z * part);
        }
    }
}
