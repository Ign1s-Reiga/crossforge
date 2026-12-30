package net.reiga7953.crossforge2.api.equipment;


/** 敵が湧いたときの処理。{@link Equipment#onHostileSpawn} に渡す。 */
@FunctionalInterface
public interface SpawnHandler {
    void spawn(SpawnContext context);
}
