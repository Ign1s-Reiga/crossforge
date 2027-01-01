package net.reiga7953.crossforge2.spi;

import java.util.List;
import java.util.Optional;

/** crossforge2-runtime-common が実装する、画面の配置と描き方。クライアントでも使う。 */
public interface ScreenLayout {
    int width();

    int height();

    /** ブロックエンティティの枠、プレイヤーの上の 3 段、手持ちの順。 */
    List<SlotPlace> slots();

    /** 枠のほかに、サーバーから送る値の数。 */
    int values();

    /** 背景、枠、値を表す部品を描く。アイテム、題名、カーソルはプラットフォームが上に描く。 */
    void paint(ScreenPainter painter, ScreenView view);

    /** マウスの位置に出す説明。無ければ空。枠のアイテムの説明と同じく、すべてを描いたあとに、いちばん手前に出す。 */
    Optional<ScreenText> tooltip(ScreenView view);

    /**
     * マウスの位置にある見本の、{@link ScreenBackend#itemNumber} の値。無ければ 0。
     * backend は、枠のアイテムと同じ説明を出す。枠と同じく、カーソルに何か持っている間は出さない。
     */
    int hoveredItem(ScreenView view);

    /**
     * 左クリックを受ける。ボタンか見本の枠の上なら、サーバーに知らせて true を返す。そのときは backend がボタンの音を鳴らし、枠のクリックとしては扱わない。
     *
     * @param number 開いている画面の番号
     */
    boolean click(int number, ScreenView view);
}
