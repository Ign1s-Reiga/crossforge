package net.reiga7953.crossforge2.tck;

import net.reiga7953.crossforge2.api.item.CrossItemStack;
import net.reiga7953.crossforge2.api.world.BlockPosition;
import net.reiga7953.crossforge2.api.world.Position;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.List;

/**
 * 通信の相手だけが偽物の、サーバー側のプレイヤー。画面の操作は、クライアントから届いたのと同じ経路で処理される。
 * ゲームの一覧には載せないので、{@link #tick} を呼んだときだけ進む。
 */
public interface TckPlayer {
    /** ブロックの真上に立つ。 */
    void stand(BlockPosition pos);

    void spectate(boolean spectating);

    /** アドベンチャーモードにするか、サバイバルに戻す。 */
    void adventure(boolean adventuring);

    /** 利き手のアイテムで、ブロックの上の面を右クリックする。 */
    void rightClick(BlockPosition pos);

    /** @return 前回から後に送られた、MOD の通信の数。偽物の通信の相手でだけ数える */
    int tick();

    /** 開いている画面の枠の数。開いていなければ 0。 */
    int openSlots();

    /** 開いている画面の枠。変えてはいけない。 */
    CrossItemStack slot(int index);

    /** カーソルに持っているもの。変えてはいけない。 */
    CrossItemStack carried();

    /** 持ち物の枠。0 から 8 が手持ち、9 から 35 が上の 3 段、40 がオフハンド。変えてはいけない。 */
    CrossItemStack inventory(int index);

    void setInventory(int index, CrossItemStack stack);

    /** 数字キーと同じように、オフハンドと入れ替えるキーがあるか。1.15.2 までには無い。 */
    default boolean hasOffhandKey() {
        return true;
    }

    /** @param type ゲームの操作の種類。どの版でも同じ、列挙の値の名前 */
    void click(int slot, int button, String type);

    /** プレイヤーが自分で画面を閉じる。 */
    void close();

    /** 開いている画面のボタンを押したという、クライアントからの通信が届いたことにする。MOD の検査を動かすターゲットだけが実装する。 */
    default void press(int button) {
        throw new UnsupportedOperationException();
    }

    /** ボタンを押したという通信。形は、ランタイムのボタンの通信と同じ。 */
    static byte[] pressed(int screen, int button) {
        byte[] id = "crossforge2:screen_button".getBytes(StandardCharsets.UTF_8);
        return ByteBuffer.allocate(12 + id.length).putInt(id.length).put(id).putInt(screen).putInt(button).array();
    }

    // ここから下は、TckLiving と TckClientLiving が使う

    default void look(float yaw, float pitch) {
        throw new UnsupportedOperationException();
    }

    /** 利き手のアイテムを、空中で使う。 */
    default void useItem() {
        throw new UnsupportedOperationException();
    }

    /** ブロックの上の面を右クリックする。クライアントと同じく、ブロックが受け付けなければ、続けてアイテムを使う。 */
    default void useOn(BlockPosition pos) {
        throw new UnsupportedOperationException();
    }

    /** 利き手のアイテムで、ブロックの近くの生き物を右クリックする。 @return 処理されたか */
    default boolean useOnLiving(BlockPosition pos, boolean creative) {
        throw new UnsupportedOperationException();
    }

    default Position position() {
        throw new UnsupportedOperationException();
    }

    /** 前回の {@link #tick} から後に、画面の下に出した文字。翻訳キーと値。偽物の通信の相手でだけ分かる。 */
    default List<String> overlays() {
        throw new UnsupportedOperationException();
    }

    /** 体の 1 tick。実体の経過 tick、効果、プレイヤーの tick のイベントが進む。ゲームは、{@link #tick} とは別に、通信の処理の中で進める。 */
    default void tickBody() {
        throw new UnsupportedOperationException();
    }

    /** 付いているポーション効果の、ID、強さ（1 から）、残りの tick を、ID の順に並べたもの。例: {@code minecraft:speed 2 200} */
    default List<String> effects() {
        throw new UnsupportedOperationException();
    }

    /** 持ち物の枠のアイテムの説明。翻訳キーと値。 */
    default List<String> tooltip(int index) {
        throw new UnsupportedOperationException();
    }

    // ここから下は、TckGear が使う。性能がデータで決まる道具を登録できるターゲットだけが実装する

    /** 持っているものを足した、攻撃力と、1 秒に振れる回数。 */
    default double[] attack() {
        throw new UnsupportedOperationException();
    }

    /** 利き手のアイテムで、ブロックの場所にいる生き物を当てる。 @return 当てたか。生き物がいないときと、前に当てたあとの無敵の間は、当てない */
    default boolean attack(BlockPosition pos, boolean creative) {
        throw new UnsupportedOperationException();
    }

    /** ブロックの場所にいる生き物が、利き手のアイテムと同じものを持って、このプレイヤーを当てる。 @return 生き物が持っていたもの */
    default CrossItemStack struckBy(BlockPosition pos) {
        throw new UnsupportedOperationException();
    }

    /** 利き手の道具で壊す。 */
    default void breakBlock(BlockPosition pos) {
        throw new UnsupportedOperationException();
    }

    /** 利き手のアイテムの耐久を、ほかの MOD と同じ、ゲームの口で直接減らす。 */
    default void wear(int amount) {
        throw new UnsupportedOperationException();
    }

    /** 開いている金床の画面で、名前を書く。 */
    default void rename(String name) {
        throw new UnsupportedOperationException();
    }

    // ここから下は、TckEquipment が使う。装備の力を使えるターゲットだけが実装する

    /** 最大の体力、防御、移動の速さ。 */
    default double[] body() {
        throw new UnsupportedOperationException();
    }

    /** このプレイヤーのとげの鎧が、ブロックの場所にいる生き物を傷つける。 */
    default void thorns(BlockPosition pos) {
        throw new UnsupportedOperationException();
    }

    /** 開いているエンチャントの台で、いちばん下の段を選ぶ。経験値は要らない。付かなくても、次に出る物は変わる。 */
    default void chooseEnchantment() {
        throw new UnsupportedOperationException();
    }

    /** 保存した内容から作り直した、同じプレイヤー。 */
    default TckPlayer rejoin() {
        throw new UnsupportedOperationException();
    }
}
