package net.reiga7953.crossforge2.api.recipe;

import net.reiga7953.crossforge2.api.Id;

/** 見つかったレシピ。処理 1 回の範囲でだけ有効で、保持してはいけない。続きかどうかは、{@link #id} を保存して見分ける。 */
public interface MachineRecipe {
    Id id();

    /** 掛かる tick 数。1 以上。 */
    int duration();

    /** {@link RecipeKindDef#integer} で宣言した項目の値。 */
    int integer(String name);

    /** 完成品が、確率によらず全部入るか。 */
    boolean fits();

    /** 素材を減らし、完成品を入れる。素材が足りないか、完成品が全部は入らなければ、何も変えずに false を返す。 */
    boolean finish();
}
