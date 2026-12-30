package net.reiga7953.crossforge2.spi;

/**
 * 画面に置いた枠。
 *
 * @param storage インベントリの名前。プレイヤーの持ち物なら {@link #PLAYER}
 * @param index   インベントリの枠の番号。プレイヤーの持ち物では、0 から 8 が手持ち、9 から 35 が上の 3 段
 * @param x       アイテムを描く場所の左上
 * @param y       アイテムを描く場所の左上
 */
public record SlotPlace(String storage, int index, int x, int y) {
    public static final String PLAYER = "";
}
