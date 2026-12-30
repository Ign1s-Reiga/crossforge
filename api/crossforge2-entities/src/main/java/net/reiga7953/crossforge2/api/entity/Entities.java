package net.reiga7953.crossforge2.api.entity;

import net.reiga7953.crossforge2.api.Handle;
import net.reiga7953.crossforge2.api.Requires;
import net.reiga7953.crossforge2.api.registry.CrossItem;
import net.reiga7953.crossforge2.api.world.BlockPosition;
import net.reiga7953.crossforge2.api.world.CrossPlayer;
import net.reiga7953.crossforge2.api.world.CrossWorld;

import java.util.List;

/** 生き物の API の入口。{@code ctx.module(Entities.class)} で取得する。{@link #onPlayerInterval} と {@link #onItemUse} のほかは、いつ使ってもよい。 */
public interface Entities {
    /**
     * 中心のブロックから radius ブロック以内の立方体に、足元の位置が入っている生き物。近い順。
     * プレイヤーと、自分で動く生き物が入る。防具立て、観戦モードのプレイヤー、死んだもの、読み込まれていない場所のものは入らない。
     * サーバー側で呼ぶ。クライアント側では空。
     *
     * @param radius 1 から 32
     */
    @Requires("entity.living")
    List<CrossLiving> living(CrossWorld world, BlockPosition center, int radius);

    /**
     * 同じ範囲に落ちていて、いま拾えるアイテム。近い順。投げた直後のように、拾えるまで待つものは入らない。
     * サーバー側で呼ぶ。クライアント側では空。
     *
     * @param radius 1 から 32
     */
    @Requires("entity.dropped-items")
    List<DroppedItem> droppedItems(CrossWorld world, BlockPosition center, int radius);

    /** このプレイヤーの、生き物としての窓口。 */
    @Requires("entity.living")
    CrossLiving living(CrossPlayer player);

    /**
     * バニラのポーション効果。例: {@code vanillaEffect("cf:speed")}
     * <p>
     * 使えるのは、対応表（{@code effects.toml}）にあるもの。ほかの名前は CF2107 で止まるので、起動時に取得しておく。
     */
    @Requires("entity.effect")
    Handle<CrossEffect> vanillaEffect(String cfId);

    /**
     * サーバーで、生きているプレイヤー 1 人につき ticks に 1 回呼ぶ処理を登録する。{@code ModInitializer.onInitialize} の中で呼ぶ。
     * プレイヤーごとに数えるので、全員が同じ tick に重なることは少ない。入り直したときと生き返ったときは、数え直すことがある。
     *
     * @param ticks 20 から 1,200
     */
    @Requires("player.interval")
    void onPlayerInterval(int ticks, PlayerHandler handler);

    /**
     * このアイテムを手に持って生き物を右クリックしたときの処理を決める。{@code ModInitializer.onInitialize} の中で、アイテム 1 つにつき 1 回だけ呼ぶ。
     * 生き物の側が先に処理したとき（村人の取引など）は、呼ばれない。
     *
     * <p>バニラのアイテムも渡せる。そのときは、MOD が作った生き物（{@code MobDef}）を右クリックしたときだけ呼ばれる。
     * いくつもの MOD が同じアイテムに決めてよく、{@code PASS} でないものを返すまで、登録した順に呼ばれる。
     *
     * @param item 同じ MOD の {@code Registrar.item} か、{@code Registrar.vanillaItem} が返したもの
     */
    @Requires("entity.item-use")
    void onItemUse(Handle<CrossItem> item, LivingUseHandler handler);
}
