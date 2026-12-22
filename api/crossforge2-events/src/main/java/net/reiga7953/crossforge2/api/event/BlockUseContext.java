package net.reiga7953.crossforge2.api.event;

import net.reiga7953.crossforge2.api.world.BlockPosition;

/** ブロックを右クリックしたときの文脈。{@link #stack()} は手に持っているもので、素手なら空になる。 */
public interface BlockUseContext extends ItemUseContext {
    /** 右クリックされたブロックの座標。 */
    BlockPosition position();
}
