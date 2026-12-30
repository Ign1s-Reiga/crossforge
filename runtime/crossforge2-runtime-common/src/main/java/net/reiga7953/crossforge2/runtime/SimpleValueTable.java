package net.reiga7953.crossforge2.runtime;

import net.reiga7953.crossforge2.api.Id;
import net.reiga7953.crossforge2.api.values.ValueRow;
import net.reiga7953.crossforge2.api.values.ValueTable;
import net.reiga7953.crossforge2.api.world.CrossWorld;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Supplier;

/**
 * 登録した値の表。中身は {@link RecipeTable} にあり、読み込むたびに替わる。
 *
 * @param rows いまの中身
 */
record SimpleValueTable(Id id, Supplier<Rows> rows) implements ValueTable {
    static final Rows EMPTY = new Rows(Map.of(), Map.of());

    /** @param items アイテムの ID ごとの行 */
    record Rows(Map<Id, ValueRow> items, Map<Id, ValueRow> living) {
    }

    /** @param names 行に書いてよい値の名前 */
    static void check(List<String> names) {
        if (names.isEmpty() || names.stream().distinct().count() < names.size() || !names.stream().allMatch(name -> name.matches("[a-z0-9_]+"))) {
            throw new IllegalArgumentException("値の名前は、小文字、数字、アンダースコアの、違うものを 1 つ以上渡します: " + names);
        }
    }

    @Override
    public Optional<ValueRow> item(CrossWorld world, Id item) {
        return world.isClient() ? Optional.empty() : Optional.ofNullable(rows.get().items().get(item));
    }

    @Override
    public Optional<ValueRow> living(CrossWorld world, Id type) {
        return world.isClient() ? Optional.empty() : Optional.ofNullable(rows.get().living().get(type));
    }
}
