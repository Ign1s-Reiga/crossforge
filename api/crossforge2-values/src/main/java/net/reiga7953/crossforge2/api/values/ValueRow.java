package net.reiga7953.crossforge2.api.values;

import net.reiga7953.crossforge2.api.Id;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 値の表の 1 行。
 *
 * @param name   行の名前。JSON の初めの候補で、{@code cf:} のまま。どの版でも同じなので、保存に使える
 * @param values 宣言した名前のすべてと、その値
 */
public record ValueRow(Id name, Map<String, Integer> values) {
    public ValueRow {
        values = Collections.unmodifiableMap(new LinkedHashMap<>(values));
    }
}
