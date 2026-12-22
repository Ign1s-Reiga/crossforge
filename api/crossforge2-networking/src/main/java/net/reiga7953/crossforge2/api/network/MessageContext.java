package net.reiga7953.crossforge2.api.network;

import net.reiga7953.crossforge2.api.world.CrossPlayer;
import net.reiga7953.crossforge2.api.world.CrossWorld;

/** メッセージを受け取ったときの文脈。{@link MessageHandler} の中でだけ有効。 */
public interface MessageContext {
    /** サーバー側では送ったプレイヤー、クライアント側では操作しているプレイヤー。 */
    CrossPlayer player();

    /** {@link #player()} がいるワールド。 */
    CrossWorld world();
}
