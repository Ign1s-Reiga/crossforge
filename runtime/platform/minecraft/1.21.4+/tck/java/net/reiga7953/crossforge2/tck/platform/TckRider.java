package net.reiga7953.crossforge2.tck.platform;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import net.minecraft.network.protocol.game.ServerboundMoveVehiclePacket;
import net.minecraft.world.entity.Entity;

/** クライアント専用。乗る検査の操作のうち、Minecraft の版で書き方が変わるところ。 */
final class TckRider {
    private TckRider() {
    }

    static void connect(Minecraft client, ServerAddress address, ServerData data) {
        ConnectScreen.startConnecting(new TitleScreen(), client, address, data, false, null);
    }

    static ServerboundMoveVehiclePacket moved(Entity vehicle) {
        return ServerboundMoveVehiclePacket.fromEntity(vehicle);
    }

    static ServerboundMovePlayerPacket moved(double x, double y, double z) {
        return new ServerboundMovePlayerPacket.Pos(x, y, z, false, false);
    }
}
