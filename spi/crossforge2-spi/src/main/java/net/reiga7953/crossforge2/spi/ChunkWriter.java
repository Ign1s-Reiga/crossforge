package net.reiga7953.crossforge2.spi;

import net.reiga7953.crossforge2.api.world.CrossBlockState;

/**
 * 作っている途中のチャンク 1 つ。backend が実装し、共通部が鉱石と草花を書くために使う。座標はワールドの座標で、
 * 共通部は、そのチャンクの中の、高さが 0 から 127 の場所しか渡さない。
 */
public interface ChunkWriter {
    /** 鉱石に置き換えてよい石か。 */
    boolean isStone(int x, int y, int z);

    /** ここが空気で、すぐ下が草ブロックか。 */
    boolean isOpenGrass(int x, int y, int z);

    void set(int x, int y, int z, CrossBlockState state);
}
