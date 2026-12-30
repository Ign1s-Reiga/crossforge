package net.reiga7953.crossforge2.runtime;

import net.reiga7953.crossforge2.api.world.BlockPosition;
import net.reiga7953.crossforge2.api.world.Direction;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;

class RedstoneInputTest {
    private final Set<String> loaded = new HashSet<>(Set.of("0 0"));
    private Map<Direction, Integer> signals = Map.of();
    private final RedstoneInput.Source source = new RedstoneInput.Source() {
        @Override
        public boolean isLoaded(int chunkX, int chunkZ) {
            return loaded.contains(chunkX + " " + chunkZ);
        }

        @Override
        public int signal(BlockPosition from, Direction side) {
            // ゲームは、固いブロックなら from の隣まで見る
            for (Direction next : Direction.values()) {
                BlockPosition seen = from.offset(next);
                if (!isLoaded(seen.x() >> 4, seen.z() >> 4)) {
                    throw new AssertionError("読み込まれていない場所を見た: " + seen);
                }
            }
            return signals.getOrDefault(side, 0);
        }
    };

    @Test
    void takesTheStrongestSide() {
        signals = Map.of(Direction.UP, 3, Direction.WEST, 12);
        assertEquals(12, RedstoneInput.power(BlockPosition.of(8, 64, 8), source));
        assertEquals(3, RedstoneInput.power(BlockPosition.of(8, 64, 8), Direction.UP, source));
        assertEquals(0, RedstoneInput.power(BlockPosition.of(8, 64, 8), Direction.EAST, source));
        signals = Map.of(Direction.DOWN, 40);
        assertEquals(15, RedstoneInput.power(BlockPosition.of(8, 64, 8), source));
    }

    @Test
    void ignoresSidesNextToUnloadedChunks() {
        signals = Map.of(Direction.UP, 3, Direction.EAST, 15, Direction.WEST, 7);
        // 東の隣の、さらに東のチャンクが無い
        assertEquals(7, RedstoneInput.power(BlockPosition.of(14, 64, 8), source));
        assertEquals(7, RedstoneInput.power(BlockPosition.of(15, 64, 8), source));
        assertEquals(0, RedstoneInput.power(BlockPosition.of(15, 64, 8), Direction.EAST, source));
        loaded.add("1 0");
        assertEquals(15, RedstoneInput.power(BlockPosition.of(15, 64, 8), source));
        assertEquals(0, RedstoneInput.power(BlockPosition.of(-1, 64, 8), source), "その場所そのものが読み込まれていない");
    }
}
