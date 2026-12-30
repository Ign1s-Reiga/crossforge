package net.reiga7953.crossforge2.api.mob;

/** 独自の生き物 1 体の処理。{@link MobDef} と {@link Mobs#spawn} に渡す。サーバー側で呼ばれる。 */
@FunctionalInterface
public interface MobHandler {
    void handle(CrossMob mob);
}
