package net.reiga7953.crossforge2.runtime;

/** 機械のレシピのファイルを使えない理由。起動を止めるか警告にするかは、{@link RecipeTable} が決める。 */
final class RecipeProblem extends Exception {
    private static final long serialVersionUID = 1L;

    RecipeProblem(String message) {
        super(message);
    }
}
