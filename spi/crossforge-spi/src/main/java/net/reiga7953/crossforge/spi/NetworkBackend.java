package net.reiga7953.crossforge.spi;

import net.reiga7953.crossforge.api.world.CrossPlayer;

/**
 * 1 本の通信路で、バイト列をそのまま運ぶ。中身の意味、大きさの上限、向きの検査は crossforge-runtime-common が受け持つ。
 * 受け取った側は、メインスレッドで CrossForgeRuntime の receiveFromClient か receiveFromServer に渡す。
 */
public interface NetworkBackend {
    /** 物理クライアントでだけ呼ばれる。接続していなければ何もしない。 */
    void sendToServer(byte[] data);

    /** @return 送れないプレイヤー（クライアント側のもの）なら false */
    boolean sendToPlayer(CrossPlayer player, byte[] data);

    /** @return サーバーが動いていなければ false */
    boolean sendToAll(byte[] data);
}
