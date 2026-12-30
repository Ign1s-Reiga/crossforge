package net.reiga7953.crossforge2.api.equipment;


import net.reiga7953.crossforge2.api.item.CrossItemStack;
import net.reiga7953.crossforge2.api.world.BlockPosition;
import net.reiga7953.crossforge2.api.world.CrossBlockState;
import net.reiga7953.crossforge2.api.world.CrossPlayer;
import net.reiga7953.crossforge2.api.world.CrossWorld;

/** 掘り終えたときの文脈。ブロックはまだ壊れておらず、耐久も減っていない。 */
public interface BreakingContext {
    CrossPlayer player();

    /** 利き手に持っている物の実物。素手なら空。 */
    CrossItemStack stack();

    CrossWorld world();

    BlockPosition position();

    CrossBlockState state();

    /**
     * ほかのブロックを、同じ人が同じ道具で掘る。落ちる物、経験値、耐久、空腹、エンチャントは、手で掘ったのと同じになる。
     * ここで掘ったブロックでは、{@link Equipment#onBreaking} は呼ばれない。
     *
     * @param position 掘っているブロックから、どの向きにも 16 ブロックまで
     * @return 掘れたか。クリエイティブモード、空気、液体、岩盤のように掘れないもの、読み込んでいない所、その人が変えられない所、保護の MOD が止めた所と、
     *         元のブロックを掘る前に道具が壊れるときは、何もせずに {@code false}
     */
    boolean mineAlso(BlockPosition position);
}
