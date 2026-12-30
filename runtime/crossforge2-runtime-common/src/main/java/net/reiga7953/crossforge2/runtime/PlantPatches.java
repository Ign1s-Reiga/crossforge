package net.reiga7953.crossforge2.runtime;

import net.reiga7953.crossforge2.api.Id;
import net.reiga7953.crossforge2.api.world.CrossBlockState;
import net.reiga7953.crossforge2.spi.ChunkWriter;

import java.util.function.Supplier;

/**
 * 草花の群れ（{@code crossforge:patch}）。草ブロックの上の、空いた所に置く。中心をチャンクの内側に寄せるので、群れは隣のチャンクに出ない。
 *
 * <p>この計算を変えると、同じ種のワールドで、花の場所が変わる。
 */
final class PlantPatches implements Ore {
    /** 割合の 1。 */
    static final int ONE = 1_000_000;
    static final int MAX_COUNT = 32;
    /** 中心から、縦と横に離れる長さの上限。中心はチャンクの端から 4 つ離れるので、これを超えると外に出る。 */
    private static final int REACH = 4;
    private static final int MAX_Y = 127;

    private final Id name;
    private final Supplier<CrossBlockState> block;
    private final int chance;
    private final int count;
    private final long salt;

    /**
     * @param block  登録が済んでから、初めて書くときに聞く
     * @param chance 1 つのチャンクに群れができる割合。{@link #ONE} を 1 とする
     * @param count  群れ 1 つで、置いてみる回数
     */
    PlantPatches(Id name, Supplier<CrossBlockState> block, int chance, int count) {
        if (chance < 1 || chance > ONE || count < 1 || count > MAX_COUNT) {
            throw new IllegalArgumentException(name + " の値が範囲の外です: " + chance + " " + count);
        }
        this.name = name;
        this.block = block;
        this.chance = chance;
        this.count = count;
        this.salt = OreBlobs.salt(name);
    }

    @Override
    public Id name() {
        return name;
    }

    @Override
    public void generate(ChunkWriter chunk, long seed, int chunkX, int chunkZ) {
        long random = OreBlobs.mix(OreBlobs.mix(OreBlobs.mix(seed ^ salt) + chunkX) + chunkZ);
        if (OreBlobs.below(random >>> 8, ONE) >= chance) {
            return;
        }
        CrossBlockState state = block.get();
        int centerX = (chunkX << 4) + REACH + (int) (random & 7);
        int centerZ = (chunkZ << 4) + REACH + (int) (random >>> 3 & 7);
        for (int i = 0; i < count; i++) {
            random = OreBlobs.mix(random);
            int x = centerX + OreBlobs.below(random, 2 * REACH + 1) - REACH;
            int z = centerZ + OreBlobs.below(random >>> 32, 2 * REACH + 1) - REACH;
            int y = MAX_Y;
            while (y > 0 && !chunk.isOpenGrass(x, y, z)) {
                y--;
            }
            if (y > 0) {
                chunk.set(x, y, z, state);
            }
        }
    }
}
