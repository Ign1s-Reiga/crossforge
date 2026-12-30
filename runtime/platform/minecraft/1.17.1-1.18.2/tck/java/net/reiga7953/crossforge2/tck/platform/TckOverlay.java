package net.reiga7953.crossforge2.tck.platform;

import net.minecraft.network.chat.ChatType;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundChatPacket;
import net.minecraft.server.level.ServerPlayer;

import java.util.Optional;

/** 送った内容のうち、アイテム欄の上に出る文字。送り方が Minecraft の版で違う。 */
final class TckOverlay {
    private TckOverlay() {
    }

    static Optional<Component> text(Object packet, ServerPlayer player) {
        return packet instanceof ClientboundChatPacket chat && chat.getType() == ChatType.GAME_INFO
                ? Optional.of(chat.getMessage()) : Optional.empty();
    }
}
