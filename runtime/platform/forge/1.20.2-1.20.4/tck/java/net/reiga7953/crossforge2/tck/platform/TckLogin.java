package net.reiga7953.crossforge2.tck.platform;

import com.mojang.authlib.GameProfile;
import net.minecraft.network.Connection;
import net.minecraft.network.ConnectionProtocol;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.level.Level;

/** {@link PlatformTckPlayer} のうち、Minecraft の版で書き方が変わるところ。 */
final class TckLogin {
    private TckLogin() {
    }

    static ServerPlayer create(ServerLevel level, GameProfile profile, Connection connection) {
        // この版の接続は、段階（ログイン、設定、プレイ）を通信路の属性に持つ。握手を飛ばすので、プレイの段階にしておく
        connection.channel().attr(Connection.ATTRIBUTE_SERVERBOUND_PROTOCOL).set(ConnectionProtocol.PLAY.codec(PacketFlow.SERVERBOUND));
        connection.channel().attr(Connection.ATTRIBUTE_CLIENTBOUND_PROTOCOL).set(ConnectionProtocol.PLAY.codec(PacketFlow.CLIENTBOUND));
        CommonListenerCookie cookie = CommonListenerCookie.createInitial(profile);
        ServerPlayer player = new ServerPlayer(level.getServer(), level, profile, cookie.clientInformation());
        new ServerGamePacketListenerImpl(level.getServer(), connection, player, cookie);
        return player;
    }

    static Level level(ServerPlayer player) {
        return player.level();
    }
}
