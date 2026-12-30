package net.reiga7953.crossforge2.api.registry;

import net.reiga7953.crossforge2.api.Requires;
import net.reiga7953.crossforge2.api.event.ItemUseHandler;
import net.reiga7953.crossforge2.api.item.CrossItemStack;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.regex.Pattern;

/**
 * アイテムの定義。値を積んでから Registrar に渡す。登録したあとで変えても、登録済みのアイテムには影響しない。
 */
public final class ItemDef {
    private static final Pattern TAG = Pattern.compile("cf:[a-z0-9_]+(/[a-z0-9_]+)*");

    private int maxStackSize = 64;
    private int durability = 0;
    private boolean damagedByCrafting;
    private CreativeTab creativeTab = CreativeTab.INGREDIENTS;
    private ItemUseHandler useHandler;
    private Function<CrossItemStack, List<Integer>> colors;
    private final List<String> tags = new ArrayList<>();
    private final Map<String, Function<CrossItemStack, List<Object>>> tooltips = new LinkedHashMap<>();

    private ItemDef() {
    }

    public static ItemDef create() {
        return new ItemDef();
    }

    /** 同じ内容の、別の定義。共通の設定から複数のアイテムを作るときに使う。 */
    public ItemDef copy() {
        ItemDef copy = new ItemDef();
        copy.maxStackSize = maxStackSize;
        copy.durability = durability;
        copy.damagedByCrafting = damagedByCrafting;
        copy.creativeTab = creativeTab;
        copy.useHandler = useHandler;
        copy.colors = colors;
        copy.tags.addAll(tags);
        copy.tooltips.putAll(tooltips);
        return copy;
    }

    /** 1 つの枠に重ねられる数。1 から 64。指定しなければ 64。 */
    public ItemDef maxStackSize(int n) {
        if (n < 1 || n > 64) {
            throw new IllegalArgumentException("スタック数は 1 から 64 の範囲で指定します: " + n);
        }
        if (durability > 0 && n != 1) {
            throw new IllegalArgumentException("耐久値を持つアイテムのスタック数は 1 に限られます: " + n);
        }
        this.maxStackSize = n;
        return this;
    }

    /** 耐久値を持たせる。指定するとスタック数は 1 になる。 */
    @Requires("item.durability")
    public ItemDef durability(int maxDamage) {
        if (maxDamage < 1) {
            throw new IllegalArgumentException("耐久値は 1 以上で指定します: " + maxDamage);
        }
        this.durability = maxDamage;
        this.maxStackSize = 1;
        return this;
    }

    /**
     * クラフトの素材にしたときに、消えずに耐久が 1 減って残る。最後の 1 回で無くなるので、使える回数は耐久値と同じ。
     * {@link #durability} を先に指定する。
     *
     * <p>クラフトで 2 つを合わせて直すことはできなくなる。合わせた 2 つも手元に残り、増えてしまうため。
     */
    @Requires("item.damaged-by-crafting")
    public ItemDef damagedByCrafting() {
        if (durability == 0) {
            throw new IllegalStateException("damagedByCrafting は、durability を指定したあとで使います");
        }
        this.damagedByCrafting = true;
        return this;
    }

    /** 並べるクリエイティブタブ。指定しなければ MISC。 */
    public ItemDef creativeTab(CreativeTab tab) {
        this.creativeTab = Objects.requireNonNull(tab, "tab");
        return this;
    }

    /**
     * 素材の総称を付ける。ほかの MOD のレシピで、同じ総称の素材として使えるようになる。名前は、レシピの素材と同じ {@code cf:} の形で書く。
     * 例: {@code tags("cf:ingots/tin")}。何度呼んでもよく、足した分がすべて付く。
     *
     * <p>対応表に無い材料の名前も使える。使えない名前だと、登録で例外になる。
     */
    @Requires("registry.tag")
    public ItemDef tags(String... tags) {
        addTags(this.tags, tags);
        return this;
    }

    static void addTags(List<String> to, String... tags) {
        for (String tag : tags) {
            if (tag == null || !TAG.matcher(tag).matches()) {
                throw new IllegalArgumentException("総称は \"cf:ingots/tin\" の形で書きます: " + tag);
            }
            if (!to.contains(tag)) {
                to.add(tag);
            }
        }
    }

    /** 右クリックで使ったときの挙動。 */
    @Requires("item.use")
    public ItemDef onUse(ItemUseHandler handler) {
        this.useHandler = Objects.requireNonNull(handler, "handler");
        return this;
    }

    /**
     * 名前の下に出る説明を 1 行足す。呼んだ順に並ぶ。同じキーは 2 回使えない。
     *
     * <p>{@code args} はクライアントで、説明を出している間は何度も呼ばれる。読んでよいのは渡されたスタックだけで、値を変えてはいけない。
     *
     * @param key  翻訳キー
     * @param args 翻訳の {@code %s} に入れる値を返す。文字列か整数。null を返すと、その行を出さない
     */
    @Requires("item.tooltip")
    public ItemDef tooltip(String key, Function<CrossItemStack, List<Object>> args) {
        if (tooltips.containsKey(Objects.requireNonNull(key, "key"))) {
            throw new IllegalArgumentException("説明の翻訳キーが重なっています: " + key);
        }
        tooltips.put(key, Objects.requireNonNull(args, "args"));
        return this;
    }

    /**
     * 見た目の色。モデルに {@code layers} で書いた絵に、下の層から順に、返した色を掛ける。返す数が足りない層は、元の絵のまま。
     *
     * <p>クライアント側で、描画のたびにも呼ばれる。読んでよいのは、渡されたスタックの {@code DataKey} の値だけで、値を変えてはいけない。
     *
     * @param colors 色を {@code 0xRRGGBB} で、層の順に返す
     */
    @Requires("item.colors")
    public ItemDef colors(Function<CrossItemStack, List<Integer>> colors) {
        this.colors = Objects.requireNonNull(colors, "colors");
        return this;
    }

    public int maxStackSize() {
        return maxStackSize;
    }

    /** 0 は耐久値なし。 */
    public int durability() {
        return durability;
    }

    /** {@link #damagedByCrafting()} を指定したか。 */
    public boolean isDamagedByCrafting() {
        return damagedByCrafting;
    }

    /** 付けた総称。{@code "cf:"} で始まる、書いたままの名前。 */
    public List<String> tags() {
        return List.copyOf(tags);
    }

    /** 説明の翻訳キーと、値を返す関数。並べる順。 */
    public Map<String, Function<CrossItemStack, List<Object>>> tooltips() {
        return Collections.unmodifiableMap(new LinkedHashMap<>(tooltips));
    }

    public CreativeTab creativeTab() {
        return creativeTab;
    }

    /** 未設定なら null。 */
    public Function<CrossItemStack, List<Integer>> colors() {
        return colors;
    }

    /** 未設定なら null。 */
    public ItemUseHandler useHandler() {
        return useHandler;
    }
}
