package net.reiga7953.crossforge2.runtime;

import net.reiga7953.crossforge2.api.Id;
import net.reiga7953.crossforge2.api.item.CrossItemStack;
import net.reiga7953.crossforge2.api.recipe.MachineRecipe;
import net.reiga7953.crossforge2.runtime.Recipe.Result;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** 1 つのブロックエンティティで見つかったレシピ。 */
final class SimpleMachineRecipe implements MachineRecipe {
    private final Id kind;
    private final Recipe recipe;
    private final BlockEntityInstance owner;
    private final MachineSlots slots;
    private final Random random;

    SimpleMachineRecipe(Id kind, Recipe recipe, BlockEntityInstance owner, MachineSlots slots, Random random) {
        this.kind = kind;
        this.recipe = recipe;
        this.owner = owner;
        this.slots = slots;
        this.random = random;
    }

    @Override
    public Id id() {
        return recipe.id();
    }

    @Override
    public int duration() {
        return recipe.duration();
    }

    @Override
    public int integer(String name) {
        Integer value = recipe.integers().get(name);
        if (value == null) {
            throw new CrossForgeException("CF2204", "レシピの種類 " + kind + " に無い項目 '" + name + "' を使いました",
                    "RecipeKindDef.integer で宣言します。バニラのかまどのレシピには、項目がありません");
        }
        return value;
    }

    @Override
    public boolean fits() {
        List<CrossItemStack> results = new ArrayList<>();
        recipe.results().forEach(result -> results.add(result.stack()));
        Object[] before = slots.contents();
        try {
            return slots.put(results) && slots.fill(recipe.fluidResults());
        } finally {
            slots.restore(before);
        }
    }

    @Override
    public boolean finish() {
        // 見つけたあとに、MOD が中身を変えているかもしれない
        int[] used = owner.isUsable() ? recipe.match(slots) : null;
        if (used == null || !fits()) {
            return false;
        }
        List<CrossItemStack> made = new ArrayList<>();
        for (Result result : recipe.results()) {
            if (result.chance() >= 1 || random.nextDouble() < result.chance()) {
                made.add(result.stack());
            }
        }
        Object[] before = slots.contents();
        boolean done = false;
        try {
            for (int i = 0; i < used.length; i++) {
                slots.take(used[i], recipe.ingredients().get(i).count());
            }
            slots.drain(recipe.fluidIngredients());
            done = slots.put(made) && slots.fill(recipe.fluidResults());
        } finally {
            if (!done) {
                slots.restore(before);
            }
        }
        if (done) {
            owner.host.markChanged();
        }
        return done;
    }
}
