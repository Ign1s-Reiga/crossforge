package net.reiga7953.crossforge2.spi;

/** 頂点の書き先。色、明るさ、ダメージの赤は、backend が足す。 */
@FunctionalInterface
public interface VertexSink {
    /**
     * @param u  画像の左端が 0、右端が 1
     * @param v  画像の上端が 0、下端が 1
     * @param nx 面の向き。長さは 1
     */
    void vertex(float x, float y, float z, float u, float v, float nx, float ny, float nz);
}
