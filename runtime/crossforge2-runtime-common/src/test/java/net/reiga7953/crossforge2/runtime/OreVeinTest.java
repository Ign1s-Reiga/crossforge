package net.reiga7953.crossforge2.runtime;

import net.reiga7953.crossforge2.api.Id;
import net.reiga7953.crossforge2.api.world.BlockPosition;
import net.reiga7953.crossforge2.api.world.Direction;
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

class OreVeinTest {
    private static final long SEED = 20261225;
    private static final int ONE = OreVein.ONE;

    private static OreVein vein(int spacing, int chance, int radius, int thickness, int density, int minY, int maxY, Object... blocks) {
        List<OreVein.Weighted> weighted = new ArrayList<>();
        for (int i = 0; i < blocks.length; i += 2) {
            CrossBlockState state = SimpleBlockState.initial(Id.of("testmod", (String) blocks[i]), List.of());
            weighted.add(new OreVein.Weighted(() -> state, (Integer) blocks[i + 1]));
        }
        return new OreVein(Id.of("testmod", "vein"), spacing, chance, radius, thickness, density, minY, maxY, weighted);
    }

    /** 石だけの世界。渡されたチャンクの外に触れたら失敗する。 */
    private static Map<BlockPosition, String> generate(OreVein vein, List<int[]> chunks) {
        Map<BlockPosition, String> placed = new HashMap<>();
        for (int[] at : chunks) {
            vein.generate(new ChunkWriter() {
                @Override
                public boolean isStone(int x, int y, int z) {
                    assertTrue(x >> 4 == at[0] && z >> 4 == at[1] && y >= 0 && y <= 127, x + " " + y + " " + z);
                    return !placed.containsKey(BlockPosition.of(x, y, z));
                }

                @Override
                public boolean isOpenGrass(int x, int y, int z) {
                    throw new AssertionError("鉱脈は草を見ない");
                }

                @Override
                public void set(int x, int y, int z, CrossBlockState state) {
                    assertTrue(isStone(x, y, z));
                    placed.put(BlockPosition.of(x, y, z), state.block().path());
                }
            }, SEED, at[0], at[1]);
        }
        return placed;
    }

    private static List<int[]> chunks(int from, int to) {
        List<int[]> chunks = new ArrayList<>();
        for (int x = from; x <= to; x++) {
            for (int z = from; z <= to; z++) {
                chunks.add(new int[] {x, z});
            }
        }
        return chunks;
    }

    /** 値が変わる変更をすると、既にあるワールドの境目で鉱脈が切れる。 */
    @Test
    void placesTheSameBlocksForever() {
        long hash = 0;
        Map<BlockPosition, String> placed = generate(vein(48, 400_000, 12, 6, 300_000, 10, 60, "tin", 5, "zinc", 2), chunks(-8, 7));
        for (Map.Entry<BlockPosition, String> entry : placed.entrySet()) {
            BlockPosition pos = entry.getKey();
            hash += (((pos.x() * 31L + pos.y()) * 31 + pos.z()) * 31 + entry.getValue().hashCode()) * 0x9E3779B97F4A7C15L >>> 7;
        }
        assertEquals("7348 a259a0b305f24f04", placed.size() + " " + Long.toHexString(hash));
    }

    @Test
    void doesNotDependOnTheOrderOfChunks() {
        // 半径が区画より大きく、鉱脈どうしが重なる
        OreVein vein = vein(16, ONE, 32, 32, 500_000, 0, 60, "tin", 1);
        List<int[]> chunks = chunks(-3, 3);
        Map<BlockPosition, String> first = generate(vein, chunks);
        Collections.shuffle(chunks, new Random(1));
        assertEquals(first, generate(vein, chunks));
    }

    /** 区画ごとにちょうど 1 つで、どれもチャンクの境目で切れない円盤になる。 */
    @Test
    void makesOneWholeDiscInEachCell() {
        for (int[] size : new int[][] {{6, 5}, {6, 4}, {1, 1}, {9, 1}, {20, 11}}) {
            int radius = size[0];
            int thickness = size[1];
            int whole = 0;
            for (int x = -radius; x <= radius; x++) {
                for (int z = -radius; z <= radius; z++) {
                    for (double y = (1 - thickness) / 2.0; y <= (thickness - 1) / 2.0; y++) {
                        double flat = (x * x + z * z) / (double) (radius * radius);
                        whole += flat + 4 * y * y / (thickness * thickness) <= 1 + 1e-9 ? 1 : 0;
                    }
                }
            }
            // 20 チャンク四方に届く区画は、多くて 6 × 6 個
            Map<BlockPosition, String> placed = generate(vein(64, ONE, radius, thickness, ONE, 30, 30 + thickness - 1, "tin", 1), chunks(-10, 9));
            for (BlockPosition pos : placed.keySet()) {
                assertTrue(pos.y() >= 30 && pos.y() < 30 + thickness);
            }
            int groups = groups(placed.keySet(), whole);
            assertTrue(groups >= 8, radius + " " + thickness + ": 切れていない鉱脈が " + groups + " 個");
            assertTrue(placed.size() <= whole * 36, "1 つの区画に 2 つ以上ある");
        }
    }

