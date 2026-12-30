package net.reiga7953.crossforge2.api.registry;

import net.reiga7953.crossforge2.api.Handle;
import net.reiga7953.crossforge2.api.Requires;
import net.reiga7953.crossforge2.api.item.DataKey;
import net.reiga7953.crossforge2.api.item.DataType;
import net.reiga7953.crossforge2.api.world.CrossSound;

/**
 * 登録の入口。{@code ctx.module(Registrar.class)} で取得する。
 * パスだけを渡し、名前空間は MOD ID になる。パスに使えるのは小文字、数字、アンダースコアと、区切りの {@code /} だけ。
 * 使えない名前、同じ名前の 2 回目の登録、初期化が終わったあとの登録は例外になる。
 */
public interface Registrar {
    /** アイテムを登録する。 */
    @Requires("registry.item")
    Handle<CrossItem> item(String path, ItemDef def);

    /**
     * バニラのアイテム。何も登録しない。例: {@code vanillaItem("cf:birch_planks")}
     * 使えるのは、対応表（{@code items.toml}）にあり、このターゲットにもあるもの。ほかの名前は CF2107 で止まるので、起動時に取得しておく。
     * 一部のターゲットに無いのは、{@code cf:copper_ingot}（1.17 から）のように、表に {@code unsupported} と書いてあるもの。
     */
    @Requires("item.create")
    Handle<CrossItem> vanillaItem(String cfId);

    /** ブロックと、それを置くための同じ ID のアイテムを登録する。{@link BlockDef#withoutItem} なら、ブロックだけを登録する。 */
    @Requires("registry.block.simple")
    Handle<CrossBlock> block(String path, BlockDef def);

    /**
     * バニラのブロック。何も登録しない。例: {@code vanillaBlock("cf:stone_bricks")}
     * 使えるのは、対応表（{@code blocks.toml}）にあり、どのターゲットにもあるもの。ほかの名前は、起動時に CF2107 で止まる。
     */
    @Requires("registry.vanilla-block")
    Handle<CrossBlock> vanillaBlock(String cfId);

    /** 音声を登録する。鳴らす内容は中立リソースの sounds/ に書く。 */
    @Requires("registry.sound")
    Handle<CrossSound> sound(String path);

    /** ItemStack に保存するデータのキーを登録する。 */
    <T> DataKey<T> dataKey(String path, DataType<T> type, T defaultValue);
}
