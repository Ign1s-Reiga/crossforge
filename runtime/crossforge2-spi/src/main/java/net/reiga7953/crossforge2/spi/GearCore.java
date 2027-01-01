package net.reiga7953.crossforge2.spi;

import net.reiga7953.crossforge2.api.item.CrossItemStack;
import net.reiga7953.crossforge2.api.registry.ToolType;
import net.reiga7953.crossforge2.api.world.BlockPosition;
import net.reiga7953.crossforge2.api.world.CrossBlockState;
import net.reiga7953.crossforge2.api.world.CrossPlayer;
import net.reiga7953.crossforge2.api.world.CrossWorld;

import java.util.Optional;

/** 道具か武器 1 種類。共通部が作る。 */
public interface GearCore {
    /** 空なら剣。 */
    Optional<ToolType> tool();

    /** {@link #drop} を呼ぶ要があるか。どの種類も false なら、落とす物に手を出さない。 */
    boolean changesDrops();

    /** いまの性能。両側で、描画のたびにも呼んでよく、例外を投げない。減った耐久は読まない。 */
    GearState state(CrossItemStack stack);

    /**
     * 耐久を減らす。負なら直す。サーバー側で、クリエイティブモードでないときに呼ぶ。スタックは消えない。
     *
     * @return いま使い切ったなら true
     */
    boolean wear(CrossItemStack stack, int amount);

    /** プレイヤーが生き物に当て、ダメージが入った。サーバー側でだけ呼ぶ。耐久も、ここで減らす。 */
    void hit(CrossItemStack stack, CrossPlayer player, EntityBackend.LivingHost target, CrossWorld world, boolean creative);

    /**
     * プレイヤーがブロックを掘り終えた。サーバー側でだけ呼び、クリエイティブモードでは呼ばない。耐久も、ここで減らす。
     *
     * @param instant 固さ 0 のブロックか
     */
    void mined(CrossItemStack stack, CrossPlayer player, CrossWorld world, BlockPosition position, CrossBlockState state, boolean instant);

    /**
     * 落とす物を変える。1 スタックに 1 回呼ぶ。
     *
     * @param tool 掘った道具の、{@link #mined} で耐久が減る前の写し
     * @param drop 空ではない
     * @return 空のこともある
     */
    CrossItemStack drop(CrossItemStack tool, CrossWorld world, BlockPosition position, CrossBlockState state, CrossItemStack drop);
}
