package net.reiga7953.crossforge2.spi;

import net.reiga7953.crossforge2.api.Id;
import net.reiga7953.crossforge2.api.item.CrossItemStack;
import net.reiga7953.crossforge2.api.world.CrossWorld;

import java.util.Optional;
import java.util.Set;

/**
 * 機械のレシピのうち、ゲームに聞かないと分からないこと。レシピの読み取りと照合は crossforge2-runtime-common が持つ。
 *
 * <p>これを提供する backend は、データパックを読み込むたびに {@code CrossForgeRuntime.reloadRecipes} を呼ぶ。
 */
public interface RecipeBackend {
    /**
     * かまどのレシピのうち、input に当てはまるもの。サーバーのメインスレッドで、枠の中身が変わったときに呼ばれる。
     *
     * @param world サーバーのワールド
     * @param input 空ではない。書き換えてはいけない
     */
    Optional<Smelting> smelting(CrossWorld world, CrossItemStack input);

    /** かまどの燃料にしたときに燃える tick 数。燃料でなければ 0。サーバーのメインスレッドで、毎 tick 呼ばれうる。 */
    int burnTime(CrossItemStack stack);

    /**
     * アイテムのタグの中身。{@code reloadRecipes} の中でだけ呼ばれ、読み込んだばかりのデータパックのタグで答える。
     *
     * @param tag このターゲットでのタグの ID
     * @return このターゲットでのアイテムの ID。タグが無ければ空
     */
    Set<Id> itemsInTag(Id tag);

    /**
     * かまどのレシピ。
     *
     * @param id       レシピの ID。ID の無い版では、完成品のアイテムの ID
     * @param result   新しいスタック。共通部がしばらく持つので、ゲームのレシピが持つ実体を渡してはいけない
     * @param duration 掛かる tick 数
     */
    record Smelting(Id id, CrossItemStack result, int duration) {
    }
}
