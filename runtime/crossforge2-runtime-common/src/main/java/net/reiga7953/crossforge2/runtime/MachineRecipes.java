package net.reiga7953.crossforge2.runtime;

import net.reiga7953.crossforge2.api.Id;
import net.reiga7953.crossforge2.api.item.CrossItemStack;
import net.reiga7953.crossforge2.api.recipe.RecipeKind;
import net.reiga7953.crossforge2.api.recipe.RecipeKindDef;
import net.reiga7953.crossforge2.api.values.ValueRow;
import net.reiga7953.crossforge2.api.values.ValueTable;
import net.reiga7953.crossforge2.api.world.CrossWorld;
import net.reiga7953.crossforge2.runtime.Recipe.Ingredient;
import net.reiga7953.crossforge2.runtime.Recipe.Result;
import net.reiga7953.crossforge2.spi.RecipeBackend;
import net.reiga7953.crossforge2.spi.RecipeBackend.Smelting;
import net.reiga7953.crossforge2.spi.RecipeFile;
import net.reiga7953.crossforge2.spi.StackBackend;

import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Random;
import java.util.function.Supplier;

/** すべての MOD の、機械のレシピの種類と値の表の登録と、いま使えるその中身。 */
final class MachineRecipes {
    private final RecipeBackend backend;
    private final StackBackend stacks;
    private final FluidTable fluids;
    /** 読み込むたびに作り直す。同じ誤りが残っていれば、/reload のたびに知らせるため。 */
    private final Supplier<RuntimeWarnings> warnings;
    private final Map<Id, RecipeKindDef> kinds = new HashMap<>();
    /** 値の表の、行に書いてよい値の名前。 */
    private final Map<Id, List<String>> tables = new HashMap<>();
    /** 確率の抽選。サーバーのメインスレッドだけが使う。 */
    final Random random = new Random();
    final RecipeKind smelting = new SimpleRecipeKind(Id.of("minecraft", "smelting"), this, this::smelting);
    /** ワールドを開く処理は、サーバーとは別のスレッドで読み込むことがある。 */
    private volatile RecipeTable table = RecipeTable.EMPTY;

    MachineRecipes(RecipeBackend backend, StackBackend stacks, FluidTable fluids, Supplier<RuntimeWarnings> warnings) {
        this.backend = backend;
        this.stacks = stacks;
        this.fluids = fluids;
        this.warnings = warnings;
    }

    RecipeKind register(Id id, RecipeKindDef def) {
        kinds.put(id, def);
        return new SimpleRecipeKind(id, this, (owner, slots) -> table.find(id, slots));
    }

    ValueTable registerTable(Id id, List<String> names) {
        SimpleValueTable.check(names);
        tables.put(id, names);
        return new SimpleValueTable(id, () -> table.values(id));
    }

    Optional<ValueRow> row(Id values, Id id, boolean living) {
        SimpleValueTable.Rows rows = table.values(values);
        return Optional.ofNullable((living ? rows.living() : rows.items()).get(id));
    }

    /** 全部を読み終えてから替える。途中で失敗したら、前のレシピを使い続ける。 */
    void reload(List<RecipeFile> files) {
        table = new RecipeTable.Reader(kinds, tables, backend, stacks, fluids).read(files, warnings.get());
    }

    /** 読み込むたびに別の実体になる。 */
    RecipeTable table() {
        return table;
    }

    int burnTime(CrossItemStack stack) {
        return stack.isEmpty() ? 0 : Math.max(0, backend.burnTime(stack));
    }

    /** 重なっている分を、まとめて焼いた結果。 */
    Optional<CrossItemStack> smeltingResult(CrossWorld world, CrossItemStack stack) {
        if (stack.isEmpty() || world.isClient()) {
            return Optional.empty();
        }
        return backend.smelting(world, stack).map(Smelting::result)
                .filter(result -> !result.isEmpty() && (long) result.count() * stack.count() <= stacks.maxStackSize(result))
                .map(result -> stacks.copy(result, result.count() * stack.count()));
    }

    /** @return 当てはまる最初の枠のもの。無ければ null */
    private Recipe smelting(BlockEntityInstance owner, MachineSlots slots) {
        for (CrossItemStack input : slots.inputs()) {
            Optional<Smelting> found = input.isEmpty() ? Optional.empty() : backend.smelting(owner.host.world(), input);
            if (found.isPresent() && !found.get().result().isEmpty()) {
                return new Recipe(found.get().id(), Math.max(1, found.get().duration()), Collections.emptyMap(),
                        List.of(new Ingredient(stack -> stacks.sameItemAndData(stack, input), 1)), List.of(new Result(found.get().result(), 1)),
                        List.of(), List.of());
            }
        }
        return null;
    }
}
