package net.reiga7953.crossforge2.api.gear;

import net.reiga7953.crossforge2.api.entity.CrossLiving;
import net.reiga7953.crossforge2.api.item.CrossItemStack;
import net.reiga7953.crossforge2.api.world.CrossPlayer;
import net.reiga7953.crossforge2.api.world.CrossWorld;

/** 生き物に当てたときの文脈。 */
public interface GearHitContext {
    CrossPlayer player();

    /** 当てた道具の実物。最後の 1 回なら、もう使い切っている。 */
    CrossItemStack stack();

    /** 当てられた生き物。このダメージで倒れたものも来る。 */
    CrossLiving target();

    CrossWorld world();
}
