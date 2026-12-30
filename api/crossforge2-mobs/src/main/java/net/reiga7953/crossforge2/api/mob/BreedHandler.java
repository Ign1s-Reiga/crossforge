package net.reiga7953.crossforge2.api.mob;

/** 子が生まれるときの処理。{@link MobDef#onBreed} に渡す。サーバー側で呼ばれる。 */
@FunctionalInterface
public interface BreedHandler {
    /** @param child まだワールドに入っていない子 */
    void breed(CrossMob first, CrossMob second, CrossMob child);
}
