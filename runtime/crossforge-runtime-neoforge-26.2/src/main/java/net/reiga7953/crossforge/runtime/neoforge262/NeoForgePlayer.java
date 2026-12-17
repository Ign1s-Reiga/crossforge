package net.reiga7953.crossforge.runtime.neoforge262;

import net.minecraft.world.entity.player.Player;
import net.reiga7953.crossforge.api.world.CrossPlayer;
import net.reiga7953.crossforge.api.world.Position;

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
