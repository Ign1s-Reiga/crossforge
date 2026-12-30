package net.reiga7953.crossforge2.api.equipment;


import net.reiga7953.crossforge2.api.entity.CrossLiving;
import net.reiga7953.crossforge2.api.item.CrossItemStack;
import net.reiga7953.crossforge2.api.world.CrossPlayer;

/** 倒したときの文脈。 */
public interface KillContext {
    CrossPlayer player();

    /** 利き手に持っている物の実物。素手なら空。 */
    CrossItemStack stack();

    /** 倒した相手。体力は 0。 */
    CrossLiving target();

    /** 落とす物を、倒した人の足元に出す。物は増えも減りもしない。 */
    void gatherDrops();

    /**
     * 相手のいた場所に、経験値を足す。
     *
     * @param points 1 から 1,000
     */
    void addExperience(int points);
}
