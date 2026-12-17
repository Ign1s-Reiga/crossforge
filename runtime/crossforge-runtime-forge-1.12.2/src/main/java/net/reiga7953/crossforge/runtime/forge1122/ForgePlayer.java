package net.reiga7953.crossforge.runtime.forge1122;

import net.minecraft.entity.player.EntityPlayer;
import net.reiga7953.crossforge.api.world.CrossPlayer;
import net.reiga7953.crossforge.api.world.Position;

import java.util.UUID;

final class ForgePlayer implements CrossPlayer {
    private final EntityPlayer player;

    ForgePlayer(EntityPlayer player) {
        this.player = player;
    }

    EntityPlayer player() {
        return player;
    }

    @Override
    public UUID uuid() {
        return player.getUniqueID();
    }

    @Override
    public String name() {
        return player.getName();
    }

    @Override
    public Position position() {
        return Position.of(player.posX, player.posY, player.posZ);
    }
}
