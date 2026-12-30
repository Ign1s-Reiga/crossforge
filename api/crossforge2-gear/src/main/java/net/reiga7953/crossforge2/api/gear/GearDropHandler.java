package net.reiga7953.crossforge2.api.gear;

import net.reiga7953.crossforge2.api.item.CrossItemStack;

/**
 * 落とす物を変える処理。{@link GearDef#changeDrops} に渡す。落とす物が決まったあと、1 スタックに 1 回、サーバー側で呼ばれる。
 *
 * <p>この道具で掘ったブロックだけが対象。使い切っていた道具、クリエイティブモード、爆発、水で流れたもの、入れ物の中身では呼ばれない。
 */
@FunctionalInterface
public interface GearDropHandler {
    /**
     * @param drop 落ちるはずの物。空ではない
     * @return 代わりに落とす物。渡された drop をそのまま返してよく、空なら落とさない。null か、1 つの枠に重ねられる数を超えるものを返すと、元の物が落ちる
     */
    CrossItemStack change(GearDropContext context, CrossItemStack drop);
}
