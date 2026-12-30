package net.reiga7953.crossforge2.api.gear;

import net.reiga7953.crossforge2.api.item.CrossItemStack;
import net.reiga7953.crossforge2.api.world.BlockPosition;
import net.reiga7953.crossforge2.api.world.CrossBlockState;
import net.reiga7953.crossforge2.api.world.CrossWorld;

/** 落とす物を変えるときの文脈。ほかの MOD の採掘機が掘ったときもあるので、プレイヤーは分からない。 */
public interface GearDropContext {
    /** 掘った道具の写し。書いたデータは捨てられる。 */
    CrossItemStack stack();

    CrossWorld world();

    BlockPosition position();

    /** 掘ったブロックの、壊れる前の状態。 */
    CrossBlockState state();
}
