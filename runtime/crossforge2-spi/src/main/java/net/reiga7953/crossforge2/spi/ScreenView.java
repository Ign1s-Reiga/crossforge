package net.reiga7953.crossforge2.spi;

/**
 * 画面を描くときに、クライアントが知っていること。
 *
 * @param values サーバーから届いた値。まだ届いていないものは 0
 * @param mouseX 画面の左上から数えた、マウスの位置
 * @param mouseY 画面の左上から数えた、マウスの位置
 */
public record ScreenView(long[] values, int mouseX, int mouseY) {
}
