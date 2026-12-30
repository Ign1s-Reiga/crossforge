package net.reiga7953.crossforge2.api.world;

import java.util.Objects;

/**
 * 見ているブロック。
 *
 * @param side 視線が当たった面。体がブロックの中にあるときは、見ている向きから決まる
 */
public record BlockHit(BlockPosition position, Direction side) {
    public BlockHit {
        Objects.requireNonNull(position, "position");
        Objects.requireNonNull(side, "side");
    }
}
