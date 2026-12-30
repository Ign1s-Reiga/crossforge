package net.reiga7953.crossforge2.api.gear;

import net.reiga7953.crossforge2.api.item.CrossItemStack;
import net.reiga7953.crossforge2.api.world.BlockPosition;
import net.reiga7953.crossforge2.api.world.CrossBlockState;
import net.reiga7953.crossforge2.api.world.CrossPlayer;
import net.reiga7953.crossforge2.api.world.CrossWorld;

/** ブロックを掘り終えたときの文脈。 */
public interface GearMinedContext {
    CrossPlayer player();

    /** 掘った道具の実物。最後の 1 回なら、もう使い切っている。 */
    CrossItemStack stack();

    CrossWorld world();

    BlockPosition position();

    /** 掘ったブロックの、壊れる前の状態。ワールドには、まだ残っていることも、もう無いこともある。 */
    CrossBlockState state();
}
