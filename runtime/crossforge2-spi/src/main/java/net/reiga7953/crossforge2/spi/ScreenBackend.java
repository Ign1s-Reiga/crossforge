package net.reiga7953.crossforge2.spi;

import net.reiga7953.crossforge2.api.Id;
import net.reiga7953.crossforge2.api.item.CrossItemStack;
import net.reiga7953.crossforge2.api.world.BlockPosition;
import net.reiga7953.crossforge2.api.world.CrossPlayer;
import net.reiga7953.crossforge2.api.world.CrossWorld;

import java.util.Optional;
import java.util.OptionalInt;

/** 画面。枠のクリックと同期はプラットフォームのメニューに任せ、配置と検査は crossforge2-runtime-common が受け持つ。 */
public interface ScreenBackend {
    void registerScreen(Id id, ScreenLayout layout);

    /** @return 開いた画面の番号。開けなければ空 */
    OptionalInt open(CrossPlayer player, BlockPosition pos, Id screen, ScreenSession session);

    /** プレイヤーがいるワールド。同じワールドを指す窓口は equals で等しい。 */
    CrossWorld world(CrossPlayer player);

    boolean isSpectator(CrossPlayer player);

    /**
     * サーバーで、プレイヤーがいま開いている画面。{@code screen.controls} を提供する backend だけが実装する。
     *
     * @return {@link #open} に渡したもの。番号の違う画面を開いているか、何も開いていなければ空
     */
    default Optional<ScreenSession> session(CrossPlayer player, int number) {
        return Optional.empty();
    }

    /** サーバーで、プレイヤーがカーソルに持っているもの。{@link #session} と同じ backend だけが実装する。 */
    default CrossItemStack carried(CrossPlayer player) {
        throw new UnsupportedOperationException();
    }

    /**
     * アイテムの種類を表す、ゲームの通信と同じ番号。サーバーとクライアントで等しい。{@link #session} と同じ backend だけが実装する。
     *
     * @return 空のスタックなら 0
     */
    default int itemNumber(CrossItemStack stack) {
        throw new UnsupportedOperationException();
    }

    /**
     * クライアントで、いま開いている画面の値。届いた値を書き込むと、次に描くときの {@link ScreenView#values} になる。
     *
     * @return 長さは {@link ScreenLayout#values}。番号の違う画面を開いているか、何も開いていなければ空
     */
    Optional<long[]> values(CrossPlayer player, int number);
}
