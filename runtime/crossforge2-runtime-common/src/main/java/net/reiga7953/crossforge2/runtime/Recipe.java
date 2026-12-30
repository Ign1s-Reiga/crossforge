package net.reiga7953.crossforge2.runtime;

import net.reiga7953.crossforge2.api.Id;
import net.reiga7953.crossforge2.api.item.CrossItemStack;

import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;

/** 照合できる形にしたレシピ。MOD のレシピもバニラのかまどのレシピも、この形にして同じ処理で扱う。 */
record Recipe(Id id, int duration, Map<String, Integer> integers, List<Ingredient> ingredients, List<Result> results,
        List<FluidIngredient> fluidIngredients, List<FluidResult> fluidResults) {
    /** 2 つ以上に当てはまるときに選ぶ順。すべてのターゲットで同じになるよう、読み込んだ順には頼らない。 */
    static final Comparator<Recipe> ORDER = Comparator.comparingInt((Recipe recipe) -> -recipe.ingredients.size() - recipe.fluidIngredients.size())
            .thenComparing(recipe -> recipe.id.toString());

    record Ingredient(Predicate<CrossItemStack> accepts, int count) {
    }

    /** @param stack 書き換えてはいけない */
    record Result(CrossItemStack stack, double chance) {
    }

    /** @param consume 減らすか。減らさなければ、入っていることだけを求める */
    record FluidIngredient(Id fluid, int amount, boolean consume) {
    }

    record FluidResult(Id fluid, int amount) {
    }

    /** 素材を枠に割り当てる。{@link #match(List)} に、液体が足りるかを加えたもの。 */
    int[] match(MachineSlots slots) {
        for (FluidIngredient ingredient : fluidIngredients) {
            if (slots.source(ingredient) == null) {
                return null;
            }
        }
        return match(slots.inputs());
    }

    /**
     * 素材を枠に割り当てる。素材 1 つは枠 1 つから取り、1 つの枠を 2 つの素材には割り当てない。
     *
     * @return 素材の順に並べた、枠の番号。当てはまらなければ null
     */
    int[] match(List<CrossItemStack> slots) {
        int[] owners = new int[slots.size()];
        Arrays.fill(owners, -1);
        for (int ingredient = 0; ingredient < ingredients.size(); ingredient++) {
            if (!assign(ingredient, slots, owners, new boolean[owners.length])) {
                return null;
            }
        }
        int[] used = new int[ingredients.size()];
        for (int slot = 0; slot < owners.length; slot++) {
            if (owners[slot] >= 0) {
                used[owners[slot]] = slot;
            }
        }
        return used;
    }

    /** 空いた枠が無ければ、先に割り当てた素材を別の枠に移せるかを調べる。 */
    private boolean assign(int ingredient, List<CrossItemStack> slots, int[] owners, boolean[] tried) {
        for (int slot = 0; slot < owners.length; slot++) {
            CrossItemStack stack = slots.get(slot);
            if (tried[slot] || stack.count() < ingredients.get(ingredient).count() || !ingredients.get(ingredient).accepts().test(stack)) {
                continue;
            }
            tried[slot] = true;
            if (owners[slot] < 0 || assign(owners[slot], slots, owners, tried)) {
                owners[slot] = ingredient;
                return true;
            }
        }
        return false;
    }
}
