package net.reiga7953.crossforge2.tck.platform;

import com.mojang.authlib.GameProfile;
import net.minecraft.network.Connection;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.network.registration.NetworkRegistry;

/** {@link PlatformTckPlayer} のうち、Minecraft の版で書き方が変わるところ。 */
final class TckLogin {
    private TckLogin() {
    }

    static ServerPlayer create(ServerLevel level, GameProfile profile, Connection connection) {
        // 通信の取り決めが済んだことにしないと、MOD の通信を送れない
        NetworkRegistry.configureMockConnection(connection);
        CommonListenerCookie cookie = CommonListenerCookie.createInitial(profile, false);
        ServerPlayer player = new ServerPlayer(level.getServer(), level, profile, cookie.clientInformation());
        new ServerGamePacketListenerImpl(level.getServer(), connection, player, cookie);
        return player;
    }

    static Level level(ServerPlayer player) {
        return player.level();
    }
}
