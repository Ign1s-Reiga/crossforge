package net.reiga7953.crossforge2.spi;

import net.reiga7953.crossforge2.api.world.CrossPlayer;

/**
 * 1 本の通信路で、バイト列をそのまま運ぶ。中身の意味、大きさの上限、向きの検査は crossforge2-runtime-common が受け持つ。
 * 受け取った側は、メインスレッドで CrossForgeRuntime の receiveFromClient か receiveFromServer に渡す。
 * 送るのは、送る側のメインスレッドからだけ。シングルプレイでは同じプロセスにサーバーとクライアントがあるので、物理的な側ではなくスレッドで見分ける。
 */
public interface NetworkBackend {
    /**
     * 物理クライアントでだけ呼ばれる。接続していなければ何もしない。
     *
     * @return クライアントのメインスレッド以外から呼ばれたら、送らずに false
     */
    boolean sendToServer(byte[] data);

    /** @return 送れないプレイヤー（クライアント側のもの）か、サーバーのメインスレッド以外から呼ばれたら false */
    boolean sendToPlayer(CrossPlayer player, byte[] data);

    /** @return サーバーが動いていないか、サーバーのメインスレッド以外から呼ばれたら false */
    boolean sendToAll(byte[] data);
}
