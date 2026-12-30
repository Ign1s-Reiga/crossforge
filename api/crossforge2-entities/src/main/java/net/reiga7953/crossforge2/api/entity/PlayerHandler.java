package net.reiga7953.crossforge2.api.entity;

import net.reiga7953.crossforge2.api.world.CrossPlayer;
import net.reiga7953.crossforge2.api.world.CrossWorld;

/** プレイヤー 1 人ずつの、決まった間隔の処理。{@link Entities#onPlayerInterval} に渡す。 */
@FunctionalInterface
public interface PlayerHandler {
    /**
     * サーバー側で、生きているプレイヤー 1 人につき 1 回呼ばれる。
     *
     * @param world プレイヤーのいるワールド
     */
    void handle(CrossWorld world, CrossPlayer player);
}
