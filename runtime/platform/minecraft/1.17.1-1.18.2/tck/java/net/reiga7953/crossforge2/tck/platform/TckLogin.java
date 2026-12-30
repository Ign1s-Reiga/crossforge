package net.reiga7953.crossforge2.tck.platform;

import com.mojang.authlib.GameProfile;
import net.minecraft.network.Connection;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.level.Level;

/** {@link PlatformTckPlayer} のうち、Minecraft の版で書き方が変わるところ。 */
final class TckLogin {
    private TckLogin() {
    }

    static ServerPlayer create(ServerLevel level, GameProfile profile, Connection connection) {
        ServerPlayer player = new ServerPlayer(level.getServer(), level, profile);
        new ServerGamePacketListenerImpl(level.getServer(), connection, player);
        return player;
    }

    static Level level(ServerPlayer player) {
        return player.getCommandSenderWorld();
    }
}
