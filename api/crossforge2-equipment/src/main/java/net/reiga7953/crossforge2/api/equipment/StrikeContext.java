package net.reiga7953.crossforge2.api.equipment;


import net.reiga7953.crossforge2.api.entity.CrossLiving;
import net.reiga7953.crossforge2.api.item.CrossItemStack;
import net.reiga7953.crossforge2.api.world.CrossPlayer;

/** 当てたときの文脈。 */
public interface StrikeContext {
    CrossPlayer player();

    /** 利き手に持っている物の実物。素手なら空。 */
    CrossItemStack stack();

    CrossLiving target();

    /** これから減る体力。鎧、薬、黄色いハートで減らなかった分は入らない。いまの体力は超えない。0 のときは呼ばれない。 */
    float damage();
}
