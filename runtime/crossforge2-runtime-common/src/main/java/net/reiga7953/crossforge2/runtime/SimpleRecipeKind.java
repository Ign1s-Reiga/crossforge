package net.reiga7953.crossforge2.runtime;

import net.reiga7953.crossforge2.api.Id;
import net.reiga7953.crossforge2.api.blockentity.CacheKey;
import net.reiga7953.crossforge2.api.blockentity.CrossBlockEntity;
import net.reiga7953.crossforge2.api.recipe.MachineIo;
import net.reiga7953.crossforge2.api.recipe.MachineRecipe;
import net.reiga7953.crossforge2.api.recipe.RecipeKind;

import java.util.Optional;
import java.util.function.BiFunction;

/** レシピを探す入口。前回の答えをブロックエンティティごとに覚え、中身が変わるまで探し直さない。 */
final class SimpleRecipeKind implements RecipeKind {
    /** 前回の答えと、それを決めたもの。contents は {@link MachineSlots#contents} のもの。 */
    private static final class Memo {
        RecipeTable table;
        MachineIo io;
        Object[] contents;
        Recipe found;

        boolean isFor(RecipeTable table, MachineIo io, Object[] contents) {
            if (this.table != table || this.io != io) {
                return false;
            }
            for (int i = 0; i < contents.length; i++) {
                if (this.contents[i] != contents[i]) {
                    return false;
                }
            }
            return true;
        }
    }

    private final Id id;
    private final MachineRecipes recipes;
    private final BiFunction<BlockEntityInstance, MachineSlots, Recipe> search;
    private final CacheKey<Memo> last = CacheKey.of(Memo::new);

    /** @param search ブロックエンティティと、その枠とタンクの中身から探す。無ければ null を返す */
    SimpleRecipeKind(Id id, MachineRecipes recipes, BiFunction<BlockEntityInstance, MachineSlots, Recipe> search) {
        this.id = id;
        this.recipes = recipes;
        this.search = search;
    }

    @Override
    public Id id() {
        return id;
    }

    @Override
    public Optional<MachineRecipe> find(CrossBlockEntity be, MachineIo io) {
        SimpleBlockEntity window = (SimpleBlockEntity) EventScope.unwrap(be);
        BlockEntityInstance owner = window.owner("RecipeKind.find");
        MachineSlots slots = new MachineSlots(owner, io);
        if (!owner.isUsable()) {
            return Optional.empty();
        }
        Memo memo = owner.cache(last);
        RecipeTable table = recipes.table();
        Object[] contents = slots.contents();
        if (!memo.isFor(table, io, contents)) {
            memo.found = search.apply(owner, slots);
            memo.table = table;
            memo.io = io;
            memo.contents = contents;
        }
        return memo.found == null ? Optional.empty()
                : Optional.of(window.bind(MachineRecipe.class, new SimpleMachineRecipe(id, memo.found, owner, slots, recipes.random)));
    }

    @Override
    public String toString() {
        return id.toString();
    }
}
