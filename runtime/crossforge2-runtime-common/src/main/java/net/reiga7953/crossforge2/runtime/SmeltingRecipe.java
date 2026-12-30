package net.reiga7953.crossforge2.runtime;

import net.reiga7953.crossforge2.api.Id;

import java.util.List;

/**
 * かまどのレシピのデータファイルが無いターゲット（1.12.2）で、MOD の JAR に入っている一覧の 1 行。
 *
 * @param recipe      レシピの名前。名前空間は MOD ID
 * @param ingredients 素材の候補。どれか 1 つを焼けばよい。{@code ore:} で始まれば、小文字にした鉱石辞書の名前
 * @param result      できるアイテム。1 個できる
 */
public record SmeltingRecipe(Id recipe, List<Id> ingredients, Id result, float experience) {
}
