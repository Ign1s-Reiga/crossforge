package net.reiga7953.crossforge2.tck.platform;

import net.minecraft.core.Registry;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSystemChatPacket;
import net.minecraft.server.level.ServerPlayer;

import java.util.Optional;

/** 送った内容のうち、アイテム欄の上に出る文字。送り方が Minecraft の版で違う。 */
final class TckOverlay {
    private TckOverlay() {
    }

    static Optional<Component> text(Object packet, ServerPlayer player) {
        return packet instanceof ClientboundSystemChatPacket chat && chat.resolveType(player.server.registryAccess().registryOrThrow(Registry.CHAT_TYPE_REGISTRY)).overlay().isPresent()
                ? Optional.of(chat.content()) : Optional.empty();
    }
}
