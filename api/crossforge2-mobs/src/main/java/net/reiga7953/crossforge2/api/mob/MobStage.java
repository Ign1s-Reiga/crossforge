package net.reiga7953.crossforge2.api.mob;

/**
 * 成長の 1 段。{@link MobDef#stages} に渡す。
 *
 * @param scale  {@link MobDef#size} と絵の倍率。掛けた幅と高さが、どちらも 0.1 から 8 に収まること
 * @param health 体力の最大。1 から 1,024
 */
public record MobStage(double scale, double health) {
}
