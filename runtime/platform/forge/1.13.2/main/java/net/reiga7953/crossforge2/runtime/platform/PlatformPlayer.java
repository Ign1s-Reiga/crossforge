package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.entity.player.EntityPlayer;
import net.reiga7953.crossforge2.api.world.BlockHit;
import net.reiga7953.crossforge2.api.world.BlockPosition;
import net.reiga7953.crossforge2.api.world.CrossBlockState;
import net.reiga7953.crossforge2.api.world.CrossPlayer;
import net.reiga7953.crossforge2.api.world.Position;

import java.util.Optional;
import java.util.UUID;

public final class PlatformPlayer implements CrossPlayer {
    private final EntityPlayer player;

    public PlatformPlayer(EntityPlayer player) {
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
        return player.getGameProfile().getName();
    }

    @Override
    public Position position() {
        return Position.of(player.getPositionVector().x, player.getPositionVector().y, player.getPositionVector().z);
    }

    @Override
    public boolean mayEdit(BlockPosition pos) {
        return player.world.isBlockModifiable(player, NativeValues.position(pos)) && player.isAllowEdit();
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
