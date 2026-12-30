package net.reiga7953.crossforge2.api.blockentity;

import net.reiga7953.crossforge2.api.world.Position;

import java.util.Objects;

/**
 * まっすぐな光線。{@link CrossBlockEntity#setBeams} に渡す。
 *
 * @param from  ワールドの座標。端はどちらも、出すブロックの中心から 32 ブロック以内
 * @param rgb   色。0xRRGGBB。背景に足されるので、淡い色は、昼に白く見える
 * @param width 太さ。1/16 から 1 ブロック
 */
public record Beam(Position from, Position to, int rgb, double width) {
    public Beam {
        Objects.requireNonNull(from, "from");
        Objects.requireNonNull(to, "to");
        if (rgb < 0 || rgb > 0xFFFFFF) {
            throw new IllegalArgumentException("光線の色は 0 から 0xFFFFFF です: " + rgb);
        }
        if (!(width >= 1 / 16.0 && width <= 1)) {
            throw new IllegalArgumentException("光線の太さは 1/16 から 1 です: " + width);
        }
    }
}
