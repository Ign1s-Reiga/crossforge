# 8. backend SPI

> **実装の状況**
>
> - `CrossForgeBackend` が持つのは `target`、`spiLevel`、`physicalSide`、`isDevelopment`、`warn`、`startupFailure`、`registry`、`stacks`、`network`、`attachments`、`blockEntities`、`screens`、`recipes`。下のコード例のうち `capabilities`、`worlds`、`side`、`diagnostics`、`service`、`freeze` は無い。
> - SPI の版は 5。版 5 では、[26 章](26-machines-api.md) の `BlockEntityBackend` と `ScreenBackend`、在庫を扱うための `StackBackend` のメソッドを足した。どちらの backend も既定では空で、提供しないターゲットでモジュールを取得すると CF2004 になる。いまの 4 ターゲットはどちらも提供する。隣のエネルギーの口を返す `BlockEntityHost.energyPort` と、機械のレシピのための `RecipeBackend` を返す `recipes` も、既定では空を返す。既定のメソッドだけを足したので、SPI の版は 5 のままにした。API 1.1 の `NetworkBackend` と `AttachmentBackend` を足した（版 3）。版 4 では、`NetworkBackend.sendToServer` も、送れないときに false を返すようにした。シングルプレイではサーバーとクライアントが同じプロセスにあり、物理的な側では送る側を見分けられないので、backend が送る側のメインスレッドかどうかを確かめる。`AttachmentBackend` を提供しないターゲットは、`attachments` を空のままにする。1.0.0 の SPI（版 2）とは別物として、版を分けている。
> - `StackBackend` には、ゲームに登録済みのアイテムの上限を返す `maxStackSize(Id)` もある。レシピの結果を起動時に調べるため（CF2104）に、1.0.0 で足した。26.2 のアイテムの上限は、サーバーがデータパックを読み込むまで決まらない。ランタイムは、上限を読めるようになった時点（1.12.2 は postInit、1.21.1 は `FMLCommonSetupEvent`、26.2 は `ServerAboutToStartEvent`）で `CrossForgeRuntime.checkRecipeResults()` を呼ぶ。
> - `CrossItem` は、スタックを作る `stack` を持つ。backend は、登録したときに `CrossForgeRuntime.registeredItem` の結果をハンドルへ入れる。
> - Capability の問い合わせと凍結は、ターゲットに依存しないので `crossforge-runtime-common` に移した。
> - 1.12.2 の `CrossItemStack.damage` は、残り 0 になった時点で壊す処理を足している。`ItemStack#damageItem` だけだと、現代版より 1 回多く使えてしまう。
> - 1.21.1 の `CrossItemStack.damage` は、0 を渡されたら何もしない。`ItemStack#hurtAndBreak` は 0 でも上限に達しているかを調べ、使い切ったアイテムを壊すため。
> - neoforge-1.21.1 の backend は、SPI を変えずに 26.2 の backend を写して作った。写す先は 26.2 と同じで、右クリックの戻り値（`InteractionResultHolder` と `ItemInteractionResult`）と名前（`ResourceLocation`）が違う。
> - 1.21.1 と 26.2 のブロックのドロップと採掘道具はデータパックで決まる。ランタイムが `BlockDef` からルートテーブルと `mineable` タグを組み立て、メモリ上のデータパックとして渡す。優先順位は MOD やデータパックより低いので、上書きできる。
> - 1.12.2 の爆発耐性は、設定値の 0.6 倍が使われる。`BlockDef` の値と同じ強さになるように換算している。
> - CF2203（ラッパーの保持の警告）は `crossforge-runtime-common` の `EventScope` が、ラッパーを動的プロキシで包んで調べる。backend はイベントを `CrossForgeRuntime.useItem` と `useBlock` に渡すだけでよい。

SPI は「API の各 interface の実体を作る工場」と「プラットフォームのイベントを API のイベントへ変換する橋」の2種類の契約からなる。

```java
package net.reiga7953.crossforge.spi;

public interface CrossForgeBackend {
    int SPI_LEVEL = 2;

    Target target();
    int spiLevel();                       // ランタイムが実装した SPI の版
    CapabilityTable capabilities();       // 13章の表の実体

    RegistryBackend registry();
    StackBackend stacks();
    WorldBackend worlds();
    SideBackend side();
    DiagnosticsSink diagnostics();

    /** ターゲット固有サービスの解決(14章)。 */
    <S> Optional<S> service(String modId, Class<S> type);
}

public interface RegistryBackend {
    /** 定義を受け取り、適切な時期にプラットフォームへ登録する。 */
    Handle<CrossItem> registerItem(Id id, ItemDef def);
    Handle<CrossBlock> registerBlock(Id id, BlockDef def);
    Handle<CrossSound> registerSound(Id id);
    <T> DataKey<T> registerDataKey(Id id, DataType<T> type, T defaultValue);
    /** これ以降の登録は CF2101 で拒否する。 */
    void freeze();
}

public interface StackBackend {
    /** プラットフォームの ItemStack を包む。引数は Object で受け、backend 内で型を確定する。 */
    CrossItemStack wrap(Object nativeStack);
    Object unwrap(CrossItemStack stack);
    /** ゲームに登録済みのアイテムを 1 つの枠に重ねられる数。無ければ 0。 */
    int maxStackSize(Id item);
}
```

各 backend が写す先は次のとおり。

| SPI 操作 | forge-1.12.2 | neoforge-26.2 |
| --- | --- | --- |
| `registerItem` | `RegistryEvent.Register<Item>` で `Item` の汎用サブクラスを登録 | `DeferredRegister` 経由で `Item` の汎用サブクラスを登録 |
| `ItemDef.onUse` | サブクラスの `onItemRightClick` から委譲 | サブクラスの `use` から委譲 |
| `registerDataKey` | キー名を記録するだけ | Data Component 型を登録 |
| `CrossItemStack.damage` | `ItemStack#damageItem` | `ItemStack#hurtAndBreak` |
| `CrossWorld.isClient` | `World#isRemote` | `Level#isClientSide` |
| `registerSound` | `RegistryEvent.Register<SoundEvent>` | サウンドイベントのレジストリへ登録 |
| モデル登録 | `ModelRegistryEvent` で `ModelLoader.setCustomModelResourceLocation` | 不要。生成済みリソースで完結 |

SPI の規則は4つ。

- **SPI は API より先に壊してよい。** MOD は SPI に依存しないので、SPI の変更はランタイムの再リリースで吸収できる。`spiLevel` の不一致は起動時に CF2001 で止める。
- **`wrap` / `unwrap` 以外でプラットフォーム型を受け渡さない。** `Object` で受けるのは SPI モジュールを Minecraft 非依存に保つため。
- **ラッパーは使い捨て。** `CrossItemStack` はイベント1回の範囲でのみ有効とし、保持を禁止する。保持したラッパーの使用は開発時に CF2203 で警告する。
- **`crossforge-runtime-common` に寄せられるものは寄せる。** イベント配送、ハンドル解決、キー表、診断は Java 8 の共通実装とし、backend は変換だけを持つ。
