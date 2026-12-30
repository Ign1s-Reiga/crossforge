package net.reiga7953.crossforge2.api.blockentity;

import net.reiga7953.crossforge2.api.world.CrossPlayer;

/** ブロックをプレイヤーが置いたときの処理。{@code be} と {@code placer} は、この呼び出しの中でだけ使える。 */
@FunctionalInterface
public interface PlacedHandler {
    void handle(CrossBlockEntity be, CrossPlayer placer);
}
