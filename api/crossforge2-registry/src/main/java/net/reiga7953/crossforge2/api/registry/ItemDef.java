package net.reiga7953.crossforge2.api.registry;

import net.reiga7953.crossforge2.api.Requires;
import net.reiga7953.crossforge2.api.event.ItemUseHandler;

import java.util.Objects;

/**
 * アイテムの定義。値を積んでから Registrar に渡す。登録したあとで変えても、登録済みのアイテムには影響しない。
 */
public final class ItemDef {
    private int maxStackSize = 64;
    private int durability = 0;
    private CreativeTab creativeTab = CreativeTab.INGREDIENTS;
    private ItemUseHandler useHandler;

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
        copy.creativeTab = creativeTab;
        copy.useHandler = useHandler;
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

    /** 並べるクリエイティブタブ。指定しなければ MISC。 */
    public ItemDef creativeTab(CreativeTab tab) {
        this.creativeTab = Objects.requireNonNull(tab, "tab");
        return this;
    }

    /** 右クリックで使ったときの挙動。 */
    @Requires("item.use")
    public ItemDef onUse(ItemUseHandler handler) {
        this.useHandler = Objects.requireNonNull(handler, "handler");
        return this;
    }

    public int maxStackSize() {
        return maxStackSize;
    }

    /** 0 は耐久値なし。 */
    public int durability() {
        return durability;
    }

    public CreativeTab creativeTab() {
        return creativeTab;
    }

    /** 未設定なら null。 */
    public ItemUseHandler useHandler() {
        return useHandler;
    }
}
