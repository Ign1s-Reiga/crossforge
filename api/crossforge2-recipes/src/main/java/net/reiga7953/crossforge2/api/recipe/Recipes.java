package net.reiga7953.crossforge2.api.recipe;

import net.reiga7953.crossforge2.api.Handle;
import net.reiga7953.crossforge2.api.Id;
import net.reiga7953.crossforge2.api.Requires;
import net.reiga7953.crossforge2.api.item.CrossItemStack;
import net.reiga7953.crossforge2.api.world.CrossWorld;

import java.util.Optional;

/** 機械のレシピの入口。{@code ctx.module(Recipes.class)} で取得する。 */
public interface Recipes {
    /**
     * 機械のレシピの種類を登録する。レシピは {@code crossforge/recipes/} の JSON に、{@code "type": "<MOD ID>:<path>"} と書いて置く。
     *
     * @param path 小文字、数字、アンダースコア、フォルダの区切りの {@code /} だけを使える
     */
    @Requires("recipe.machine")
    Handle<RecipeKind> kind(String path, RecipeKindDef def);

    /** バニラのかまどのレシピ。ほかの MOD やデータパックが足したものも含む。素材と完成品は 1 つずつで、{@code integer} の項目は無い。 */
    @Requires("recipe.smelting")
    RecipeKind smelting();

    /** かまどの燃料にしたときに燃える tick 数。燃料でなければ 0。決めるのはサーバーの側。クライアントの側では、データパックで変えた値と違うことがある。 */
    @Requires("recipe.smelting")
    int burnTime(CrossItemStack stack);

    /**
     * アイテムを、データの付いていない 1 個のスタックとして、かまどの燃料にしたときに燃える tick 数。燃料でないものと、無いアイテムは 0。
     *
     * <p>{@code SlotsDef.accept} で、燃料だけが入る枠を作るために使う。クライアントでも答える。
     * 例: {@code SlotsDef.create("fuel", 1).accept(0, item -> recipes.burnTime(item) > 0)}
     */
    @Requires("recipe.smelting")
    int burnTime(Id item);

    /**
     * かまどで焼いた結果。重なっている分を、まとめて焼いたものとして数える。渡したスタックは変えない。サーバー側で使う。
     *
     * @return 新しいスタック。焼けないもの、結果が 1 つの枠に収まらないもの、クライアント側では空
     */
    @Requires("recipe.smelting")
    Optional<CrossItemStack> smeltingResult(CrossWorld world, CrossItemStack stack);
}
