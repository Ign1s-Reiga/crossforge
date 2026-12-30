package net.reiga7953.crossforge2.api.equipment;


import net.reiga7953.crossforge2.api.Requires;
import net.reiga7953.crossforge2.api.item.CrossItemStack;

import java.util.List;
import java.util.Optional;
import java.util.function.Function;

/**
 * どの MOD の装備にも効く力と、戦いの通知の入口。{@code ctx.module(Equipment.class)} で取得する。
 *
 * <p>登録は、{@code ModInitializer.onInitialize} の中で行う。{@code Gear} の道具は、性能を自分で決めるので、対象にならない。
 */
public interface Equipment {
    /** 装備の種類。弓、クワ、盾、{@code Gear} の道具などは空。 */
    @Requires("equipment.kind")
    Optional<EquipmentKind> kind(CrossItemStack stack);

    /**
     * スタックから、装備している間だけ足す力を決める。{@link #kind} のあるスタックが、その種類の正しい場所（道具と剣は利き手、
     * 防具は着ける場所）にあるときだけ聞かれる。プレイヤーにも、ほかの生き物にも効く。バニラの能力値の説明には出ない。
     *
     * <p>装備が変わったときと、掘っている間は毎 tick、クライアントとサーバーの両方で呼ばれる。スタックの内容だけから決める。
     *
     * @param bonuses 無ければ空の一覧を返す。例外を投げるか {@code null} を返すと、力が無いものとして扱い、CF2206 を出す
     */
    @Requires("equipment.bonus")
    void bonuses(Function<CrossItemStack, List<EquipmentBonus>> bonuses);

    /**
     * どのアイテムの説明にも、行を足せるようにする。クライアントが、説明を出すたびに呼ぶ。
     *
     * @param key    翻訳キー
     * @param values {@code %s} に順に入れる文字列か整数。{@code null} を返したスタックには出さない
     */
    @Requires("equipment.tooltip")
    void tooltip(String key, Function<CrossItemStack, List<Object>> values);

    /**
     * プレイヤーが利き手で直接当てて、相手の体力が減る直前の処理。サーバー側でだけ呼ばれる。矢や、とげの鎧では呼ばれない。
     * この中で相手を傷つけない。相手が途中で倒れると、ゲームが止まるターゲットがある。
     */
    @Requires("equipment.strike")
    void onStrike(StrikeHandler handler);

    /** プレイヤーがブロックを掘り終えて、壊れる直前の処理。サーバー側でだけ呼ばれる。物が落ちる道具で掘ったときだけ。 */
    @Requires("equipment.breaking")
    void onBreaking(BreakingHandler handler);

    /** プレイヤーが利き手で直接、プレイヤー以外の生き物を倒し、落とす物が決まったあとの処理。サーバー側でだけ呼ばれる。 */
    @Requires("equipment.kill")
    void onKill(KillHandler handler);

    /** 敵が初めてワールドに入った tick の終わりの処理。1 体に 1 回だけ、サーバー側で呼ばれる。 */
    @Requires("equipment.spawn")
    void onHostileSpawn(SpawnHandler handler);
}
