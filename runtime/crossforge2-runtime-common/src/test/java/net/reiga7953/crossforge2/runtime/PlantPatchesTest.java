package net.reiga7953.crossforge2.runtime;

import net.reiga7953.crossforge2.api.Id;
import net.reiga7953.crossforge2.api.world.BlockPosition;
import net.reiga7953.crossforge2.api.world.CrossBlockState;
import net.reiga7953.crossforge2.spi.ChunkWriter;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PlantPatchesTest {
    private static final long SEED = 20261225;

    private static PlantPatches patches(int chance, int count) {
        Id name = Id.of("testmod", "tuft");
        CrossBlockState state = SimpleBlockState.initial(name, List.of());
        return new PlantPatches(name, () -> state, chance, count);
    }

    /** 高さ 64 に草ブロックのある、平らな地面。渡されたチャンクの外に触れたら失敗する。 */
    private static Set<BlockPosition> grow(PlantPatches patches, int chunks) {
        Set<BlockPosition> placed = new HashSet<>();
        for (int x = -chunks; x < chunks; x++) {
            for (int z = -chunks; z < chunks; z++) {
                int chunkX = x;
                int chunkZ = z;
                patches.generate(new ChunkWriter() {
                    @Override
                    public boolean isStone(int x, int y, int z) {
                        throw new AssertionError("草花は石を見ない");
                    }

                    @Override
                    public boolean isOpenGrass(int x, int y, int z) {
                        assertTrue(x >> 4 == chunkX && z >> 4 == chunkZ && y >= 0 && y <= 127, x + " " + y + " " + z);
                        return y == 65 && !placed.contains(BlockPosition.of(x, y, z));
                    }

                    @Override
                    public void set(int x, int y, int z, CrossBlockState state) {
                        assertTrue(isOpenGrass(x, y, z));
                        placed.add(BlockPosition.of(x, y, z));
                    }
                }, SEED, chunkX, chunkZ);
            }
        }
        return placed;
    }

    /** どのターゲットでも同じ位置になることの確認。値が変わる変更をすると、同じ種のワールドで花の場所が変わる。 */
    @Test
    void placesTheSameFlowersForever() {
        Set<BlockPosition> placed = grow(patches(100_000, 8), 32);
        long hash = 0;
        for (BlockPosition pos : placed) {
            hash += ((pos.x() * 31L + pos.y()) * 31 + pos.z()) * 0x9E3779B97F4A7C15L >>> 7;
        }
        // 4,096 チャンクの 1 割に、8 回ずつ。81 か所から選ぶので、重なりを引くと 1 つの群れは平均 7.67
        assertEquals(4_096 * 0.1 * 7.67, placed.size(), 300);
        assertEquals("3100 c8f607be388e197", placed.size() + " " + Long.toHexString(hash));
    }

    @Test
    void staysAwayWhereThereIsNoGrass() {
        patches(PlantPatches.ONE, 32).generate(new ChunkWriter() {
            @Override
            public boolean isStone(int x, int y, int z) {
                return true;
            }

            @Override
            public boolean isOpenGrass(int x, int y, int z) {
                return false;
            }

            @Override
            public void set(int x, int y, int z, CrossBlockState state) {
                throw new AssertionError();
            }
        }, SEED, 0, 0);
        for (int[] broken : new int[][] {{0, 1}, {1_000_001, 1}, {1, 0}, {1, 33}}) {
            assertThrows(IllegalArgumentException.class, () -> patches(broken[0], broken[1]));
        }
    }
}
