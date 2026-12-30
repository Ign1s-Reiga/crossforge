package net.reiga7953.crossforge2.runtime;

import net.reiga7953.crossforge2.api.Id;
import net.reiga7953.crossforge2.api.world.BlockPosition;
import net.reiga7953.crossforge2.api.world.CrossBlockState;
import net.reiga7953.crossforge2.spi.ChunkWriter;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class OreBlobsTest {
    private static final long SEED = 20261225;

    private static OreBlobs ore(String name, int size, int count, int minY, int maxY) {
        CrossBlockState state = SimpleBlockState.initial(Id.of("testmod", name), List.of());
        return new OreBlobs(Id.of("testmod", name), () -> state, size, count, minY, maxY);
    }

    /** 渡されたチャンクの外と、高さの範囲の外に触れたら失敗する、石だけの世界。 */
    private static final class Stone {
        final Map<BlockPosition, String> placed = new HashMap<>();

        void generate(int chunkX, int chunkZ, int minY, int maxY, OreBlobs... ores) {
            ChunkWriter chunk = new ChunkWriter() {
                @Override
                public boolean isStone(int x, int y, int z) {
                    assertTrue(x >> 4 == chunkX && z >> 4 == chunkZ && y >= minY && y <= maxY, x + " " + y + " " + z);
                    return !placed.containsKey(BlockPosition.of(x, y, z));
                }

                @Override
                public boolean isOpenGrass(int x, int y, int z) {
                    throw new AssertionError("鉱石は草を見ない");
                }

                @Override
                public void set(int x, int y, int z, CrossBlockState state) {
                    assertTrue(isStone(x, y, z));
                    placed.put(BlockPosition.of(x, y, z), state.block().path());
                }
            };
            for (OreBlobs ore : ores) {
                ore.generate(chunk, SEED, chunkX, chunkZ);
            }
        }
    }

    /**
     * どのターゲットでも同じ位置になることの確認。計算は整数だけで、この値は Java の版によらない。
     * 値が変わる変更をすると、既にあるワールドの境目で塊が切れる。
     */
    @Test
    void placesTheSameBlocksForever() {
        Stone world = new Stone();
        OreBlobs tin = ore("tin", 8, 10, 0, 63);
        for (int x = -4; x < 4; x++) {
            for (int z = -4; z < 4; z++) {
                world.generate(x, z, 0, 63, tin);
            }
        }
        long hash = 0;
        for (BlockPosition pos : world.placed.keySet()) {
            hash += ((pos.x() * 31L + pos.y()) * 31 + pos.z()) * 0x9E3779B97F4A7C15L >>> 7;
        }
        assertEquals("5101 fd8608a315c69b14", world.placed.size() + " " + Long.toHexString(hash));
    }

    /** 隣り合う塊どうしが重なる条件でも、作る順番で結果が変わらない。境目で切れると、塊の数か大きさが合わなくなる。 */
    @Test
    void doesNotDependOnTheOrderOfChunks() {
        List<int[]> chunks = new ArrayList<>();
        for (int x = -3; x <= 3; x++) {
            for (int z = -3; z <= 3; z++) {
                chunks.add(new int[] {x, z});
            }
        }
        OreBlobs[] ores = {ore("lead", 64, 20, 0, 20), ore("tin", 8, 30, 0, 20)};
        Map<BlockPosition, String> first = null;
        for (int round = 0; round < 4; round++) {
            Stone world = new Stone();
            for (int[] chunk : chunks) {
                world.generate(chunk[0], chunk[1], 0, 20, ores);
            }
            first = first == null ? world.placed : first;
            assertEquals(first, world.placed);
            Collections.shuffle(chunks, new Random(round));
        }
    }

    /** 1 つの塊は、チャンクの境目をまたいでも、ちょうど size 個のつながった形になる。 */
    @Test
    void keepsBlobsWholeAcrossChunks() {
        for (int size : new int[] {1, 2, 8, 33, 64}) {
            OreBlobs ore = ore("tin", size, 1, 40, 60);
            Stone world = new Stone();
            for (int x = -12; x <= 12; x++) {
                for (int z = -12; z <= 12; z++) {
                    world.generate(x, z, 40, 60, ore);
                }
            }
            int whole = 0;
            Set<BlockPosition> left = new HashSet<>(world.placed.keySet());
            while (!left.isEmpty()) {
                List<BlockPosition> group = new ArrayList<>(List.of(left.iterator().next()));
                left.remove(group.get(0));
                for (int i = 0; i < group.size(); i++) {
                    BlockPosition at = group.get(i);
                    for (var side : net.reiga7953.crossforge2.api.world.Direction.values()) {
                        if (left.remove(at.offset(side))) {
                            group.add(at.offset(side));
                        }
                    }
                }
                // 端のチャンクの外にはみ出した塊と、隣とつながった塊は数えない
                boolean inside = group.stream().allMatch(pos -> Math.abs(pos.x()) < 180 && Math.abs(pos.z()) < 180);
                if (inside && group.size() == size) {
                    whole++;
                } else {
                    assertTrue(!inside || group.size() % size == 0 || group.size() > size, size + ": " + group.size());
                }
            }
            assertTrue(whole > 300, size + " 個の塊が " + whole + " 個しか残っていない");
        }
    }

    /** 高さの幅が 1 でも終わり、範囲を守る。 */
    @Test
    void staysInTheHeightRange() {
        for (int[] range : new int[][] {{0, 0}, {127, 127}, {0, 127}, {5, 6}}) {
            Stone world = new Stone();
            world.generate(0, 0, range[0], range[1], ore("tin", 64, 64, range[0], range[1]));
            assertTrue(!world.placed.isEmpty());
        }
    }

    @Test
    void rejectsValuesOutsideTheLimits() {
        for (int[] bad : new int[][] {{0, 1, 0, 1}, {65, 1, 0, 1}, {1, 0, 0, 1}, {1, 65, 0, 1}, {1, 1, -1, 1}, {1, 1, 2, 1}, {1, 1, 0, 128}}) {
            assertThrows(IllegalArgumentException.class, () -> ore("tin", bad[0], bad[1], bad[2], bad[3]));
        }
    }

    /** 上限の大きさの鉱石でも、チャンクの生成に響かない。ほかの処理と重なっても落ちないように、広めに取る。 */
    @Test
    void isFastEnough() {
        OreBlobs[] usual = {ore("lead", 8, 10, 0, 63), ore("nickel", 8, 10, 0, 63), ore("silver", 8, 10, 0, 63), ore("tin", 8, 10, 0, 63)};
        OreBlobs[] largest = {ore("tin", 64, 64, 0, 127)};
        time(usual);
        double usualMillis = time(usual);
        double largestMillis = time(largest);
        System.out.printf("鉱石の計算: 4 種で 1 チャンク %.3f ms、上限の 1 種で %.3f ms%n", usualMillis, largestMillis);
        assertTrue(usualMillis < 2 && largestMillis < 10, usualMillis + " " + largestMillis);
    }

    private static double time(OreBlobs... ores) {
        ChunkWriter chunk = new ChunkWriter() {
            @Override
            public boolean isStone(int x, int y, int z) {
                return true;
            }

            @Override
            public boolean isOpenGrass(int x, int y, int z) {
                throw new AssertionError("鉱石は草を見ない");
            }

            @Override
            public void set(int x, int y, int z, CrossBlockState state) {
            }
        };
        long start = System.nanoTime();
        for (int i = 0; i < 1000; i++) {
            for (OreBlobs ore : ores) {
                ore.generate(chunk, SEED, i, -i);
            }
        }
        return (System.nanoTime() - start) / 1e6 / 1000;
    }
}
