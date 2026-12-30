package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.world.entity.player.Player;
import net.reiga7953.crossforge2.api.world.BlockHit;
import net.reiga7953.crossforge2.api.world.BlockPosition;
import net.reiga7953.crossforge2.api.world.CrossBlockState;
import net.reiga7953.crossforge2.api.world.CrossPlayer;
import net.reiga7953.crossforge2.api.world.Position;

import java.util.Optional;
import java.util.UUID;

public record PlatformPlayer(Player player) implements CrossPlayer {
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

    @Override
    public boolean mayEdit(BlockPosition pos) {
        return Levels.of(player).mayInteract(player, NativeValues.position(pos)) && player.mayBuild();
    }

    @Override
    public Optional<BlockHit> lookedAtBlock(boolean fluids) {
        return PlayerActions.lookedAtBlock(player, fluids);
    }

    @Override
    public Position pointInSight(double distance) {
        return PlayerActions.pointInSight(player, distance);
    }

    @Override
    public void launch(double x, double y, double z) {
        PlayerActions.launch(player, x, y, z);
    }

    @Override
    public boolean teleport(Position feet) {
        return PlayerActions.teleport(player, feet);
    }

    @Override
    public void showMessage(String key, Object... args) {
        PlayerActions.showMessage(player, key, args);
    }

    @Override
    public Optional<BlockPosition> placeBlock(BlockHit hit, CrossBlockState state) {
        return PlayerActions.placeBlock(this, hit, state);
    }
}
