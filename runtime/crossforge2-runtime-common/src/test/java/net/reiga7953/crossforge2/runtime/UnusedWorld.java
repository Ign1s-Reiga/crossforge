package net.reiga7953.crossforge2.runtime;

import net.reiga7953.crossforge2.api.Id;
import net.reiga7953.crossforge2.api.world.BlockPosition;
import net.reiga7953.crossforge2.api.world.CrossWorld;
import net.reiga7953.crossforge2.api.world.Position;

/** 偽のワールドのうち、共通部の検査では使わないもの。backend だけが実装する。 */
abstract class UnusedWorld implements CrossWorld {
    @Override
    public void showDust(Position center, int rgb, int count, double spread) {
        throw new UnsupportedOperationException();
    }

    @Override
    public boolean placeFluid(BlockPosition pos, Id fluid) {
        throw new UnsupportedOperationException();
    }

    @Override
    public boolean removeFluid(BlockPosition pos) {
        throw new UnsupportedOperationException();
    }

    @Override
    public boolean grow(BlockPosition pos) {
        throw new UnsupportedOperationException();
    }

    @Override
    public long dayTime() {
        throw new UnsupportedOperationException();
    }

    @Override
    public long gameTime() {
        throw new UnsupportedOperationException();
    }

    @Override
    public boolean canSeeSky(BlockPosition pos) {
        throw new UnsupportedOperationException();
    }

    @Override
    public boolean isRaining() {
        throw new UnsupportedOperationException();
    }

    @Override
    public long seed() {
        throw new UnsupportedOperationException();
    }

    @Override
    public boolean breakBlock(BlockPosition pos) {
        throw new UnsupportedOperationException();
    }
}
