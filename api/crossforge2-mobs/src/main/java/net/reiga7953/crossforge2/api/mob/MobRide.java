package net.reiga7953.crossforge2.api.mob;

/**
 * 乗り物としての性能。{@link MobDef#rideable} に渡す。
 *
 * @param seat      乗る人が座る高さ。0 から 8。{@link MobDef#size} と同じ基準で、段の倍率が掛かる
 * @param walkSpeed 地上の最高の速さ（ブロック/tick）。0 から 1
 * @param flySpeed  空の最高の速さ。0 から 1。0 なら飛べない
 */
public record MobRide(double seat, double walkSpeed, double flySpeed) {
}
