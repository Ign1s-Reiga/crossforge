package net.reiga7953.crossforge2.runtime;

import net.reiga7953.crossforge2.api.Id;
import net.reiga7953.crossforge2.spi.ChunkWriter;

/** 石の中に作る鉱石と、草の上に作る草花。同じ種と座標なら、いつも同じ場所になる。 */
interface Ore {
    Id name();

    /** 1 つのチャンクに書く。複数のスレッドから同時に呼んでよい。 */
    void generate(ChunkWriter chunk, long seed, int chunkX, int chunkZ);
}
