package net.reiga7953.crossforge2.runtime.neoforge1211;

import net.minecraft.world.entity.player.Player;
import net.reiga7953.crossforge2.api.world.CrossPlayer;
import net.reiga7953.crossforge2.api.world.Position;

import java.util.UUID;

record NeoForgePlayer(Player player) implements CrossPlayer {
    @Override
    public UUID uuid() {
        return player.getUUID();
    }

    @Override
    public String name() {
        return player.getGameProfile().getName();
    }

    @Override
    public Position position() {
        return Position.of(player.getX(), player.getY(), player.getZ());
    }
}
