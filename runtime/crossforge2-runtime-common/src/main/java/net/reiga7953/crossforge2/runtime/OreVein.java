package net.reiga7953.crossforge2.runtime;

import net.reiga7953.crossforge2.api.Id;
import net.reiga7953.crossforge2.api.world.CrossBlockState;
import net.reiga7953.crossforge2.spi.ChunkWriter;

import java.util.List;
import java.util.function.Supplier;

/**
 * 鉱脈（{@code crossforge:vein}）。1 辺が spacing の正方形の区画ごとに、多くて 1 つ。形は上下に平たい円盤で、中の石を density の割合で鉱石に替える。
 * どの場所が何になるかは、ワールドの種、鉱脈の名前、座標だけから決めるので、作る順番によらず、チャンクの境目でも切れない。
 *
 * <p>この計算を変えると、既にあるワールドの、これから作るチャンクとの境目で鉱脈が切れる。
 */
final class OreVein implements Ore {
    /** chance と density の 1 にあたる数。Java の版による小数の計算の違いを避けて、整数で比べる。 */
    static final int ONE = 1_000_000;
    static final int MIN_SPACING = 16;
    static final int MAX_SPACING = 1024;
    static final int MAX_RADIUS = 32;
    static final int MAX_THICKNESS = 32;
    static final int MAX_BLOCKS = 16;
    static final int MAX_WEIGHT = 1000;

    /** @param block 登録が済んでから、初めて書くときに聞く */
    record Weighted(Supplier<CrossBlockState> block, int weight) {
    }

    private final Id name;
    private final int spacing;
    private final int chance;
    private final int radius;
    private final int thickness;
    private final int density;
    private final int minY;
    private final int maxY;
    private final List<Weighted> blocks;
    private final int weights;
    private final long salt;

    OreVein(Id name, int spacing, int chance, int radius, int thickness, int density, int minY, int maxY, List<Weighted> blocks) {
        if (spacing < MIN_SPACING || spacing > MAX_SPACING || chance < 1 || chance > ONE || radius < 1 || radius > MAX_RADIUS || thickness < 1
                || thickness > MAX_THICKNESS || density < 1 || density > ONE || minY < 0 || maxY > OreBlobs.MAX_Y || maxY - minY + 1 < thickness
                || blocks.isEmpty() || blocks.size() > MAX_BLOCKS || blocks.stream().anyMatch(block -> block.weight() < 1 || block.weight() > MAX_WEIGHT)) {
            throw new IllegalArgumentException(name + " の値が範囲の外です");
        }
        this.name = name;
        this.spacing = spacing;
        this.chance = chance;
        this.radius = radius;
        this.thickness = thickness;
        this.density = density;
        this.minY = minY;
        this.maxY = maxY;
        this.blocks = List.copyOf(blocks);
        this.weights = blocks.stream().mapToInt(Weighted::weight).sum();
        this.salt = OreBlobs.salt(name);
    }

    @Override
    public Id name() {
        return name;
    }

    @Override
    public void generate(ChunkWriter chunk, long seed, int chunkX, int chunkZ) {
        int x = chunkX << 4;
        int z = chunkZ << 4;
        for (int cellX = Math.floorDiv(x - radius, spacing); cellX <= Math.floorDiv(x + 15 + radius, spacing); cellX++) {
            for (int cellZ = Math.floorDiv(z - radius, spacing); cellZ <= Math.floorDiv(z + 15 + radius, spacing); cellZ++) {
                long random = OreBlobs.mix(OreBlobs.mix(OreBlobs.mix(seed ^ salt) + cellX) + cellZ);
                if (OreBlobs.below(random, ONE) >= chance) {
                    continue;
                }
                long place = OreBlobs.mix(random);
                int centerX = cellX * spacing + OreBlobs.below(place, spacing);
                int centerZ = cellZ * spacing + OreBlobs.below(place >>> 32, spacing);
                int bottom = minY + OreBlobs.below(OreBlobs.mix(place), maxY - minY - thickness + 2);
                write(chunk, x, z, centerX, bottom, centerZ, random);
            }
        }
    }

    /** 1 つの鉱脈の、このチャンクに入る部分。 */
    private void write(ChunkWriter chunk, int chunkX, int chunkZ, int centerX, int bottom, int centerZ, long random) {
        for (int x = Math.max(chunkX, centerX - radius); x <= Math.min(chunkX + 15, centerX + radius); x++) {
            for (int z = Math.max(chunkZ, centerZ - radius); z <= Math.min(chunkZ + 15, centerZ + radius); z++) {
                int flat = (x - centerX) * (x - centerX) + (z - centerZ) * (z - centerZ);
                for (int layer = 0; layer < thickness; layer++) {
                    // 真ん中の高さからの距離の 2 倍。厚さが偶数だと、真ん中が 2 つの段の間になるため
                    int height = 2 * layer - thickness + 1;
                    if (flat * thickness * thickness + height * height * radius * radius > radius * radius * thickness * thickness) {
                        continue;
                    }
                    long here = OreBlobs.mix(OreBlobs.mix(OreBlobs.mix(random + x) + z) + layer);
                    int y = bottom + layer;
                    if (OreBlobs.below(here, ONE) < density && chunk.isStone(x, y, z)) {
                        chunk.set(x, y, z, choose(OreBlobs.below(here >>> 32, weights)));
                    }
                }
            }
        }
    }

    private CrossBlockState choose(int at) {
        int index = 0;
        while (at >= blocks.get(index).weight()) {
            at -= blocks.get(index++).weight();
        }
        return blocks.get(index).block().get();
    }
}
