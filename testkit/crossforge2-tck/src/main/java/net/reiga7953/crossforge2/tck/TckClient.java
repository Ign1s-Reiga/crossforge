package net.reiga7953.crossforge2.tck;

import net.reiga7953.crossforge2.api.item.CrossItemStack;
import net.reiga7953.crossforge2.api.world.BlockPosition;
import net.reiga7953.crossforge2.api.world.Position;

import java.util.List;
import java.util.Optional;

/** 実際のクライアントの操作と観測。ターゲットごとのクライアント側が実装する。 */
public interface TckClient {
    /** スクリーンショットのために、ウィンドウを大きくし、手前に無くても止まらないようにする。 */
    void prepare();

    /** ゲームがつかんでいるマウスを放す。つかんでいる間は、本物のマウスの動きで照準がずれる。 */
    void releaseMouse();

    /** 照準の先を、右クリックのキーと同じ経路で使う。 */
    void rightClick();

    /** 開いている画面の題名。開いていなければ空文字。 */
    String screenTitle();

    /** 開いている画面の枠。変えてはいけない。 */
    CrossItemStack slot(int index);

    /** 開いている画面の枠のアイテムの、翻訳した名前。MOD の検査を動かすターゲットだけが実装する。 */
    default String itemName(int index) {
        throw new UnsupportedOperationException();
    }

    /** カーソルに持っているもの。変えてはいけない。 */
    default CrossItemStack carried() {
        throw new UnsupportedOperationException();
    }

    /** 開いている画面の番号。 */
    default int screenNumber() {
        throw new UnsupportedOperationException();
    }

    /** 開いている画面に届いた値。 */
    long[] screenValues();

    /** {@link TckClientLiving} の手順を動かせるか。true なら、そこで使うメソッドをすべて実装する。 */
    default boolean checksLiving() {
        return false;
    }

    /** 手持ちの枠のアイテムの説明。 */
    default List<String> tooltip(int index) {
        throw new UnsupportedOperationException();
    }

    /** クライアントから見た、自分の足元の位置。 */
    default Position position() {
        throw new UnsupportedOperationException();
    }

    /** 画面でシフトクリックしたときと同じく、予想を表示してからサーバーに送る。 */
    void shiftClick(int slot);

    /** 開いている画面の上で、マウスを動かす。位置は、画面の左上から数える。 */
    void hover(int x, int y);

    /** 開いている画面の上で、左クリックする。位置は、画面の左上から数える。 */
    default void click(int x, int y) {
        throw new UnsupportedOperationException();
    }

    /** マウスの下に出ている、画面の部品の説明。翻訳したもの。出ていなければ空文字。 */
    default String screenTooltip() {
        throw new UnsupportedOperationException();
    }

    void closeScreen();

    /** このブロックが出している光線のうち、クライアントが描こうとしている本数。ブロックが読み込まれていなければ -1。 */
    default int beams(BlockPosition pos) {
        throw new UnsupportedOperationException();
    }

    /** このブロックにいる動物の、当たり判定。書き方は {@link TckWorld#body} と同じ。 */
    default String body(BlockPosition pos) {
        throw new UnsupportedOperationException();
    }

    /** このブロックの近くの独自の生き物に、サーバーから届いた値。いなければ空文字。独自の生き物を登録できるターゲットだけが実装する。 */
    default String mob(BlockPosition pos) {
        throw new UnsupportedOperationException();
    }

    /** クライアントから見た、飛んでいる弾の足元の位置。独自の弾を登録できるターゲットだけが実装する。 */
    default List<Position> projectiles() {
        throw new UnsupportedOperationException();
    }

    /** {@link #projectiles} と同じ順の、飛ぶ姿のアイテムの ID。 */
    default List<String> projectileItems() {
        throw new UnsupportedOperationException();
    }

    /** 左ボタンを押し続けたときの 1 tick 分だけ、ブロックを掘る。画面を開いている間だけ使える。 @return 掘り終わって、クライアントの世界から無くなったか */
    default boolean mine(BlockPosition pos) {
        throw new UnsupportedOperationException();
    }

    // ここから 7 つは、TckClientRide と、乗り物のある MOD の検査が使う。乗れる生き物を登録できるターゲットだけが実装する

    /** 向きを変え、前のキーとしゃがむキーを、押すか離す。窓の切り替えで離れることがあるので、押している間は毎 tick 呼ぶ。 */
    default void steer(boolean forward, boolean sneak, float yaw, float pitch) {
        throw new UnsupportedOperationException();
    }

    /** 自分の体が見える、後ろからの視点にする。 */
    default void watchFromOutside(boolean outside) {
        throw new UnsupportedOperationException();
    }

    /** クライアントから見た、乗っているものの足元の位置。 */
    default Optional<Position> vehicle() {
        throw new UnsupportedOperationException();
    }

    /** 乗っているものの体の向き。 */
    default float vehicleYaw() {
        throw new UnsupportedOperationException();
    }

    /** 改造したクライアントのように、乗っているものと自分が、横に distance だけ離れた所にいると伝える。 */
    default void forge(double distance) {
        throw new UnsupportedOperationException();
    }

    default void respawn() {
        throw new UnsupportedOperationException();
    }

    /** 抜けて、同じサーバーにつなぎ直す。次の手順は、入り直してから進む。 */
    default void reconnect() {
        throw new UnsupportedOperationException();
    }

    /** ゲームのフォルダの screenshots/ に保存する。 */
    void screenshot(String name);

    void quit();
}
