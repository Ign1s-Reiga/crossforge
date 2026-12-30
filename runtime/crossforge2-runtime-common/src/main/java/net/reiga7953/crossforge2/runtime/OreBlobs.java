package net.reiga7953.crossforge2.runtime;

import net.reiga7953.crossforge2.api.Id;
import net.reiga7953.crossforge2.api.world.CrossBlockState;
import net.reiga7953.crossforge2.spi.ChunkWriter;

import java.util.function.Supplier;

/**
 * 鉱石の塊（{@code crossforge:blob}）。塊の位置と形を、ワールドの種、鉱石の名前、塊の生まれるチャンクだけから決める。
 * チャンクを作るたびに、周りの 3x3 のチャンクで生まれる塊を同じように計算し、いまのチャンクに入る部分だけを書く。
 * 隣のチャンクを見ないので、作る順番によらず、チャンクの境目でも塊が切れない。
 *
 * <p>この計算を変えると、既にあるワールドの、これから作るチャンクとの境目で塊が切れる。
 */
final class OreBlobs implements Ore {
    /** 塊の中心から、縦と横に伸びる長さの上限。15 以下なら、塊は隣のチャンクまでにしか届かない。 */
    private static final int REACH = 7;
    private static final int WIDTH = 2 * REACH + 1;
    /** 塊に 1 つ足すのに試す回数の、平均の上限。高さの範囲が狭いと、伸ばせる向きが少ない。 */
    private static final int TRIES = 32;

    static final int MAX_SIZE = 64;
    static final int MAX_COUNT = 64;
    static final int MAX_Y = 127;

    private final Id name;
    private final Supplier<CrossBlockState> block;
    private final int size;
    private final int count;
    private final int minY;
    private final int maxY;
    private final long salt;

    /** @param block 登録が済んでから、初めて書くときに聞く */
    OreBlobs(Id name, Supplier<CrossBlockState> block, int size, int count, int minY, int maxY) {
        if (size < 1 || size > MAX_SIZE || count < 1 || count > MAX_COUNT || minY < 0 || minY > maxY || maxY > MAX_Y) {
            throw new IllegalArgumentException(name + " の値が範囲の外です: " + size + " " + count + " " + minY + " " + maxY);
        }
        this.name = name;
        this.block = block;
        this.size = size;
        this.count = count;
        this.minY = minY;
        this.maxY = maxY;
        this.salt = salt(name);
    }

    /** 名前から決まる数。種に混ぜて、鉱石ごとに違う場所にする。 */
    static long salt(Id name) {
        long hash = 0;
        for (char c : name.toString().toCharArray()) {
            hash = mix(hash + c);
        }
        return hash;
    }

    @Override
    public Id name() {
        return name;
    }

    @Override
    public void generate(ChunkWriter chunk, long seed, int chunkX, int chunkZ) {
        CrossBlockState state = block.get();
        int reach = Math.min(REACH, size - 1);
        int[] cells = new int[size];
        for (int fromX = chunkX - 1; fromX <= chunkX + 1; fromX++) {
            for (int fromZ = chunkZ - 1; fromZ <= chunkZ + 1; fromZ++) {
                long chunkSeed = mix(mix(mix(seed ^ salt) + fromX) + fromZ);
                for (int i = 0; i < count; i++) {
                    long random = mix(chunkSeed + i);
                    int x = (fromX << 4) + (int) (random & 15);
                    int z = (fromZ << 4) + (int) (random >>> 4 & 15);
                    if (outside(x, chunkX, reach) || outside(z, chunkZ, reach)) {
                        continue;
                    }
                    int y = minY + below(random >>> 8, maxY - minY + 1);
                    int grown = grow(cells, y, reach, random);
                    for (int cell = 0; cell < grown; cell++) {
                        int cellX = x + cells[cell] % WIDTH - REACH;
                        int cellZ = z + cells[cell] / WIDTH % WIDTH - REACH;
                        int cellY = y + cells[cell] / (WIDTH * WIDTH) - REACH;
                        if (cellX >> 4 == chunkX && cellZ >> 4 == chunkZ && chunk.isStone(cellX, cellY, cellZ)) {
                            chunk.set(cellX, cellY, cellZ, state);
                        }
                    }
                }
            }
        }
    }

    /** 中心から始めて、いまある場所の隣を 1 つずつ足す。どの場所も、WIDTH を底にした 3 桁の数で表す。 */
    private int grow(int[] cells, int y, int reach, long random) {
        int center = REACH + REACH * WIDTH + REACH * WIDTH * WIDTH;
        long[] taken = new long[WIDTH * WIDTH * WIDTH / 64 + 1];
        cells[0] = center;
        taken[center >> 6] |= 1L << center;
        int grown = 1;
        for (int i = 0; grown < size && i < size * TRIES; i++) {
            random = mix(random);
            int cell = cells[below(random, grown)];
            int direction = below(random >>> 32, 6);
            int step = (direction & 1) == 0 ? 1 : -1;
            int axis = direction >> 1;
            int unit = axis == 0 ? 1 : axis == 1 ? WIDTH : WIDTH * WIDTH;
            int offset = cell / unit % WIDTH - REACH + step;
            int next = cell + unit * step;
            if (Math.abs(offset) > reach || axis == 2 && (y + offset < minY || y + offset > maxY) || (taken[next >> 6] & 1L << next) != 0) {
                continue;
            }
            taken[next >> 6] |= 1L << next;
            cells[grown++] = next;
        }
        return grown;
    }

    private static boolean outside(int at, int chunk, int reach) {
        return at + reach < chunk << 4 || at - reach > (chunk << 4) + 15;
    }

    /** 0 以上 bound 未満。下の 31 ビットだけを使う。 */
    static int below(long random, int bound) {
        return (int) ((random & Integer.MAX_VALUE) % bound);
    }

    /** SplitMix64 の、値を混ぜる部分。Java の版によって変わらないように、自分で持つ。 */
    static long mix(long value) {
        value += 0x9E3779B97F4A7C15L;
        value = (value ^ value >>> 30) * 0xBF58476D1CE4E5B9L;
        value = (value ^ value >>> 27) * 0x94D049BB133111EBL;
        return value ^ value >>> 31;
    }
}
