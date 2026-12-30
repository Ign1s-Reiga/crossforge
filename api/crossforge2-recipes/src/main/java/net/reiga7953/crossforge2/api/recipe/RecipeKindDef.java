package net.reiga7953.crossforge2.api.recipe;

import net.reiga7953.crossforge2.api.Requires;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

/** 機械のレシピの種類の設定。JSON に書ける素材と完成品の数と、追加の項目を決める。 */
public final class RecipeKindDef {
    private static final Pattern NAME = Pattern.compile("[a-z0-9_]+");
    /** レシピの JSON で、すべての種類が使う項目。 */
    private static final Set<String> RESERVED = Set.of("type", "ingredients", "results", "duration", "fluid_ingredients", "fluid_results");

    private int maxInputs = 1;
    private int maxOutputs = 1;
    private int maxFluidInputs;
    private int maxFluidOutputs;
    /** 値は、最小、最大、既定値の順。 */
    private final Map<String, int[]> integers = new LinkedHashMap<>();

    private RecipeKindDef() {
    }

    public static RecipeKindDef create() {
        return new RecipeKindDef();
    }

    /** 呼び出し側があとから変更しても影響を受けない写し。 */
    public RecipeKindDef copy() {
        RecipeKindDef copy = create().items(maxInputs, maxOutputs);
        copy.maxFluidInputs = maxFluidInputs;
        copy.maxFluidOutputs = maxFluidOutputs;
        copy.integers.putAll(integers);
        return copy;
    }

    /** 素材と完成品の、アイテムの種類の数の上限。指定しなければ 1 つずつ。素材 1 つは、枠 1 つから取る。使わなければ 0。 */
    public RecipeKindDef items(int maxInputs, int maxOutputs) {
        this.maxInputs = check(maxInputs);
        this.maxOutputs = check(maxOutputs);
        return this;
    }

    /**
     * 素材と完成品の、液体の種類の数の上限。指定しなければ使えない。素材 1 つは、タンク 1 つから取る。
     * アイテムも液体も素材が 0 なら、素材の要らないレシピになる。
     */
    @Requires("transfer.fluid")
    public RecipeKindDef fluids(int maxInputs, int maxOutputs) {
        this.maxFluidInputs = check(maxInputs);
        this.maxFluidOutputs = check(maxOutputs);
        return this;
    }

    private static int check(int max) {
        if (max < 0) {
            throw new IllegalArgumentException("素材と完成品の数の上限は 0 以上で指定します: " + max);
        }
        return max;
    }

    /** 整数の項目。使う電気の量など。JSON に無ければ defaultValue になる。 */
    public RecipeKindDef integer(String name, int min, int max, int defaultValue) {
        if (name == null || !NAME.matcher(name).matches() || RESERVED.contains(name) || integers.containsKey(name)) {
            throw new IllegalArgumentException("項目の名前に使えるのは、小文字、数字、アンダースコアで、"
                    + "決まった項目（type や duration など）やほかの項目と重ならないものだけです: " + name);
        }
        if (min > defaultValue || defaultValue > max) {
            throw new IllegalArgumentException("項目 " + name + " の既定値 " + defaultValue + " が、" + min + " から " + max + " の間にありません");
        }
        integers.put(name, new int[] {min, max, defaultValue});
        return this;
    }

    public int maxInputs() {
        return maxInputs;
    }

    public int maxOutputs() {
        return maxOutputs;
    }

    public int maxFluidInputs() {
        return maxFluidInputs;
    }

    public int maxFluidOutputs() {
        return maxFluidOutputs;
    }

    /** {@link #integer} で宣言した名前。 */
    public Set<String> integers() {
        return Collections.unmodifiableSet(integers.keySet());
    }

    /** @param name {@link #integers} にある名前 */
    public int min(String name) {
        return integers.get(name)[0];
    }

    /** @param name {@link #integers} にある名前 */
    public int max(String name) {
        return integers.get(name)[1];
    }

    /** @param name {@link #integers} にある名前 */
    public int defaultValue(String name) {
        return integers.get(name)[2];
    }
}
