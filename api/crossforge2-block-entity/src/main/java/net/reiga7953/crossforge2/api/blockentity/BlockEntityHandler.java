package net.reiga7953.crossforge2.api.blockentity;

/** ブロックエンティティの処理。{@code be} は、この呼び出しの中でだけ使える。 */
@FunctionalInterface
public interface BlockEntityHandler {
    void handle(CrossBlockEntity be);
}
