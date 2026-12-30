package net.reiga7953.crossforge2.runtime;

import net.reiga7953.crossforge2.api.world.BlockHit;
import net.reiga7953.crossforge2.api.world.BlockPosition;
import net.reiga7953.crossforge2.api.world.CrossBlockState;
import net.reiga7953.crossforge2.api.world.CrossPlayer;
import net.reiga7953.crossforge2.api.world.Position;

import java.util.Optional;

/** 偽のプレイヤーのうち、共通部の検査では使わないもの。backend だけが実装する。 */
abstract class UnusedPlayer implements CrossPlayer {
    @Override
    public Optional<BlockHit> lookedAtBlock(boolean fluids) {
        throw new UnsupportedOperationException();
    }

    @Override
    public Position pointInSight(double distance) {
        throw new UnsupportedOperationException();
    }

    @Override
    public void launch(double x, double y, double z) {
        throw new UnsupportedOperationException();
    }

    @Override
    public boolean teleport(Position feet) {
        throw new UnsupportedOperationException();
    }

    @Override
    public void showMessage(String key, Object... args) {
        throw new UnsupportedOperationException();
    }

    @Override
    public Optional<BlockPosition> placeBlock(BlockHit hit, CrossBlockState state) {
        throw new UnsupportedOperationException();
    }
}