    /** つながった場所の集まりのうち、ちょうど whole 個でできているものの数。 */
    private static int groups(Set<BlockPosition> placed, int whole) {
        Set<BlockPosition> left = new HashSet<>(placed);
        int found = 0;
        while (!left.isEmpty()) {
            List<BlockPosition> group = new ArrayList<>(List.of(left.iterator().next()));
            left.remove(group.get(0));
            for (int i = 0; i < group.size(); i++) {
                for (Direction side : Direction.values()) {
                    BlockPosition next = group.get(i).offset(side);
                    if (left.remove(next)) {
                        group.add(next);
                    }
                }
            }
            found += group.size() == whole ? 1 : 0;
        }
        return found;
    }

    /** 割合は、どれも決めた値に近い。種が決まっているので、結果はいつも同じ。 */
    @Test
    void followsTheChances() {
        List<int[]> chunks = chunks(-40, 39);
        int cells = 80 * 80;
        int found = generate(vein(16, 250_000, 1, 1, ONE, 5, 90, "tin", 1), chunks).size() / 5;
        assertEquals(0.25, found / (double) cells, 0.02);

        Map<BlockPosition, String> full = generate(vein(64, ONE, 12, 6, ONE, 0, 60, "tin", 1), chunks);
        Map<BlockPosition, String> mixed = generate(vein(64, ONE, 12, 6, 300_000, 0, 60, "tin", 5, "zinc", 2), chunks);
        assertEquals(0.3, mixed.size() / (double) full.size(), 0.01);
        assertEquals(5 / 7.0, Collections.frequency(mixed.values(), "tin") / (double) mixed.size(), 0.01);
        assertTrue(full.keySet().containsAll(mixed.keySet()));
        assertEquals(0, full.keySet().stream().mapToInt(BlockPosition::y).min().orElseThrow());
        assertEquals(60, full.keySet().stream().mapToInt(BlockPosition::y).max().orElseThrow());
    }

    @Test
    void rejectsValuesOutsideTheLimits() {
        int[] good = {16, ONE, 32, 32, ONE, 0, 31, 1000};
        vein(good[0], good[1], good[2], good[3], good[4], good[5], good[6], "tin", good[7]);
        for (int[] bad : new int[][] {{0, 15}, {0, 1025}, {1, 0}, {1, ONE + 1}, {2, 0}, {2, 33}, {3, 0}, {3, 33}, {4, 0}, {4, ONE + 1}, {5, -1}, {6, 30},
                {6, 128}, {7, 0}, {7, 1001}}) {
            int[] v = good.clone();
            v[bad[0]] = bad[1];
            assertThrows(IllegalArgumentException.class, () -> vein(v[0], v[1], v[2], v[3], v[4], v[5], v[6], "tin", v[7]), bad[0] + " " + bad[1]);
        }
        assertThrows(IllegalArgumentException.class, () -> vein(16, 1, 1, 1, 1, 0, 1));
    }

    /** 上限の大きさでも、チャンクの生成に響かない。ほかの処理と重なっても落ちないように、広めに取る。 */
    @Test
    void isFastEnough() {
        OreVein largest = vein(16, ONE, 32, 32, ONE, 0, 127, "tin", 1);
        ChunkWriter chunk = new ChunkWriter() {
            @Override
            public boolean isStone(int x, int y, int z) {
                return true;
            }

            @Override
            public boolean isOpenGrass(int x, int y, int z) {
                throw new AssertionError("鉱脈は草を見ない");
            }

            @Override
            public void set(int x, int y, int z, CrossBlockState state) {
            }
        };
        long start = System.nanoTime();
        for (int i = 0; i < 200; i++) {
            largest.generate(chunk, SEED, i, -i);
        }
        double millis = (System.nanoTime() - start) / 1e6 / 200;
        System.out.printf("鉱脈の計算: 上限の 1 種で 1 チャンク %.3f ms%n", millis);
        assertTrue(millis < 30, "" + millis);
    }
}
