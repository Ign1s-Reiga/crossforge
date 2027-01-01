package net.reiga7953.crossforge2.spi;

/** backend が実装する描画の命令。座標は画面の左上から。 */
public interface ScreenPainter {
    void fill(int x, int y, int width, int height, int argb);

    /**
     * 影の無い文字。{@code screen.controls} を提供する backend だけが呼ばれる。提供するなら必ず実装する。
     *
     * @param x 左端。centered なら中央
     */
    default void text(ScreenText text, int x, int y, int argb, boolean centered) {
        throw new UnsupportedOperationException();
    }

    /**
     * 個数の無いアイテム。{@link #text} と同じ backend だけが呼ばれる。大きさは 16 × 16。
     *
     * @param number {@link ScreenBackend#itemNumber} の値。クライアントに無い番号なら、何も描かない
     */
    default void item(int number, int x, int y) {
        throw new UnsupportedOperationException();
    }
}
