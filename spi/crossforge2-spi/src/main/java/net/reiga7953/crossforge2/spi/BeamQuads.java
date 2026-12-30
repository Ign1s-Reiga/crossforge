package net.reiga7953.crossforge2.spi;

/**
 * 1 本の光線を描く四角形。照明も画像も使わず、色だけで塗る。
 *
 * @param xyz 頂点。12 個の数で四角形 1 枚。ブロックの角（座標の整数の所）からの位置で、どの面も、外から見て反時計回り。書き換えない
 * @param rgb 色。0xRRGGBB
 */
public record BeamQuads(float[] xyz, int rgb) {
}
