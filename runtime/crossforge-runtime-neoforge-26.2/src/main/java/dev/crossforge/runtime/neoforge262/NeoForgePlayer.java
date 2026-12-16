package dev.crossforge.runtime.neoforge262;

import dev.crossforge.api.world.CrossPlayer;
import dev.crossforge.api.world.Position;
import net.minecraft.world.entity.player.Player;

import java.util.UUID;

record NeoForgePlayer(Player player) implements CrossPlayer {
    @Override
    public UUID uuid() {
        return player.getUUID();
    }

    @Override
    public String name() {
        return player.getGameProfile().name();
    }

    @Override
    public Position position() {
        return Position.of(player.getX(), player.getY(), player.getZ());
    }
}
