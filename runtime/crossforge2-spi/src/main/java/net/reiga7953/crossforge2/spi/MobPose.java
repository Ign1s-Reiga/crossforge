package net.reiga7953.crossforge2.spi;

/**
 * 描くときの姿勢。角度は度で、バニラの描画に渡るものと同じ向き。
 *
 * @param bodyYaw      体の向き。0 が南で、90 が西
 * @param headYaw      体から見た、頭の横の向き
 * @param headPitch    頭の縦の向き。下を向くと正
 * @param walkPosition 歩いた量
 * @param walkSpeed    歩く速さ。0 から 1
 * @param age          出てからの tick
 * @param dying        倒れてからの時間。0 なら生きていて、1 で消える
 * @param scale        段の倍率。{@link MobFactory.Body#scale}
 */
public record MobPose(float bodyYaw, float headYaw, float headPitch, float walkPosition, float walkSpeed,
                      float age, float dying, boolean baby, boolean onGround, float scale) {
}
