package net.reiga7953.crossforge2.api.gear;

import net.reiga7953.crossforge2.api.Handle;
import net.reiga7953.crossforge2.api.Requires;
import net.reiga7953.crossforge2.api.item.CrossItemStack;
import net.reiga7953.crossforge2.api.registry.CrossItem;
import net.reiga7953.crossforge2.api.registry.ItemDef;

import java.util.OptionalInt;

/**
 * 性能がデータで決まる道具と武器の入口。{@code ctx.module(Gear.class)} で取得する。
 *
 * <p>バニラの道具と違い、使い切っても消えない。エンチャントは付かず、作業台、金床、砥石で合わせて直すこともできない。
 * {@code CrossItemStack.damage} も使えるが、{@code maxDamage()} はゲームの値で、使える回数より 1 多い。画面と説明には {@link #usesLeft} を使う。
 */
public interface Gear {
    /**
     * 道具か武器を登録する。
     *
     * @param item 見た目に関わる定義。スタック数は 1、耐久は {@link GearDef#stats} で決まるので、書くと例外になる
     */
    @Requires("gear.tool")
    Handle<CrossItem> gear(String path, ItemDef item, GearDef gear);

    /** あと何回使えるか。使い切ったものと、性能を読めないものは 0。{@link #gear} で登録したものでなければ空。 */
    @Requires("gear.tool")
    OptionalInt usesLeft(CrossItemStack stack);

    /**
     * 直す。クリエイティブモードかどうかは見ない。
     *
     * @param uses 使えるようにする回数。0 以上
     * @return 直した回数。{@link #gear} で登録したものでないか、性能を読めなければ 0
     */
    @Requires("gear.tool")
    int repair(CrossItemStack stack, int uses);
}
