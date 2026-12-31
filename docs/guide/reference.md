# リファレンス

API 2.0（ベータ版）で書ける内容の一覧です。API 1 から変わったところは [migration.md](migration.md) にあります。Java の型の詳しい説明は、配布物の `docs/api/index.html`（Javadoc）にあります。

## crossforge.toml

| 項目 | 内容 |
| --- | --- |
| `mod.id` | MOD ID。小文字で始まる、小文字、数字、アンダースコア。2 文字以上。`cf`、`crossforge`、`crossforge2`、`minecraft`、`mcp`、`fml`、`forge`、`neoforge` は使えない |
| `mod.name` | 表示名 |
| `mod.version` | MOD の版 |
| `mod.entrypoint` | `ModInitializer` を実装したクラス。パッケージを含めて書く |
| `mod.license` | MOD のライセンス |
| `mod.exports` | ほかの MOD に使わせるパッケージの一覧。省略できる。下の「[ほかの MOD を前提にする](#ほかの-mod-を前提にする)」を見る |
| `crossforge.api` | 使う API の版。`"2.0"`。API 1（`"1.0"`、`"1.1"`）の MOD は CrossForge 1.x でビルドする |
| `crossforge.modules` | 使う API モジュール。`core`、`item-data`、`events`、`registry`、`networking`、`modern`、`block-entity`、`fluids`、`screens`、`recipes`、`structures`、`entities`、`mobs`、`gear`、`projectiles`、`equipment`、`enchantments`、`loot`、`world-data`、`values` |
| `targets."forge-1.12.2"` | `forge` に Forge の版を書く。例: `14.23.5.2860` |
| `targets."forge-1.13.2"` | `forge` に Forge の版を書く。例: `25.0.223` |
| `targets."forge-1.14.2"` | `forge` に Forge の版を書く。例: `26.0.63` |
| `targets."forge-1.14.3"` | `forge` に Forge の版を書く。例: `27.0.60` |
| `targets."forge-1.14.4"` | `forge` に Forge の版を書く。例: `28.2.30` |
| `targets."forge-1.15"` | `forge` に Forge の版を書く。例: `29.0.4` |
| `targets."forge-1.15.1"` | `forge` に Forge の版を書く。例: `30.0.51` |
| `targets."forge-1.15.2"` | `forge` に Forge の版を書く。例: `31.2.62` |
| `targets."forge-1.16.1"` | `forge` に Forge の版を書く。例: `32.0.108` |
| `targets."forge-1.16.2"` | `forge` に Forge の版を書く。例: `33.0.61` |
| `targets."forge-1.16.3"` | `forge` に Forge の版を書く。例: `34.1.42` |
| `targets."forge-1.16.4"` | `forge` に Forge の版を書く。例: `35.1.37` |
| `targets."forge-1.16.5"` | `forge` に Forge の版を書く。例: `36.2.42` |
| `targets."forge-1.17.1"` | `forge` に Forge の版を書く。例: `37.1.1` |
| `targets."forge-1.18"` | `forge` に Forge の版を書く。例: `38.0.17` |
| `targets."forge-1.18.1"` | `forge` に Forge の版を書く。例: `39.1.2` |
| `targets."forge-1.18.2"` | `forge` に Forge の版を書く。例: `40.3.12` |
| `targets."forge-1.19"` | `forge` に Forge の版を書く。例: `41.1.0` |
| `targets."forge-1.19.1"` | `forge` に Forge の版を書く。例: `42.0.9` |
| `targets."forge-1.19.2"` | `forge` に Forge の版を書く。例: `43.5.2` |
| `targets."forge-1.19.3"` | `forge` に Forge の版を書く。例: `44.1.23` |
| `targets."forge-1.19.4"` | `forge` に Forge の版を書く。例: `45.4.5` |
| `targets."forge-1.20"` | `forge` に Forge の版を書く。例: `46.0.14` |
| `targets."forge-1.20.1"` | `forge` に Forge の版を書く。例: `47.4.32` |
| `targets."forge-1.20.2"` | `forge` に Forge の版を書く。例: `48.1.0` |
| `targets."forge-1.20.3"` | `forge` に Forge の版を書く。例: `49.0.2` |
| `targets."forge-1.20.4"` | `forge` に Forge の版を書く。例: `49.2.13` |
| `targets."forge-1.20.6"` | `forge` に Forge の版を書く。例: `50.2.17` |
| `targets."forge-1.21"` | `forge` に Forge の版を書く。例: `51.0.33` |
| `targets."forge-1.21.1"` | `forge` に Forge の版を書く。例: `52.1.22` |
| `targets."forge-1.21.3"` | `forge` に Forge の版を書く。例: `53.1.16` |
| `targets."forge-1.21.4"` | `forge` に Forge の版を書く。例: `54.1.22` |
| `targets."forge-1.21.5"` | `forge` に Forge の版を書く。例: `55.1.18` |
| `targets."forge-1.21.6"` | `forge` に Forge の版を書く。例: `56.0.9` |
| `targets."forge-1.21.7"` | `forge` に Forge の版を書く。例: `57.0.3` |
| `targets."forge-1.21.8"` | `forge` に Forge の版を書く。例: `58.1.26` |
| `targets."forge-1.21.9"` | `forge` に Forge の版を書く。例: `59.0.5` |
| `targets."forge-1.21.10"` | `forge` に Forge の版を書く。例: `60.1.18` |
| `targets."forge-1.21.11"` | `forge` に Forge の版を書く。例: `61.2.6` |
| `targets."forge-26.1"` | `forge` に Forge の版を書く。例: `62.0.9` |
| `targets."forge-26.1.1"` | `forge` に Forge の版を書く。例: `63.0.2` |
| `targets."forge-26.1.2"` | `forge` に Forge の版を書く。例: `64.1.8` |
| `targets."forge-26.2"` | `forge` に Forge の版を書く。例: `65.1.10` |
| `targets."forge-26.3"` | `forge` に Forge の版を書く。例: `66.1.13` |
| `targets."forge-26.4"` | `forge` に Forge の版を書く。例: `67.0.8` |
| `targets."forge-26.4.1"` | `forge` に Forge の版を書く。例: `68.0.2` |
| `targets."neoforge-1.20.1"` | `neoforge` に NeoForge の版を書く。例: `47.1.106` |
| `targets."neoforge-1.20.2"` | `neoforge` に NeoForge の版を書く。例: `20.2.93` |
| `targets."neoforge-1.20.3"` | `neoforge` に NeoForge の版を書く。例: `20.3.8-beta`（beta しか無い） |
| `targets."neoforge-1.20.4"` | `neoforge` に NeoForge の版を書く。例: `20.4.253` |
| `targets."neoforge-1.20.5"` | `neoforge` に NeoForge の版を書く。例: `20.5.21-beta`（beta しか無い） |
| `targets."neoforge-1.20.6"` | `neoforge` に NeoForge の版を書く。例: `20.6.144` |
| `targets."neoforge-1.21"` | `neoforge` に NeoForge の版を書く。例: `21.0.167` |
| `targets."neoforge-1.21.1"` | `neoforge` に NeoForge の版を書く。例: `21.1.268` |
| `targets."neoforge-1.21.2"` | `neoforge` に NeoForge の版を書く。例: `21.2.1-beta`（この版の NeoForge は beta だけ） |
| `targets."neoforge-1.21.3"` | `neoforge` に NeoForge の版を書く。例: `21.3.100` |
| `targets."neoforge-1.21.4"` | `neoforge` に NeoForge の版を書く。例: `21.4.161` |
| `targets."neoforge-1.21.5"` | `neoforge` に NeoForge の版を書く。例: `21.5.101` |
| `targets."neoforge-1.21.6"` | `neoforge` に NeoForge の版を書く。例: `21.6.20-beta`（この版の NeoForge は beta だけ） |
| `targets."neoforge-1.21.7"` | `neoforge` に NeoForge の版を書く。例: `21.7.25-beta`（この版の NeoForge は beta だけ） |
| `targets."neoforge-1.21.8"` | `neoforge` に NeoForge の版を書く。例: `21.8.57` |
| `targets."neoforge-1.21.9"` | `neoforge` に NeoForge の版を書く。例: `21.9.16-beta`（この版の NeoForge は beta だけ） |
| `targets."neoforge-1.21.10"` | `neoforge` に NeoForge の版を書く。例: `21.10.64` |
| `targets."neoforge-1.21.11"` | `neoforge` に NeoForge の版を書く。例: `21.11.48` |
| `targets."neoforge-26.1"` | `neoforge` に NeoForge の版を書く。例: `26.1.0.19-beta`（beta しか無い） |
| `targets."neoforge-26.1.1"` | `neoforge` に NeoForge の版を書く。例: `26.1.1.15-beta`（beta しか無い） |
| `targets."neoforge-26.1.2"` | `neoforge` に NeoForge の版を書く。例: `26.1.2.130` |
| `targets."neoforge-26.2"` | `neoforge` に NeoForge の版を書く。例: `26.2.0.95` |
| `targets."neoforge-26.3"` | `neoforge` に NeoForge の版を書く。例: `26.3.0.119` |
| `targets."neoforge-26.4"` | `neoforge` に NeoForge の版を書く。例: `26.4.0.34-beta`（beta しか無い） |
| `targets."neoforge-26.4.1"` | `neoforge` に NeoForge の版を書く。例: `26.4.1.5-beta`（beta しか無い） |
| `dependencies.<MOD ID>.project` | 前提にする、CrossForge 製の MOD のフォルダ。この `crossforge.toml` からの相対パス |
| `dependencies.<MOD ID>.version` | 受け入れる版の範囲。例: `"[1.0,2.0)"` |

書いたターゲットの JAR だけを作ります。`crossforge.toml` は UTF-8 で保存します。BOM は付いていても構いません。

### ほかの MOD を前提にする

CrossForge で作った別の MOD のクラスを、共通コードから直接使えます。相手の MOD のフォルダ（ソース）が手元に要ります。

使われる側の MOD は、見せるパッケージを書きます。書いたパッケージの中のパッケージは、含みません。

```toml
[mod]
exports = ["com.example.birds.api"]
```

使う側の MOD は、相手の MOD ID、フォルダ、版の範囲を書きます。

```toml
[dependencies.birds]
project = "../birds"
version = "[1.0,2.0)"
```

- 範囲は `[1.0,2.0)` のように書きます。`[` と `]` はその版を含み、`(` と `)` は含みません。片方を空にすると、制限が無くなります。例: `[1.0,)`
- 先に、相手の MOD を同じターゲットでビルドしておきます。無ければ、CF1008 が、ビルドするコマンドを示して止まります。
- 相手の JAR は、自分の JAR には入りません。遊ぶ人は、両方を `mods` フォルダに入れます。入っていないか、版が範囲の外なら、ゲームの起動時にローダーが知らせて止まります。
- 相手の `onInitialize` が、自分のより先に終わっているとは限りません。相手が登録したものを使う処理は、ゲームが始まってから（ブロックの処理やイベントの中で）呼びます。
- `exports` に無いクラスを使うと、コンパイルが失敗します（CF1501）。`exports` を書いていない MOD も、前提にはできます。
- レシピには、相手のアイテムを `birds:crate` のように、そのままの ID で書けます。
- 相手がさらに前提にしている MOD のクラスを使うなら、それも `dependencies` に書きます。

使われる側になったら、`exports` のクラスは、版の範囲の中で消したり変えたりしないでください。使う側の JAR は作り直されないので、ゲームの途中で `NoSuchMethodError` になります。

## 共通コードの決まり

- Java 17 の文法と標準ライブラリだけを使います。1.16.5 までの Forge のターゲットがあるときは、下の「Java 8 で動くターゲット」も見てください。
- Minecraft、Forge、NeoForge のクラスは使えません。リフレクションで名前を書いても、ビルドで止まります（CF1101）。
- `use.stack()`、`use.player()`、`use.world()` で得たものは、そのイベントの中だけで使えます。フィールドに残さず、必要な値だけを取り出してください。
- `onUse` の処理は、クライアント側とサーバー側の両方で呼ばれます。状態を変えるのは `use.isClientWorld()` が false のときだけにします。
- API のインターフェースのうち、MOD が実装してよいのは `ModInitializer`、`ItemUseHandler`、`BlockUseHandler`、`MessageHandler`、`MessageCodec`、`BlockEntityHandler`、`PortRule`、`SideLevel`、`PlacedHandler`、`PlayerHandler`、`ButtonHandler`、`SampleHandler`、`StockHandler` だけです。ほかは、あとの版でメソッドが増えることがあります。

### Java 8 で動くターゲット

Minecraft 1.17.1 は Java 16 で動きます。JAR には Java 16 向けに変換した共通コードが入り、record も Java のものがそのまま残ります。Java 17 で増えた標準ライブラリのうち、変換で補えないものを使うと CF1503 で止まります。ここから先は、Java 8 の話です。

Minecraft 1.16.5 までは Java 8 で動きます。`crossforge build` は、Java 17 で書いた共通コードを Java 8 向けに変換して、1.16.5 までの Forge の JAR に入れます。record、sealed、switch 式、`List.of` などはそのまま使えます。ほかのターゲットの JAR は変わりません。

次のものは、Java 8 で動かないので、ビルドが行番号を示して止まります。

| 番号 | 内容 | 直し方 |
| --- | --- | --- |
| CF1503 | Java 8 に無く、変換でも補えない標準ライブラリを使った | 同じことをする古い API に替える |
| CF1102 | record に `byte` か `short` の成分があり、`toString` を自分で書いていない | `toString` を書くか、成分を `int` にする |

次のものは、止まりませんが、Java 17 と動きが変わります。

- record の `equals` は、`double` と `float` を `==` で比べます。`NaN` どうしは等しくならず、`0.0` と `-0.0` は等しくなります。API の型では `Position` が当たります。
- record の `hashCode` の値と、ほかのクラスの中に書いた record の `toString` の名前が変わります。
- `List.of(null)` と `Set.of(1, 1)` が例外になりません。

## 登録

`onInitialize` の中で、`ctx.module(Registrar.class)` を使って登録します。名前に使えるのは、小文字、数字、アンダースコアと、区切りの `/` です。

| 登録するもの | 書き方 |
| --- | --- |
| アイテム | `r.item("wand", ItemDef.create()...)` |
| ブロック | `r.block("lamp", BlockDef.create(BlockMaterial.METAL)...)`。置くためのアイテムも同じ名前で登録される |
| 音声 | `r.sound("wand_chime")` |
| ItemStack に保存するデータ | `r.dataKey("uses", DataType.INT, 0)` |

### アイテム

| 設定 | 内容 | 指定しない場合 |
| --- | --- | --- |
| `maxStackSize(n)` | 重ねられる数。1 から 64 | 64 |
| `durability(n)` | 耐久。重ねられる数は 1 になる | なし |
| `damagedByCrafting()` | クラフトの素材にすると、消えずに耐久が 1 減って残る。`durability` のあとに書く。使える回数は `durability` と同じで、最後の 1 回で無くなる。クラフトで 2 つを合わせる修理はできなくなる | 素材として消える |
| `creativeTab(tab)` | クリエイティブタブ。バニラの 10 のタブ（`BUILDING_BLOCKS`、`COLORED_BLOCKS`、`NATURAL_BLOCKS`、`FUNCTIONAL_BLOCKS`、`REDSTONE_BLOCKS`、`TOOLS_AND_UTILITIES`、`COMBAT`、`FOOD_AND_DRINKS`、`INGREDIENTS`、`SPAWN_EGGS`）のどれか | `INGREDIENTS` |
| `tags("cf:ingots/tin")` | 素材の総称を付ける。[総称](#素材の総称) を参照 | なし |
| `tooltip(翻訳キー, スタック -> 値)` | 名前の下に出す説明の 1 行。[説明](#アイテムの説明) を参照 | なし |
| `onUse(handler)` | 右クリックしたときの処理 | 何もしない |

Forge 1.21.1 と 26.4.1 では、`minecraft:repair_item` を上書きするデータパックがあると、傷む道具 2 つの修理で道具が増えます。どちらの Forge にも、道具ごとに修理を止める設定が無く、前提MODがこのレシピを差し替えて止めているためです。

#### アイテムの説明

```java
ItemDef.create()
        .tooltip("item.mymod.dagger.warning", stack -> List.of())
        .tooltip("item.mymod.dagger.uses", stack -> List.of(stack.get(uses)))
```

- 呼んだ順に 1 行ずつ出ます。値は、翻訳の `%s` に入る文字列か整数です。`null` を返すと、その行を出しません。
- 値を返す処理はクライアントで、説明が出ている間は何度も呼ばれます。読んでよいのは、渡されたスタックだけです。

### ブロック

指定しなければ立方体で、壊すと自分自身を 1 個落とします。

| 設定 | 内容 | 指定しない場合 |
| --- | --- | --- |
| `create(material)` | 材質。`STONE`、`METAL`、`WOOD`、`DIRT`、`PLANT`。地図の色と音符ブロックの音色を決め、下の 3 つの初めの値にもなる | 必須 |
| `sound(sound)` | 置いたり壊したりしたときの音。`STONE`、`METAL`、`WOOD`、`GRAVEL`、`GRASS`、`SAND`、`GLASS`、`WOOL` | 材質で決まる |
| `tool(type)` | 速く掘れる道具。`PICKAXE`、`AXE`、`SHOVEL`、`HOE` | 材質で決まる |
| `requiresTool(true)` | `tool` の道具で壊したときだけ落とす | 材質で決まる |
| `toolTier(tier)` | 採るのに要る道具の等級。`STONE`、`IRON`、`DIAMOND`。指定すると `requiresTool(true)` にもなる | どの等級でも採れる |
| `strength(硬さ, 爆発耐性)` | 石は 1.5 と 6.0 | 石と同じ。`PLANT` は 0 と 0 |
| `creativeTab(tab)` | クリエイティブタブ | `BUILDING_BLOCKS` |
| `light(状態 -> 明るさ)` | 状態ごとの明るさ。0 から 15。例: `light(state -> state.get(ACTIVE) ? 13 : 0)` | 光らない |
| `tags("cf:ores/tin")` | 素材の総称を、ブロックとそのアイテムに付ける。[総称](#素材の総称) を参照 | なし |
| `onUse(handler)` | 右クリックされたときの処理 | 何もしない |
| `shape(形)` | 当たり判定と、選んだときの枠。[隣とつながるブロック](machines.md#隣とつながるブロック) を参照 | 立方体。`PLANT` は、選んだときの枠だけの小さい箱 |
| `withoutItem()` | 置くためのアイテムを登録しない。壊すと、ブロックエンティティの中身だけを落とす。見た目には、同じ名前の `models/block/` か `models/item/` が要る | 同じ名前のアイテムも登録する |
| `property(項目)` | 状態の項目を足す。[ブロックの状態](#ブロックの状態) を参照 | なし |
| `facing(項目, 決め方)` | 状態の項目を足し、置いたときの向きを入れる。1 回だけ | なし |

材質ごとの初めの値は次のとおりです。

| 材質 | 音 | 道具 | 道具が無いと落とさない |
| --- | --- | --- | --- |
| `STONE` | `STONE` | `PICKAXE` | はい |
| `METAL` | `METAL` | `PICKAXE` | はい |
| `WOOD` | `WOOD` | `AXE` | いいえ。溶岩で燃える |
| `DIRT` | `GRAVEL` | `SHOVEL` | いいえ |
| `PLANT` | `GRASS` | なし。すぐ壊れる | いいえ |

`PLANT` は草花です。タンポポと同じ所にだけ置け、下の土が無くなるか、水が流れてくるか、ピストンで押されると、壊れて落ちます。体はぶつからず、画像の透明な所は透けます。モデルには [`crossforge:cross`](#モデル) を、生え方には [`plants/*.json`](#草花の群れ) を使います。使えるターゲットは、[Capability Matrix](capability-matrix.md) の `block.plant` の行にあります。`setBlockState` は土を確かめないので、土の無い所に置くと、次に隣が変わったときに落ちます。

ドロップ、採掘道具、道具の等級のタグは、ランタイムが自動で用意します。MOD やデータパックで上書きできます。

### ブロックの状態

作り方の説明は [machines.md](machines.md) にあります。

| 項目 | とりうる値 | 初めの値 |
| --- | --- | --- |
| `BlockProperty.bool(名前)` | `false` と `true` | `false` |
| `BlockProperty.integer(名前, 最小, 最大)` | 0 以上の整数 | 最小値 |
| `BlockProperty.horizontal(名前)` | 水平の 4 方向 | 北 |
| `BlockProperty.direction(名前)` | 上下を含む 6 方向 | 北 |

| 向きの決め方 | 入る向き |
| --- | --- |
| `Placement.TOWARD_PLAYER` | 置いたプレイヤーのほう。4 方向の項目では、見上げたり見下ろしたりしていても水平の向き |
| `Placement.CLICKED_FACE` | クリックした面と同じ向き。4 方向の項目で上か下の面をクリックしたら、置いたプレイヤーのほう |

- 状態の組み合わせは、1 つのブロックにつき 1024 通りまでです。16 通りを超えるブロックには、ブロックエンティティが要ります。超えていると、起動時に止めます（CF2105、CF2106）。
- `world.blockState(座標)` で読み、`world.setBlockState(座標, 状態)` で変えます。`setBlockState` は、クライアント側、読み込まれていない場所、同じ状態のときは、何もせずに `false` を返します。
- `setBlockState` と `replaceBlock` は、だれが変えたかを知りません。プレイヤーの操作でブロックを変えるときは、先にサーバー側で `player.mayEdit(座標)` を確かめてください。アドベンチャーモード、スペクテイターモード、スポーン地点の保護、ワールドの境界の外では `false` です。ほかの MOD の保護区域は調べません。
- `light` は、登録したときにすべての状態で呼ばれます。0 から 15 の外の値を返すと、起動時に止めます（CF2106）。
- `world.redstonePower(座標)` で、その場所が周りから受けているレッドストーンの強さ（0 から 15）を読みます。周りのうち、読み込まれていないチャンクから届く分は 0 として扱います。`world.redstonePower(座標, 向き)` は、その向きの隣から受けている分だけです。
- バニラとほかの MOD のブロックも読めます。`state.block()` で ID を、`state.value("facing")` で値を文字列で得ます。読んだ状態を、別の場所の `setBlockState` に渡すこともできます。
- 共通コードでバニラのブロックを指すには、登録のときに `r.vanillaBlock("cf:stone_bricks")` で取っておきます。`get().matches(状態)` で比べ、`get().defaultState()` を `setBlockState` に渡します。ID はバージョンによって違うので、`state.block()` を文字列と比べないでください。使える名前は、配布物の `docs/content/blocks.toml` にあります。表に無い名前は、起動時に止めます（CF2107）。

### ブロックエンティティ

ブロックに、保存するデータ、インベントリ、処理を付けます。`modules` に `block-entity` を足し、`ctx.module(BlockEntities.class).attach(ブロック, 定義)` で登録します。例は [machines.md](machines.md#データとインベントリ) にあります。

| `BlockEntityDef` の設定 | 内容 |
| --- | --- |
| `data(項目...)` | 保存する値。`DataField.of("used", DataType.INT, 0)`。`validIf(条件)` に合わない値を読み込んだら、既定値にする。`synced()` を付けると、近くのクライアントにも送る |
| `items(定義)` | インベントリ。名前が違えば、いくつでも足せる |
| `energy(定義)` | 蓄えるエネルギー。1 つまで |
| `tank(定義)` | 液体のタンク。名前が違えば、いくつでも足せる |
| `onServerTick(処理)` | 毎 tick。チャンクが動いている間だけ |
| `onLoad(処理)` | 置いたか、読み込まれたあとの、最初の tick。`onServerTick` より先 |
| `onNeighborChanged(処理)` | 隣のブロックが変わったあとの、次の tick。同じ tick の変化は 1 回にまとまる |
| `onPlaced(処理)` | プレイヤーが置いた直後。`placeBlock` で置いたときも呼ばれる。`onLoad` より先。コマンド、ディスペンサー、`setBlockState` で置いたときは呼ばれない |
| `redstoneOutput(規則)` | 面ごとに出すレッドストーンの強さ。0 から 15。隣に出すだけで、ブロックを通しては伝わらない |
| `beams()` | 光線を出せるようにする。下の「光線」 |
| `onUnload(処理)` | 壊れたか、チャンクが外れたとき。使えるのは `get`、`cache`、`position` だけ |

処理はサーバー側でだけ呼ばれます。

| `SlotsDef` の設定 | 内容 | 指定しない場合 |
| --- | --- | --- |
| `create(名前, 枠の数)` | 1 から 256 枠 | 必須 |
| `output(枠...)` | 取り出すだけの枠。1 つでも指定すると、ホッパーが取り出せるのはこの枠だけになる | どの枠からも取り出せる |
| `accept(枠, 条件)` | その枠に入れられるアイテム。ID で決める | 何でも |
| `limit(枠, 数)` | その枠に入る数 | アイテムを重ねられる数 |
| `connect(規則)` | 面ごとの扱い。`NONE`、`INSERT`、`EXTRACT`、`BOTH` | どの面からも出し入れできる |

| `EnergyDef` の設定 | 内容 | 指定しない場合 |
| --- | --- | --- |
| `create(名前, 量)` | 蓄えられる量。単位は FE | 必須 |
| `maxInsert(量)`、`maxExtract(量)` | ほかの MOD が 1 回に入れられる量と、取り出せる量 | 蓄えられる量と同じ |
| `connect(規則)` | 面ごとの扱い。`SlotsDef` と同じ | どの面からも出し入れできる |

| `TankDef` の設定 | 内容 | 指定しない場合 |
| --- | --- | --- |
| `create(名前, 量)` | 入る量。単位は mB で、バケツ 1 杯が 1000 | 必須 |
| `output()` | 取り出すだけのタンク。1 つでもあると、ほかの MOD が取り出せるのはこのタンクだけになる | 入れることも取り出すこともできる |
| `accept(条件)` | 入れられる液体。ID で決める | 使える液体のすべて |
| `connect(規則)` | 面ごとの扱い。`SlotsDef` と同じ | どの面からも出し入れできる |

- 使える液体は、水（`minecraft:water`）と溶岩（`minecraft:lava`）と、CrossForge の MOD が登録した液体です。ID はどのターゲットでも同じです。ほかの MOD の液体や、データの付いた液体は入りません。
- 1 つのタンクに入るのは、1 度に 1 種類です。
- エネルギーを蓄える所は、1 つのブロックエンティティに 1 つまでです。
- 1.21.8 までのほかの MOD は、量を約 21 億までしか扱えません。それを超えて蓄えても減りませんが、ほかの MOD からは約 21 億に見えます。
- 1 回の出し入れも、約 21 億までです。

`output`、`accept`、`maxInsert`、`maxExtract`、`connect` に縛られるのは、ホッパーやほかの MOD です。MOD 自身が `be.items(定義)` で得た `ItemStorage` の `set`、`insert`、`extract` は、枠に入る数だけを守ります。`be.energy(定義)` で得た `EnergyStorage` の `add`、`consume`、`moveTo` も、蓄えられる量だけを守ります。

`be.tank(定義)` で得た `FluidStorage` の `fill`、`drain`、`moveTo` は、入る量と、種類を混ぜないことだけを守ります。バケツを使う次の 3 つは、`output` と `accept` にも従います。どれも 1 杯（1000 mB）が丸ごと移るときだけ動き、できなければ何も変えずに `false` を返します。扱うのは、空のバケツ、水入りのバケツ、溶岩入りのバケツだけです。

| `FluidStorage` のメソッド | 内容 |
| --- | --- |
| `useContainer(use)` | 右クリックした人の手のバケツを、空けるか満たす |
| `emptyContainer(元の枠, 番号, 置く枠, 番号)` | 枠の中の、中身の入ったバケツをタンクに空け、空のバケツを別の枠に置く |
| `fillContainer(元の枠, 番号, 置く枠, 番号)` | 枠の中の空のバケツを満たし、別の枠に置く |

独自の液体は、`modules` に `fluids` を足して登録します。

```java
Handle<CrossFluid> steam = ctx.module(Fluids.class).fluid("steam", FluidDef.create().color(0xD8E0E8));
TankDef tank = TankDef.create("steam", 8000).accept(steam.id()::equals);
```

- `color` は、画面のタンクと、ほかの MOD の画面での色です。名前は `lang/` に `fluid.<MOD ID>.<名前>` で書きます。
- タンク、管、画面、レシピの中だけにある液体です。ワールドには置けず、バケツもありません。

`DataField`、`EnergyDef`、`TankDef` に `keptOnItem()` を付けると、壊したときに、落ちるアイテムに中身を写し、置いたときに戻します。

- 初めの値から変わったものだけを書きます。使っていない機械は新品と重なり、使った機械は、中身がまったく同じものどうしだけが重なります。
- クリエイティブモードで壊したときと、道具が合わずに何も落ちないときは、中身も消えます。クラフトの素材にしたときも消えます。
- インベントリには付けられません。中のアイテムは、いつもその場に落ちます。

`be.replaceBlock(状態)` は、中身を保ったまま、別のブロックに替えます。上の段階に強化するアイテムなどに使います。

```java
CrossBlockState next = goldChest.get().defaultState().with(FACING, be.state().get(FACING));
if (be.replaceBlock(next)) use.stack().shrink(1);
```

- 引き継ぐのは、名前が同じインベントリ、名前と型が同じデータ、名前が同じエネルギーとタンクです。`keptOnItem()` を付けたかどうかは関係ありません。向きなどの状態は、渡したものになります。
- 誰かが画面を開いているとき、替える先が同じ MOD のブロックエンティティを持つブロックではないとき、替える先に入りきらない中身があるとき、いまと同じ状態のときは、何も変えずに `false` を返します。
- 替わったあとの `be` では、何も変えられません。続けて使うときは、替えた先の種類の `at` で取り直します。

### 光線

`BlockEntityDef.beams()` を付けた種類では、処理の中で `be.setBeams(一覧)` を呼ぶと、まっすぐな光線が見えます。

```java
be.setBeams(List.of(new Beam(be.position().center(), target.center(), 0x4080FF, 0.1)));
```

- 渡した一覧で、すべて置き換わります。空の一覧で消えます。前と同じなら何も送りません。
- 1 つのブロックに 16 本まで。端は、ブロックの中心から 32 ブロック以内。太さは 1/16 から 1 ブロックです。
- 色は背景に足されます。`0xBFE0FF` のような淡い色は、昼の草や空の前で白く見えるので、濃い色を選びます。
- 保存しません。読み込まれたあとに、もう一度呼びます。

### ワールドの情報

どれも `CrossWorld` のメソッドです。

| メソッド | 内容 |
| --- | --- |
| `gameTime()` | ワールドが動いた tick の数。戻らず、`/time` の影響を受けず、どの次元でも同じ値。時間がたった量を測るのに使う |
| `dayTime()` | オーバーワールドの時刻。1 日は 24,000 で、割った余りの 0 が朝の 6 時 |
| `canSeeSky(座標)` | 真上が空まで開いているか。昼と夜の無い次元では false |
| `isRaining()` | 雨か雷雨か。場所によらない |
| `seed()` | ワールドの種。クライアント側では例外になる |
| `breakBlock(座標)` | 鉄のツルハシで壊したのと同じものを落とす。壊せなければ false。だれが壊すかは調べないので、先に `player.mayEdit(座標)` を見る |

### 生き物

`modules` に `entities` を足し、`ctx.module(Entities.class)` で取得します。

| メソッド | 内容 |
| --- | --- |
| `living(ワールド, 座標, 半径)` | 範囲内のプレイヤーと、自分で動く生き物。近い順。半径は 32 まで |
| `living(プレイヤー)` | そのプレイヤーの、体力と効果の窓口 |
| `droppedItems(ワールド, 座標, 半径)` | 範囲内に落ちている、拾えるアイテム |
| `vanillaEffect("cf:speed")` | ポーション効果。使えるのは `cf:haste`、`cf:resistance`、`cf:slowness`、`cf:speed`、`cf:strength`、`cf:weakness`。ほかの名前は CF2107 |
| `onPlayerInterval(間隔, 処理)` | 生きているプレイヤー 1 人につき、20 から 1200 tick に 1 回呼ぶ。初期化の中で登録する |
| `onItemUse(アイテム, 処理)` | そのアイテムを手に持って、生き物を右クリックしたとき。初期化の中で登録する |

`CrossLiving` には、`damage(量)`、`heal(量)`、`addEffect(効果, 長さ, 強さ)` があります。長さは tick で 72,000 まで、強さは 1 から 10 です。効果を外すメソッドは無いので、短く付けてかけ直します。`uuid()` は、保存しても変わらない、その生き物の番号です。サーバー側では、最後に傷つけた相手を `attacker()` で調べ、`ignite(秒)` で燃やせます。`ignite` は、ブロックには火をつけません。

### 画面

ブロックエンティティに、枠を並べた画面を付けます。`modules` に `screens` を足し、`ctx.module(Screens.class).screen(ブロックエンティティ, 定義)` で登録します。開くときは、サーバー側で `open(プレイヤー, 座標)` を呼びます。例は machines.md の[木箱](machines.md#木箱に画面を付ける)と[電気炉](machines.md#レシピで動く機械)にあります。

| `ScreenDef` の設定 | 内容 |
| --- | --- |
| `create(幅, 高さ)` | 320 × 288 まで。高さが 240 を超えると、小さなウィンドウでは上下がはみ出す |
| `slot(インベントリ, 枠, x, y)` | 枠を 1 つ置く |
| `slots(インベントリ, 初めの枠, 列, 段, x, y)` | 枠を格子に並べる。間隔は 18 |
| `playerInventory(x, y)` | プレイヤーの持ち物の 36 枠。幅は 162、高さは 76 |
| `arrow(x, y, 量, 最大値)` | 右向きの矢印。幅は 22、高さは 15。量と最大値は、ブロックエンティティから読む関数で、サーバー側でだけ呼ばれる |
| `energyBar(x, y, エネルギー)` | 蓄えたエネルギーの、縦の棒。幅は 16、高さは 60 で、まわりに 1 ドットの縁が付く。マウスを重ねると、`2,500 / 10,000 FE` のように量を出す |
| `tank(x, y, タンク)` | タンクの中身の、縦の棒。大きさは `energyBar` と同じ。マウスを重ねると、液体の名前と量を出す |
| `text(x, y, 翻訳キー, 数の一覧)` | 文字。翻訳の `%s` に、数を順に入れる |
| `choice(x, y, 翻訳キーの一覧, 番号)` | 状態で替わる文字。番号が一覧の外なら、何も出さない |
| `button(x, y, 幅, 高さ, 翻訳キーの一覧, 番号, 処理)` | ボタン。文字は `choice` と同じ。処理は、押した人を受け取り、サーバー側で呼ばれる |
| `sample(x, y, 見せるアイテム, 処理)` | 見本の枠。アイテムは入らず、種類だけを見せる。押すと、カーソルに持っているアイテムの ID（無ければ空）を処理に渡す。カーソルのアイテムは減らない。マウスを重ねると、アイテムの説明を出す |
| `stock(x, y, 列, 段, 在庫, 処理)` | 在庫の一覧。物を 1 つ選び、数を決めて、頼む。幅は 18 × 列、高さは 27 × 段 + 36。9 から 16 列、1 から 8 段で、1 つの画面に 1 つだけ。在庫は、ID と数の `Map` を返す関数で、その順に並ぶ。処理は、押した人、選んだ物、数（1 から 9,999）を受け取る |
| `tooltip(x, y, 幅, 高さ, 翻訳キー, 数の一覧)` | この範囲にマウスを重ねると出す説明 |

- 座標は画面の左上からのドット数です。枠では、アイテムを描く 16 × 16 の左上を指します。棒でも、縁の内側の左上を指します。
- 数と番号は、`arrow` と同じく、ブロックエンティティから読む関数で渡します。数は `12,345` のように区切って出ます。
- 文字は切ったり折り返したりしません。長い翻訳でも収まるように置きます。
- ボタンと見本の枠を押せるのは、画面を開いていて、8 ブロック以内にいる人だけです。CrossForge がサーバー側で調べます。1 人が 1 tick に押せるのは 4 回までで、超えた分は捨てます。その人に許してよい操作かは、処理の中で調べます。
- 在庫の一覧で見ているページ、選んだ物、数は、開いている人ごとに分かれます。在庫の関数は、開いている人ごとに毎 tick 呼ばれるので、数えた結果は `CacheKey` に覚えておきます。並びが変わると違う物を選んでしまうので、いつも同じ順で返します。頼まれた数が在庫より多いかは、処理の中で調べます。
- `open` は、離れすぎているとき、観戦モードのとき、その場所にブロックエンティティが無いときは、何もせずに `false` を返します。

### 使用の結果

| 値 | 意味 |
| --- | --- |
| `SUCCESS` | 処理した。腕を振る |
| `CONSUME` | 処理したが、腕は振らない。1.12.2 では `SUCCESS` と同じで、腕を振る |
| `PASS` | 処理しなかった。ブロックなら、手に持ったアイテムの使用や設置に進む |
| `FAIL` | 処理に失敗した。ブロックでは `PASS` と同じ |

### ItemStack のデータ

```java
DataKey<Integer> uses = r.dataKey("uses", DataType.INT, 0);
// イベントの中で
use.stack().set(uses, use.stack().get(uses) + 1);
```

型は `INT`、`LONG`、`STRING`、`BOOL` です。文字列は UTF-8 で 32767 バイトまで保存できます。

### 新しいスタック

```java
Handle<CrossItem> wand = r.item("wand", ItemDef.create());
Handle<CrossItem> planks = r.vanillaItem("cf:birch_planks");
// イベントの中で
CrossItemStack made = planks.get().stack(16);
```

- 作ったスタックは、データを付けてから `ItemStorage` の `insert` や `set` に渡します。どこにも入れなければ、そのまま無くなります。
- 呼ぶたびに別のスタックになります。ほかのスタックと同じく、作ったイベントの間だけ使えます。フィールドには、スタックではなく `Handle` を持ってください。
- 個数が 0 なら空のスタックです。負の数と、1 つの枠に重ねられる数を超える個数は、例外（`IllegalArgumentException`）になります。
- `onInitialize` の中では作れません（`IllegalStateException`）。
- バニラのアイテムは、登録のときに `r.vanillaItem("cf:birch_planks")` で取っておきます。1.12.2 で種類の分かれているアイテムも、正しい種類になります。使える名前は、配布物の `docs/content/items.toml` にあります。表に無い名前と、`cf:copper_ingot`（1.17 から）のように、そのターゲットに無いアイテムは、起動時に止めます（CF2107）。

## 通信

サーバーとクライアントの間で、型の付いたメッセージを送れます。`modules` に `networking` を足します。

```java
Networking net = ctx.module(Networking.class);
MessageCodec<Integer> number = MessageCodec.of((n, out) -> out.writeInt(n), MessageReader::readInt);

MessageToClient<Integer> charge = net.toClient("charge", number, (n, use) -> {
    // クライアント側で呼ばれる。表示に使う値を覚えておく、など
    lastCharge = n;
});
MessageToServer<Integer> release = net.toServer("release", number, (n, use) -> {
    // サーバー側で呼ばれる。n はプレイヤーが自由に書き換えられるので、必ず検証する
    if (n < 0 || n > 100) return;
    charge.send(use.player(), 100 - n);
});
```

- クライアントからは `release.send(5)`、サーバーからは `charge.send(player, 5)` か `charge.sendToAll(5)` で送ります。送れない側や、ゲームのメインスレッド以外で呼ぶと CF2302 の例外になります。シングルプレイでも、クライアントの処理からクライアントに送ることはできません。
- 処理はゲームのメインスレッドで、届いた順に呼ばれます。
- 読み書きできる型は、真偽値、`int`、`long`、`float`、`double`、文字列、バイト列です。`MessageCodec` では、書いた順に同じ型で読みます。
- 1 つのメッセージは 30000 バイトまでです。超えると、送る側で例外になります。
- 読めないメッセージは捨てられ、ログに CF2301 の警告が出ます。多くは、サーバーとクライアントで MOD の版が違うときに起きます。
- 配列などの長さを相手から受け取るときは、その長さで領域を確保する前に上限を確かめてください。

## ワールドとプレイヤーの操作

どれもサーバー側で呼びます。クライアント側で呼んだときは、何もせずに `false` か空を返します。`lookedAtBlock` と `pointInSight` だけは、クライアント側でも答えます。

| 書き方 | 内容 |
| --- | --- |
| `player.lookedAtBlock(液体も)` | 5 ブロック以内で見ているブロックの場所と面。`true` を渡すと、水源と溶岩源にも当たる |
| `player.pointInSight(距離)` | 目から見ている向きに進んだ位置。0 から 256。途中のブロックは調べない |
| `player.placeBlock(hit, 状態)` | プレイヤーがブロックを置くのと同じ決まりで置き、置いた場所を返す。置けなければ空 |
| `player.launch(x, y, z)` | 速さを変える。1 tick に進むブロックの数で、それぞれ -3.9 から 3.9 |
| `player.teleport(足元の位置)` | 同じ次元の中で移す。ブロックに重なる、読み込まれていない、ワールドの外、眠っているときは、何もせずに `false` |
| `player.showMessage(翻訳キー, 値...)` | 画面の下の方に、短い時間だけ文字を出す |
| `world.placeFluid(場所, Id.parse("cf:water"))` | 水源か溶岩源（`cf:lava`）を置く。バケツと同じ決まりで、水はネザーでは置けない。もう源があれば `false` |
| `world.removeFluid(場所)` | 水か溶岩を取り除く。水を含むブロックからは、水だけを抜く。Forge 1.12.2 には、水を含むブロックが無い |
| `world.grow(場所)` | 骨粉と同じ効果。効かなければ `false`。骨粉は減らず、音と粒子も出ない |
| `world.showDust(中心, 0xRRGGBB, 数, 広がり)` | 色の付いた粉。数は 1 から 16、広がりは 0 から 8 ブロック。1 つの設備から出すのは、10 tick に 1 回までにする |

- `placeFluid`、`removeFluid`、`grow` は、だれが使ったかを知りません。プレイヤーの操作で使うときは、先に `player.mayEdit(座標)` を確かめてください。`placeBlock` は自分で確かめます。
- `placeBlock` は、持っているアイテムを減らしません。`hit` は `lookedAtBlock` の結果か、`new BlockHit(use.position(), 面)` です。見ているブロックが草や雪のように置き換えてよいものなら、その場所に、そうでなければ面の隣に置きます。
- 見ている向きは、改造したクライアントが自由に送れます。「見ているから許す」とは考えず、距離と権利をサーバーで確かめてください。

```java
use.player().lookedAtBlock(false).ifPresent(hit -> {
    BlockPosition target = hit.position().offset(hit.side());
    if (use.player().mayEdit(target) && !use.world().placeFluid(target, Id.parse("cf:water"))) {
        use.player().showMessage("message.mymod.no_room");
    }
});
```

## 生き物と落ちたアイテム

`modules` に `entities` を足し、`ctx.module(Entities.class)` で使います。

```java
for (CrossLiving living : entities.living(world, center, 8)) {
    if (living.kind() == LivingKind.HOSTILE) {
        world.showDust(living.position(), 0xA00000, 4, 0.3);
        float taken = living.damage(1);
    }
}
for (DroppedItem item : entities.droppedItems(world, center, 8)) {
    item.moveTo(chest, item.stack().count(), id -> true);
}
```

- 範囲は、中心のブロックから 1 から 32 ブロックの立方体です。足元の位置で決め、近い順に並びます。
- `living` に入るのは、プレイヤーと、自分で動く生き物です。防具立て、観戦モードのプレイヤー、死んだものは入りません。`kind()` は `PLAYER`、`HOSTILE`、`OTHER` のどれかです。
- `damage` は鎧で減らないダメージを与え、実際に減った体力を返します。死ぬこともあります。クリエイティブモードのプレイヤーや、ダメージを受けた直後では、0 になります。
- `droppedItems` に、投げた直後のものは入りません。`DroppedItem` は取り出すだけの `ItemPort` です。`chest` には、`be.items(...)` も `be.itemPort(...)` も渡せます。
- どちらの窓口も、処理 1 回の範囲でだけ使えます。フィールドに入れて残さないでください。

### 生き物の種類と、アイテムでの右クリック

`typeId()` は、バニラの生き物を、26.2 の ID の `minecraft:` を `cf:` に替えた名前で返します。バージョンで ID が違っても同じ名前です。ほかの MOD の生き物は、その MOD の ID のままです。

```java
Handle<CrossItem> net = registrar.item("net", ItemDef.create());
entities.onItemUse(net, use -> {
    if (!use.target().typeId().equals(Id.parse("cf:chicken"))) {
        return UseResult.PASS;
    }
    if (!use.isClientWorld()) {
        use.stack().set(caught, use.stack().get(caught) + 1);
    }
    return UseResult.SUCCESS;
});
```

- 生き物の側の処理（村人の取引や、餌を食べることなど）が先です。そちらが受け付けると、呼ばれません。
- `PASS` か `FAIL` を返すと、続けて `ItemDef.onUse` の処理が呼ばれます。
- バニラのアイテム（`registrar.vanillaItem("cf:saddle")` など）も渡せます。そのときは、MOD が作った生き物（`MobDef`）を右クリックしたときだけ呼ばれ、餌を食べることより先になります。ほかの MOD が同じアイテムを使っていても構いません。`PASS` を返すと、次の処理に進みます。
- クライアント側とサーバー側の両方で呼ばれます。クリエイティブモードでも、`stack()` に書いたデータは残ります。

## 独自の生き物

`modules` に `entities` と `mobs` を足し、`ctx.module(Mobs.class)` で使います。生き物は、バニラの動物と同じように、餌で繁殖し、子が育ちます。

`forge-1.15` では使えません（[Capability Matrix](capability-matrix.md) の `mob.` の行）。`forge-1.15` も含む MOD では、`ctx.capabilities().ifUsable("mob.register", ...)` の中で登録します。

```java
static final DataField<String> COAT = DataField.of("coat", DataType.STRING, "white").synced();

Handle<CrossMobType> fowl = ctx.module(Mobs.class).mob("fowl", MobDef.create()
        .size(0.6, 0.9).health(8).speed(0.25)
        .behaviors(MobBehavior.SWIM, MobBehavior.PANIC, MobBehavior.BREED, MobBehavior.TEMPT,
                MobBehavior.FOLLOW_PARENT, MobBehavior.WANDER, MobBehavior.WATCH_PLAYERS, MobBehavior.LOOK_AROUND)
        .food("cf:wheat_seeds")
        .sounds("cf:entity.chicken.ambient", "cf:entity.chicken.hurt", "cf:entity.chicken.death")
        .data(COAT).texturedBy(COAT)
        .onBreed((first, second, child) -> child.set(COAT, first.get(COAT))));
```

| `MobDef` のメソッド | 内容 |
| --- | --- |
| `size(幅, 高さ)` | 大人の体の大きさ（ブロック）。0.1 から 8。子は半分 |
| `health(体力)`、`speed(速さ)` | 体力は 1 から 1,024、速さは 0 から 2。ニワトリの速さは 0.25 |
| `behaviors(...)` | 動き。先に書いたものを優先する |
| `food(...)` | 繁殖に使い、`TEMPT` で寄ってくるアイテム |
| `sounds(鳴き声, ダメージ, 倒れたとき)` | `cf:` の音声 |
| `data(...)` | 保存する値。ブロックエンティティと同じ `DataField`。`synced()` を付けた文字列は 64 文字まで |
| `texturedBy(値)` | その値と同じ名前の画像を使う。`synced()` を付けた文字列で、`data` にも渡す |
| `onSpawn(処理)` | 自然に湧いたときと、コマンドで出したときの、最初の tick に 1 回 |
| `onServerTick(処理)` | サーバー側で毎 tick |
| `onBreed(処理)` | 子が生まれるとき。子の `age` は、このあとバニラが決める |
| `stages(値, MobStage...)` | 成長の段。下の「育つ生き物」 |
| `rideable(MobRide)` | 人が乗れるようにする。下の「乗る」 |
| `onDrops(処理)` | 倒されて、物を落とすとき。`mob.drop(スタック)` で落とす。`remove` で消したときと、生き物が物を落とさない設定のワールドでは呼ばない。子どもも呼ぶ |

処理に渡る `CrossMob` では、`get`、`set`、`age`、`setAge`、`drop`、`remove` などを使えます。範囲の生き物から探すときは、`mobs.of(living)` です。ワールドに出すときは `mobs.spawn(world, fowl.get(), 位置, mob -> mob.set(COAT, "brown"))` を使います。体が入らない場所や、読み込まれていない場所では、出さずに `false` を返します。

### 育つ生き物

`stages` に、段の番号を持つ値と、段ごとの倍率と体力を渡します。値は `synced()` を付けた整数で、`data` にも渡します。その値を変えると、体の大きさ、当たり判定、影、体力の上限が変わります。

```java
static final DataField<Integer> STAGE = DataField.of("stage", DataType.INT, 0).synced();

MobDef.create().size(1.4, 1.3).data(STAGE)
        .stages(STAGE, new MobStage(0.5, 10), new MobStage(1, 30), new MobStage(2.4, 120));

if (mob.hasRoom(next)) {
    mob.set(STAGE, next);
    mob.living().heal(mob.living().maxHealth());
}
```

- 大きくすると、壁に埋まることがあります。先に `hasRoom(段)` で、いまの場所に体が入るかを調べます。
- 体力は、段を上げても増えません。上の例のように、`heal` で足します。段を下げて上限より多くなった分は減ります。
- 段の番号でない値は `set` が断ります。定義の誤りは起動のときに止めます（CF2113）。

### 指示と戦い

`CrossMob` の次のメソッドを、サーバー側の処理の中で使います。だれを狙うか、どのくらいの間隔で殴るかは、MOD が決めます。

| メソッド | 内容 |
| --- | --- |
| `walkTo(足元, 倍率)` | そこへ歩き、着いたら待つ。次の指示まで続き、`behaviors` より優先する。`SWIM` だけは続ける |
| `stay()`、`roam()` | その場で止まる。指示をやめて `behaviors` に任せる |
| `canAttack(相手)` | 生きていて、間に壁が無く、攻撃してよい相手か。クリエイティブモードと観戦の人、ピースフルのときの人は `false`。距離は見ない |
| `strike(相手, 量)` | 殴る。鎧で減る。返すのは、実際に減った体力 |

- 指示は保存されません。`onServerTick` で、保存した値から出し直します。同じ場所を毎 tick 渡しても構いません。
- 殴った直後の相手は、10 tick の間、同じ強さのダメージを受けません。それより間隔をあけます。

### 乗る

`rideable` に、座る高さ、地上の速さ、空の速さを渡します。乗せるのは `mob.mount(人)` です。だれを、いつ乗せるかは MOD が決めます。

```java
// 座る高さ 1.2（段の倍率が掛かる）、地上は 1 tick に 0.3 ブロック、空は 0.6 ブロック。空の速さが 0 なら飛べない
MobDef.create().size(1.4, 1.3).rideable(new MobRide(1.2, 0.3, 0.6));

entities.onItemUse(registrar.vanillaItem("cf:saddle"), use -> {
    if (use.isClientWorld()) {
        return UseResult.SUCCESS;
    }
    return mobs.of(use.target()).filter(mob -> isOwner(mob, use.player()) && mob.mount(use.player())).isPresent()
            ? UseResult.SUCCESS : UseResult.PASS;
});
```

- 前のキーで、見ている向きへ進みます。地上で 15 度より上を見て進むと飛び立ち、空中でキーを離すと、その場に浮きます。しゃがむキーで降ります。
- `mount` は、ほかの人が乗っている、その人が地面に立っていない、しゃがんでいる、降りてから 3 秒たっていない、背の上に 1.7 ブロックの空きが無いなら、何もせずに `false` を返します。子も乗れません。
- 乗っている間は、`behaviors` も `walkTo` などの指示も止まります。`onServerTick` は呼ばれるので、戦わせたくなければ `mob.rider()` で調べて止めます。
- 空中で降りると、生き物はゆっくり降ります。人は、着地するまで（最長 200 tick）、落下のダメージを受けません。
- 動きはサーバーだけが計算します。改造したクライアントが位置や速さを送っても使いません。その代わり、通信の遅れの分だけ、操作が遅れて見えます。
- 乗っている間に `stages` の段を上げると、空中では足元の位置が動きます。降りるまで待つほうが安全です。

### 決まり

- 倒しても、経験値と `onDrops` のほかは何も落としません。ひもは付けられません。スポーンエッグはありません。
- 定義の誤りは、起動のときに止めます（CF2109）。モデル（下の「生き物のモデル」）の無い生き物も止まります。
- 名前（`fowl`）と、`data` の名前は、保存に使います。公開したあとに変えると、ワールドにいる生き物が消えるか、値が既定値に戻ります。
- 翻訳キーは `entity.mymod.fowl` です。
- 1.12.2 で登録できるのは、すべての MOD を合わせて 32 種類までです。

## 道具と武器

`modules` に `gear` を足し、`ctx.module(Gear.class)` で使います。性能を、アイテムのデータから計算する道具と剣です。

すべてのターゲットで使えます（[Capability Matrix](capability-matrix.md) の `gear.` と `item.colors` の行）。

```java
DataKey<Integer> level = registrar.dataKey("level", DataType.INT, 0);
Gear gear = ctx.module(Gear.class);
Recipes recipes = ctx.module(Recipes.class);

Handle<CrossItem> pickaxe = gear.gear("pickaxe",
        ItemDef.create().creativeTab(CreativeTab.TOOLS_AND_UTILITIES)
                .colors(stack -> List.of(0x8A5A2B, stack.get(level) > 0 ? 0x40C0FF : 0xC0C0C0)),
        GearDef.tool(ToolType.PICKAXE)
                .stats(stack -> Optional.of(GearStats.create(200)
                        .miningSpeed(6 + stack.get(level)).tier(ToolTier.IRON).attackDamage(3).attackSpeed(1.2f)))
                .changeDrops((context, drop) -> recipes.smeltingResult(context.world(), drop).orElse(drop)));
```

| `GearDef` のメソッド | 内容 |
| --- | --- |
| `tool(種類)`、`sword()` | 道具か剣。速く掘れて採れるのは、バニラの同じ種類の道具と同じブロック |
| `stats(関数)` | 性能。必ず書く。空を返すと、使えない道具になる |
| `onHit(処理)` | 生き物に当てて、耐久が減ったあと。クリエイティブモードでも呼ばれる |
| `onMined(処理)` | ブロックを掘り終えて、耐久が減ったあと。クリエイティブモードでは呼ばれない |
| `changeDrops(処理)` | 掘ったブロックが落とす物を、1 スタックずつ替える。空のスタックを返すと、落とさない |

| `GearStats` のメソッド | 内容 |
| --- | --- |
| `create(回数)` | 使える回数。1 から 32,000 |
| `miningSpeed(速さ)` | 1 から 100。素手は 1、バニラの鉄は 6 |
| `tier(等級)` | 採れるブロックの等級。書かなければ、木と同じ |
| `attackDamage(攻撃力)` | 素手の 1 を含めた値。1 から 1,000 |
| `attackSpeed(回数)` | 1 秒に振れる回数。0.1 から 20。素手は 4 |

- 使い切っても消えません。直すまで、素手と同じになります。残りの回数は `gear.usesLeft(stack)`、直すのは `gear.repair(stack, 回数)` です。`damage()` と `maxDamage()` はゲームの値で、最大は使える回数より 1 多くなります。
- 耐久の減り方はバニラと同じです。道具は、掘ると 1、当てると 2。剣は、掘ると 2、当てると 1 減ります。
- `stats` と `colors` は、クライアント側でも、描画のたびに呼ばれます。渡されたスタックの `DataKey` の値だけで決めてください。設定や時刻で変えると、サーバーと食い違います。例外を投げるか `null` を返すと、使えない道具か、色の無い絵になり、ログに CF2206 の警告を 1 回出します。
- `forge-1.21` だけは、プレイヤーが装備していない道具を、ほかの MOD が残りの回数より多く減らすと消えます。ふつうに使う分では消えません。
- `ItemDef` に `durability` と `maxStackSize` は書けません（CF2110）。
- エンチャントは付きません。作業台、金床、砥石で合わせて直すこともできません。名前は変えられます。
- `onMined` の中でほかのブロックを変えるなら、先に `player().mayEdit(座標)` を調べてください。
- なぎ払い、丸太の皮むき、土を耕すことはできません。

## 飛んでいく弾

`modules` に `projectiles` を足し、`ctx.module(Projectiles.class)` で使います。まっすぐ飛び、ブロックに当たると処理を 1 回呼ぶ、アイテムの絵の弾です。

どのターゲットでも使えます。

```java
DataField<Integer> power = DataField.of("power", DataType.INT, 0);
Projectiles projectiles = ctx.module(Projectiles.class);

Handle<CrossProjectileType> bolt = projectiles.projectile("bolt", ProjectileDef.create(petal)
        .data(power).lifetime(48)
        .onHitBlock((shot, hit) -> charge(shot.world(), hit.position(), shot.get(power))));

// サーバー側の処理の中で。1 tick に 0.5 ブロックずつ、東へ
boolean shot = projectiles.launch(be.world(), bolt.get(), from, 0.5, 0, 0, it -> it.set(power, 40));
```

| `ProjectileDef` のメソッド | 内容 |
| --- | --- |
| `create(アイテム)` | 飛ぶ姿に使うアイテム |
| `data(...)` | 弾ごとに保存する値。`keptOnItem()` と `synced()` は付けられない |
| `lifetime(tick)` | 消えるまでの tick。1 から 1,200。書かなければ 100 |
| `onHitBlock(処理)` | ブロックに当たったとき。弾をワールドから消したあとに、1 回だけ呼ばれる |

- `launch` は、寿命いっぱい飛んだ先までのチャンクが動いているときだけ弾を出し、`true` を返します。`false` なら何も出していないので、使うはずだった分を減らさないでください。
- 飛んでいる間に先のチャンクが外れると、弾はその手前で待ちます。その間は寿命も減りません。弾のいるチャンクが外れても、サーバーを止めても、値ごと保存され、戻ると続きを飛びます。
- 速さは、1 tick に 2 ブロックまでです。撃つ場所がブロックの中だと、すぐに当たります。ブロックから撃つときは、面の少し外から出してください。
- 草花と水は通り抜けます。生き物には当たりません。重さはなく、爆発、ピストン、ポータルの影響も受けません。
- 寿命が尽きると、何も呼ばずに消えます。
- 定義の誤りは、起動のときに止めます（CF2111）。
- 名前（`bolt`）と、`data` の名前は、保存に使います。公開したあとに変えると、飛んでいた弾が消えるか、値が既定値に戻ります。

## どの装備にも効く力

`modules` に `equipment` を足し、`ctx.module(Equipment.class)` で使います。バニラとほかの MOD の剣、道具、防具に、データで決まる力を足し、戦いと採掘の通知を受けます。

```java
DataKey<Integer> edge = registrar.dataKey("edge", DataType.INT, 0);
Equipment equipment = ctx.module(Equipment.class);

equipment.bonuses(stack -> stack.get(edge) == 0 ? List.of() : List.of(new EquipmentBonus(BonusKind.ATTACK_DAMAGE, stack.get(edge))));
equipment.tooltip("tooltip.mymod.edge", stack -> stack.get(edge) == 0 ? null : List.of(stack.get(edge)));
```

| `Equipment` のメソッド | 内容 |
| --- | --- |
| `kind(スタック)` | 剣、斧、つるはし、シャベル、防具 4 つのどれか。弓、クワ、盾、`gear` の道具は空 |
| `bonuses(関数)` | 正しい場所（剣と道具は利き手、防具は着ける場所）に装備している間だけ足す力 |
| `tooltip(キー, 関数)` | どのアイテムの説明にも足せる行。`null` を返したスタックには出ない |
| `onStrike(処理)` | プレイヤーが利き手で直接当てて、相手の体力が減る直前。矢と、とげの鎧では呼ばれない |
| `onBreaking(処理)` | プレイヤーがブロックを掘り終えて、壊れる直前。物が落ちる道具で掘ったときだけ |
| `onKill(処理)` | プレイヤーが利き手で直接、プレイヤー以外を倒したあと |
| `onHostileSpawn(処理)` | 敵が初めてワールドに入った tick の終わり。1 体に 1 回だけ |

| `BonusKind` | 1 の意味 |
| --- | --- |
| `ATTACK_DAMAGE`、`ATTACK_SPEED`、`ARMOR`、`MAX_HEALTH` | 足す量。バニラの能力値と同じ単位 |
| `MOVEMENT_SPEED`、`MINING_SPEED` | 元の値への割合。0.1 で 1 割増し。`MINING_SPEED` は、道具が効くブロックでだけ、プレイヤーにだけ効く |

- 力は、スタックではなく持ち主に付けます。元の能力値は残り、強化台で素材を替えても正しい値になります。バニラの「攻撃力 +7」の行には入らないので、`tooltip` で見せてください。
- `bonuses` は、クライアント側でも、掘っている間は毎 tick 呼ばれます。渡されたスタックの内容だけで決めてください。例外を投げるか `null` を返すと、力が無いものとして扱い、ログに CF2206 の警告を 1 回出します。
- 最大の体力を足す防具を着けたまま入り直すと、増えていた分の体力は減っています（最大は戻ります）。
- `onStrike` の中で、その相手を傷つけないでください。

続けて掘るには、`onBreaking` の中で `mineAlso(座標)` を呼びます。落ちる物、経験値、耐久、エンチャントは、手で掘ったのと同じです。土地を守る MOD は、1 つずつ止められます。

```java
equipment.onBreaking(breaking -> {
    BlockPosition below = breaking.position().offset(Direction.DOWN);
    if (breaking.world().blockState(below).equals(Optional.of(breaking.state()))) {
        breaking.mineAlso(below);
    }
});
```

次のときは、何もせずに `false` を返します。どの向きにも 16 ブロックより遠い所、空気、液体、岩盤、クリエイティブモード、変えてはいけない所、元のブロックを掘る前に道具が壊れるとき。`mineAlso` で掘ったブロックでは、`onBreaking` は呼ばれません。

敵には、装備、力、名前を付けられます。`random()` は敵の UUID で決まるので、同じ敵なら同じ結果になります。

```java
equipment.onHostileSpawn(spawn -> {
    if (spawn.random().nextInt(100) == 0) {
        spawn.setName("entity.mymod.elite");
        spawn.addBonus(new EquipmentBonus(BonusKind.MAX_HEALTH, 20));
        spawn.setEquipment(EquipmentSlot.MAIN_HAND, sword, true); // true なら、倒すと必ず落とす
    }
});
```

- MOD を入れる前からいた敵も、次に読み込まれたときに 1 回だけ来ます。湧き出し機やコマンドで出した敵も来ます。
- 1.12.2 では、付けた名前がサーバーの言語（ふつうは英語）になります。

## エンチャント

`modules` に `equipment` と `enchantments` を足し、`ctx.module(Enchantments.class)` で使います。

```java
Handle<CrossEnchantment> warm = ctx.module(Enchantments.class).enchantment("warm",
        EnchantmentDef.create(EquipmentKind.SWORD, EquipmentKind.AXE).maxLevel(3).rarity(EnchantmentRarity.RARE).cost(15, 9));
equipment.onStrike(strike -> {
    int level = warm.get().level(strike.stack());
    // 効き目は、段を読んで自分で書く
});
```

- エンチャントの台、本、金床、村人の取引に、バニラのふつうのエンチャントと同じように出ます。
- `cost(段 1 の下限, 1 段ごとに足す分)` は、台で出るのに要る強さです。上限は、下限 + 30 です（1.14.2 だけは、ゲームに上限がありません）。
- 名前の翻訳キーは `enchantment.<MOD ID>.<名前>` です。
- コマンドでは、定義の最大より大きい段が付くことがあります。効き目を計算するときに、上限を決めてください。
- 種類が 1 つも無いか、段（1 から 5）と強さ（段 1 は 1 から 100、足す分は 0 から 100）が範囲の外だと、起動のときに止めます（CF2112）。
- 1.21 からは、前提MODが起動中に作るデータパックで足します。データパックで、値を変えられます。

## チェストの戦利品

`modules` に `loot` を足し、`ctx.module(Loot.class)` で使います。

```java
ctx.module(Loot.class).onChestLoot(chest -> {
    if (chest.table().path().equals("chests/simple_dungeon") && chest.random().nextInt(10) == 0) {
        chest.add(coin.get().stack(3));
    }
});
```

- 名前が `chests/` で始まる表が対象です。ほかの MOD のチェストも入ります。釣り、敵、ブロックは入りません。
- 足せるのは、処理 1 回につき 1 スタックです。元の中身は変えられません。
- 1.12.2 では、ワールドのフォルダで差し替えた表に足せません。1.14.3 から 1.16.4 までは、データパックで差し替えた表と、ほかの MOD の表に足せません。

## 持ち主ごとのデータ

`modules` に `world-data` を足すと、プレイヤーの UUID ごとの値をワールドに保存できます。持ち主が居なくても読み書きでき、どの次元からも同じ値が見えます。

```java
points = ctx.module(WorldData.class).perOwner("points", DataType.INT, 0);
// サーバー側の処理の中で
points.set(use.world(), owner, points.get(use.world(), owner) + 1);
```

- 名前（`points`）は保存に使います。公開したあとに変えると、値が既定値に戻ります。
- サーバーのメインスレッドの外か、クライアント側のワールドで使うと、例外になります（CF2205）。
- 保存した内容が読めないときは、読めない値だけを既定値にし、ログに CF2402 の警告を出します。

チャンクごとの値は `perChunk` です。次元が違えば別の値になります。読み込まれていないチャンクでも使え、チャンクは読み込みません。

```java
heat = ctx.module(WorldData.class).perChunk("heat", DataType.INT, 0);
// サーバー側の処理の中で。位置は、チャンクの中のどこでも同じ
heat.set(world, pos, heat.get(world, pos) + 1);
```

- 既定値を入れると、記録を消します。使わなくなったチャンクは、既定値に戻すと保存が増えません。
- ほかの決まりは、持ち主ごとのデータと同じです。同じ名前を `perOwner` と `perChunk` の両方には使えません。

## 値の表

`modules` に `values` を足すと、アイテムと生き物に、名前の付いた数を割り当てた表を使えます。燃える時間、溶かして得られる量などに使います。

```java
worth = ctx.module(Values.class).table("worth", "heat", "life");
// サーバー側の処理の中で
int heat = worth.item(use.world(), use.stack().itemId()).map(row -> row.values().get("heat")).orElse(0);
```

中身は `src/common/resources/crossforge/values/worth.json` に書きます。

```json
{
  "items": [
    { "item": "cf:coal", "values": { "heat": 8 } },
    { "item": ["cf:sand", "cf:red_sand"], "values": { "heat": 1 } },
    { "item": "cf:logs", "values": { "heat": 4, "life": 8 } }
  ],
  "living": [
    { "living": "cf:chicken", "values": { "life": 4 } }
  ]
}
```

- `item` は、レシピの素材と同じ書き方です。候補は 16 個まで並べられます。ID で書いた行が、総称で書いた行より先に使われます。生き物は `CrossLiving.typeId()` で引きます。
- 値は 0 から 10,000 の整数です。書いていない名前の値は 0 になります。
- `ValueRow.name()` は、行の初めの候補を `cf:` のまま返します。どのバージョンでも同じなので、保存に使えます。公開したあとは、初めの候補を変えないでください。
- 表はサーバーにしかありません。クライアント側のワールドで引くと、いつも空です。
- 書き方の誤りは、ビルドの時点で止めます（CF1309）。Java で宣言していない名前と、ファイルの無い表は、ワールドを読み込むときに止めます（CF2401）。
- データパックの `data/<MOD ID>/crossforge2_recipe/values/<表の名前>.json` で、表をファイルごと置き換えられます（1.12.2 を除く）。機械のレシピの名前は、`values/` からは始められません。

## プレイヤーに保存するデータ

`modules` に `modern` を足すと、プレイヤーに保存するデータ（Data Attachment）を使えます。API 1 では 1.12.2 で使えなかったので、この名前のモジュールに分けてあります。

```java
mana = ctx.module(Attachments.class).player("mana",
        AttachmentDef.create(DataType.INT, 20).keepOnDeath());
// イベントの中で
if (!use.isClientWorld()) {
    mana.set(use.player(), mana.get(use.player()) - 1);
}
```

`keepOnDeath()` を付けると、死んで復活しても値が残ります。値はサーバー側にだけあります。クライアントで使う場合は、`networking` で送ります。

## リソース

`src/common/resources/crossforge/` に置きます。ターゲットごとの形式には、CrossForge が変換します。JSON は UTF-8 で保存します。`.` で始まるファイルとフォルダ（`.DS_Store` など）と、`Thumbs.db`、`desktop.ini` は読み飛ばします。

| 置き場所 | 内容 |
| --- | --- |
| `lang/<言語>.json` | 翻訳。キーは `item.<MOD ID>.<名前>`、`block.<MOD ID>.<名前>`、`fluid.<MOD ID>.<名前>`。名前の `/` は `.` にする |
| `textures/item/*.png`、`textures/block/*.png` | 画像 |
| `models/item/*.json` | アイテムのモデル |
| `models/block/*.json` | ブロックのモデル。ブロックのアイテムの見た目も、ここから作る |
| `blockstates/*.json` | 状態ごとのモデル。状態を持たないブロックには要らない |
| `recipes/*.json` | クラフト、かまど、機械のレシピ |
| `ores/*.json` | オーバーワールドにできる鉱石の塊 |
| `plants/*.json` | オーバーワールドの草の上に生える草花 |
| `sounds/*.json` | 登録した音声の内容 |

### モデル

```json
{ "type": "crossforge:handheld", "texture": "mymod:wand" }
```

| `type` | 見た目 |
| --- | --- |
| `crossforge:generated` | 平らなアイテム |
| `crossforge:handheld` | 手に持つ道具 |
| `crossforge:cube_all` | 全部の面が同じ画像のブロック（`models/block/` だけ） |
| `crossforge:cube` | 面ごとに画像を選べる立方体（`models/block/` だけ）。`textures` に書いた面（`north`、`south`、`west`、`east`、`up`、`down`）はその画像、残りの面は `texture` の画像 |
| `crossforge:boxes` | 箱を並べた形（`models/block/` だけ） |
| `crossforge:cross` | 画像 2 枚を、斜めに交わらせた草花（`models/block/` だけ）。`BlockMaterial.PLANT` のブロックに使う。画像の透明な所は透ける |

```json
{
  "type": "crossforge:boxes",
  "boxes": [
    { "from": [5, 0, 5], "to": [11, 16, 11], "texture": "mymod:pole" }
  ]
}
```

箱の座標は 0 から 16 です。箱ごとに、`crossforge:cube` と同じ `textures` も書けます。見た目だけのもので、当たり判定は立方体のままです。

アイテムのモデル（`crossforge:generated` と `crossforge:handheld`）では、`texture` の代わりに `layers` で、1 枚から 5 枚の画像を重ねられます。先に書いたものが下です。

```json
{ "type": "crossforge:handheld", "layers": ["mymod:pickaxe_handle", "mymod:pickaxe_head"] }
```

`ItemDef.colors` を書いたアイテムでは、層ごとに、同じ順番の色（`0xRRGGBB`）を掛けます。白黒の画像を、アイテムのデータで決めた色で塗るのに使います。色の数が足りない層は、画像のままです。`texture` で書いたモデルには、色は付きません。色を使えるターゲットは、Capability Matrix の `item.colors` の行にあります。

### 状態ごとのモデル

`blockstates/<ブロックの名前>.json` に書きます。`models` の `when` に合うものを、すべて重ねて表示します。

| 項目 | 内容 |
| --- | --- |
| `models` | `model` と、省ける `when` の一覧。`when` の値は `"true"`、`"3"`、`"north"` のように引用符で囲む |
| `rotate` | 省ける。北向きに作ったモデルを、状態の向きに回す。`{ "horizontal": "項目の名前" }` か `{ "direction": "項目の名前" }` |

例は [machines.md](machines.md#見た目) にあります。

### レシピ

クラフトの定形（`crossforge:shaped`）と不定形（`crossforge:shapeless`）、かまど（`crossforge:smelting`）が書けます。機械のレシピは[下](#機械のレシピ)にあります。

```json
{
  "type": "crossforge:shaped",
  "pattern": ["III", " S "],
  "key": { "I": "cf:ingots/iron", "S": "cf:stick" },
  "result": { "item": "mymod:wand", "count": 1 }
}
```

- `pattern` は 1 から 3 行で、どの行も同じ 1 から 3 文字の長さにします。空きのマスは空白で埋めます。
- `key` には記号を 1 つ以上書きます。記号は空白以外の 1 文字です。`pattern` に出る記号はすべて `key` に書き、`key` の記号はすべて `pattern` で使います。
- `count` は 1 から 64 の整数です。省略すると 1 になります。作るアイテムを 1 つの枠に重ねられる数（耐久を持つアイテムは 1、エンダーパールは 16 など）までにします。超えていると、起動時に止めます（CF2104）。1.21.5 までの Forge と、1.21.11 までの NeoForge では、ゲームの読み込み中に止めます。1.21.6 からの Forge と、26.1 からの NeoForge でバニラのアイテムを作るレシピは、サーバーの起動の直前（シングルプレイではワールドを開くとき）に止めます。このときは、番号と対処がクラッシュレポートの先頭に出ます。

不定形は、素材を並べるだけです。素材は 1 個から 9 個で、同じ素材を 2 個使うなら 2 回書きます。`result` の書き方は定形と同じです。

```json
{
  "type": "crossforge:shapeless",
  "ingredients": ["cf:dusts/copper", "cf:dusts/copper", "cf:dusts/tin"],
  "result": { "item": "mymod:bronze_dust", "count": 3 }
}
```

かまどは、素材 1 つから 1 個を作ります。`experience` は取り出したときの経験値で、0 から 100、省略すると 0 です。焼く時間はバニラと同じ 200 tick で、変えられません。溶鉱炉と燻製器では焼けません。

```json
{
  "type": "crossforge:smelting",
  "ingredient": "cf:ores/tin",
  "result": { "item": "mymod:tin_ingot" },
  "experience": 0.7
}
```

素材には、どれか 1 つでよい候補を配列で書けます。`key` の値、不定形の素材の 1 つ、かまどの `ingredient`、機械のレシピの `item` で使えます。

```json
{
  "type": "crossforge:smelting",
  "ingredient": ["cf:ores/iron", "cf:raw_materials/iron"],
  "result": { "item": "mymod:iron_plate" }
}
```

- 候補は 8 つまでで、同じものは 2 回書けません。
- そのターゲットに無い候補は外れます。原石（`cf:raw_materials/iron`、`gold`、`copper`）は 1.16.5 までに無いので、上のレシピは、そのターゲットでは鉱石だけになります。全部が無ければ、ビルドを止めます（CF1301）。
- 対応表に無い ID は、ほかの候補があっても、書き間違いとして止めます（CF1301）。
- 同じ素材のかまどのレシピがバニラにもあると、どちらが使われるかは決まりません。1.12.2 ではバニラのほうが残ります。上の例の鉄鉱石も、1.12.2 では鉄インゴットになります。

ゲームはこれに合わないレシピを読み込まないので、ビルドの時点で止めます（CF1303）。

### 機械のレシピ

`modules` に `recipes` を足します。例は [machines.md](machines.md#レシピで動く機械) にあります。

`ctx.module(Recipes.class)` の `kind(名前, RecipeKindDef)` で種類を決め、レシピは `recipes/` に置きます。`type` は `<MOD ID>:<種類の名前>` です。

```json
{
  "type": "mymod:crusher",
  "ingredients": [{ "item": "cf:ores/iron" }],
  "results": [
    { "item": "mymod:iron_dust", "count": 2 },
    { "item": "mymod:nickel_dust", "chance": 0.1 }
  ],
  "duration": 200,
  "energy": 20
}
```

- `ingredients` と `results` は、種類で決めた数まで並べられます。`count` は 1 から 64 で、省略すると 1 です。総称を書けるのは素材だけです。
- 素材 1 つは、枠 1 つから取ります。2 つの枠に分かれた素材は、合わせて数えません。
- 素材は個数だけ減ります。使ったあとに残る入れ物（バケツなど）は返りません。
- `chance` は、完成のたびにできる確率です。0 より大きく 1 以下で、省略すると必ずできます。
- `duration` は掛かる tick 数です。`energy` のような項目は、`RecipeKindDef.integer` で宣言した整数だけを書けます。
- `kind.get().find(be, io)` で、いまの素材に合うレシピを探します。`smelting()` は、バニラのかまどのレシピを同じ形で返します。`burnTime(スタック)` は、かまどの燃料として燃える tick 数です。燃料でなければ 0 です。燃料の枠から `extract` で 1 個減らして使います。溶岩バケツの空のバケツは返りません。サーバーの側で呼びます。`burnTime(ID)` は、データの付いていない 1 個で調べます。`smeltingResult(ワールド, スタック)` は、かまどで焼いた結果を、重なっている個数の分だけ返します。焼けないものと、結果が 1 つの枠に収まらないものは空です。`SlotsDef.create("fuel", 1).accept(0, item -> recipes.burnTime(item) > 0)` で、燃料だけが入る枠になります。
- 2 つ以上のレシピに合うときは、素材の種類が多いもの、同じなら ID の順で先のものを選びます。
- 書き方の誤りは、ビルドの時点で止めます（CF1303）。種類の名前、素材の数、項目の範囲が Java の定義と違えば、ワールドを読み込むときに止めます（CF2401）。1.12.2 では、ゲームの起動のときに止めます。番号と対処は、サーバーのログか、クライアントのログに出ます。
- ワールドのデータパックの `data/<MOD ID>/crossforge2_recipe/<レシピの名前>.json` で、レシピを足したり、同じ名前のものを替えたりできます。変えたら `/reload` で読み直します。書き方は上と同じですが、`cf:` は使えません。アイテムは `"item": "minecraft:sand"`、タグは `"tag": "c:ores/iron"` のように、そのターゲットの ID で書きます。候補は `"any": [{ "tag": "c:ores/iron" }, { "item": "minecraft:sand" }]` と書きます。誤りがあれば、そのレシピだけを使わずに、ログに CF2401 の警告を出します。1.12.2 では使えません（[違い](#1122-だけの違い)）。

液体を使うレシピは、`fluid_ingredients` と `fluid_results` に書きます。種類には `fluids(素材の数, 完成品の数)`、`MachineIo` には `tanks(タンク...)` を足します。

```json
{
  "type": "mymod:stone_making",
  "fluid_ingredients": [
    { "fluid": "cf:water", "amount": 1000, "consume": false },
    { "fluid": "cf:lava", "amount": 1000 }
  ],
  "results": [{ "item": "cf:stone" }],
  "duration": 40
}
```

- `amount` の単位は mB です。`fluid` に書けるのは、`cf:water`、`cf:lava` と、この MOD が登録した `<MOD ID>:<名前>` です。
- `"consume": false` を付けると、その量が入っていることだけを求め、減らしません。
- 液体の素材 1 つは、タンク 1 つから取ります。完成品は、`output()` を付けたタンクに入ります。
- 素材を何も使わないレシピは、`items(0, …)` と `fluids(0, …)` で、素材の数を 0 にした種類でだけ書けます。`items` を省くと 1 つずつ、`fluids` を省くと 0 です。
- 同じ素材から違うものを作るときは、種類を分けて、どちらを使うかを MOD が選びます。1 つの種類に書くと、いつも同じほうが選ばれます。

### 鉱石の塊

`ores/<名前>.json` に書くと、これから作るオーバーワールドのチャンクの石の中に、塊ができます。既にあるチャンクには増えません。

```json
{ "type": "crossforge:blob", "block": "mymod:tin_ore", "size": 8, "count": 10, "min_y": 0, "max_y": 63 }
```

| 項目 | 内容 |
| --- | --- |
| `block` | この MOD のブロック。状態の項目があれば、初めの値で置く |
| `size` | 塊 1 つのブロックの数。1 から 64 |
| `count` | 1 つのチャンクに作る塊の数。1 から 64 |
| `min_y`、`max_y` | 塊のできる高さ。0 から 127。塊は、この範囲の外にはみ出さない |

- 置き換えるのは石だけです。深層岩、土、空洞には置かないので、実際の数は `size` × `count` より少なくなります。
- 位置は、ワールドの種と鉱石の名前だけで決まります。同じ種なら、どのターゲットでも同じ場所を選びます。公開したあとにファイルの名前か値を変えると、既にあるチャンクとの境目で塊が切れます。
- 量は、データパックでは変えられません。
- 値の誤りは、ビルドの時点で止めます（CF1303）。

### 鉱脈

何種類かの鉱石が混ざった、大きくてまばらな塊です。同じ `ores/<名前>.json` に書きます。

```json
{ "type": "crossforge:vein", "spacing": 96, "chance": 0.5, "radius": 12, "thickness": 6, "density": 0.3,
  "min_y": 24, "max_y": 64, "blocks": [{ "block": "mymod:tin_ore", "weight": 5 }, { "block": "mymod:zinc_ore", "weight": 2 }] }
```

| 項目 | 内容 |
| --- | --- |
| `spacing` | この大きさの正方形の区画ごとに、多くて 1 つできる。16 から 1024 |
| `chance` | 1 つの区画にできる割合。0 より大きく 1 以下 |
| `radius`、`thickness` | 横に広がる長さと、いちばん厚い所の高さ。1 から 32 |
| `density` | 鉱脈の中の石のうち、鉱石に替わる割合。0 より大きく 1 以下 |
| `min_y`、`max_y` | できる高さ。0 から 127。`thickness` が収まるようにする |
| `blocks` | この MOD のブロックと、選ばれやすさ（1 から 1000）。16 個まで |

### 草花の群れ

`plants/<名前>.json` に書くと、これから作るオーバーワールドのチャンクの草ブロックの上に、草花が生えます。使えるターゲットは、Capability Matrix の `worldgen.plant` の行にあります。使えないターゲットのビルドは、CF1201 で止まります。

```json
{ "type": "crossforge:patch", "block": "mymod:amber_tuft", "chance": 0.1, "count": 8 }
```

| 項目 | 内容 |
| --- | --- |
| `block` | この MOD のブロック |
| `chance` | 1 つのチャンクに群れができる割合。0.000001 から 1 |
| `count` | 群れ 1 つで、置いてみる回数。1 から 32。同じ場所が選ばれるか、草ブロックが無いと、その分は減る |

- 草ブロックの上の空いた所なら、バイオームを選びません。高さ 127 より上には生えません。
- 位置は、ワールドの種と名前だけで決まります。`ores/` と同じ名前は付けられません。
- 値の誤りは、ビルドの時点で止めます（CF1303）。

### 生き物のモデル

`entity_models/<生き物の名前>.json` に書きます。画像は `textures/entity/<生き物の名前>/<画像の名前>.png` に置きます。

```json
{
  "texture_size": [64, 32],
  "textures": ["white", "brown"],
  "shadow": 0.3,
  "parts": [
    { "pivot": [0, 7, 0], "boxes": [{ "from": [-3, -3, -4], "to": [3, 3, 4], "uv": [0, 0] }] },
    { "pivot": [0, 9, -4], "motion": "look", "boxes": [{ "from": [-2, -1, -2], "to": [2, 5, 1], "uv": [0, 14] }] },
    { "pivot": [1.5, 4, 0], "motion": "walk", "phase": 0, "boxes": [{ "from": [-0.5, -4, 0], "to": [0.5, 0, 1], "uv": [28, 0] }] },
    { "pivot": [-1.5, 4, 0], "motion": "walk", "phase": 0.5, "boxes": [{ "from": [-0.5, -4, 0], "to": [0.5, 0, 1], "uv": [28, 0] }] }
  ]
}
```

| 項目 | 内容 |
| --- | --- |
| 座標 | 1/16 ブロック。足元の中心が 0、上が +Y、前が -Z。箱の座標は `pivot` から数える |
| `texture_size` | 画像の幅と高さ。画像は、この整数倍の大きさでもよい |
| `textures` | 使う画像の名前。`texturedBy` の値がここに無ければ、最初のものを使う |
| `shadow` | 影の半径（ブロック）。0 から 8 |
| `parts` | 32 個まで。`rotation` に、`pivot` の周りの角度（X、Y、Z）を書ける |
| `motion` | `look` は向いた方を見る。`walk` は歩くと前後に振れ、`phase`（0 から 1）でずらす。`flap` は空中で左右に振れる。`wing` は大きな翼で、地上では後ろへ畳み、空中ではゆっくり振る |
| `boxes` | 合わせて 128 個まで。大きさは 1 以上の整数 |
| `uv` | 箱の展開図の左上。並べ方はバニラの生き物と同じで、下の段が東、北、西、南、北の上が上の面、その右が下の面 |

誤りは、ビルドの時点で止めます（CF1307）。

### 生き物の自然の湧き

`spawns/<名前>.json` に書きます。

```json
{ "mob": "mymod:fowl", "habitat": "plains", "weight": 8, "min": 2, "max": 4 }
```

`habitat` は次の 3 つです。バイオームの見分け方は、Forge と NeoForge のタグか分類に任せます。

| `habitat` | 場所 | 出る地面 |
| --- | --- | --- |
| `plains` | 平原 | 草ブロック |
| `mountains` | 山 | 草ブロック、石、雪のブロック |
| `snowy` | 雪原 | 草ブロック、雪のブロック、氷、固めた氷 |

どれも、明るさ 9 以上の場所に出ます。1 つの生き物に、いくつ書いても構いません。地面は、書いた `habitat` のどれかに合えばよく、`rarity`（下）は、いちばん大きいものを使います。1.14.2 までは、バニラの決まりで、氷の上には出ません（固めた氷には出ます）。

`weight` は湧きやすさ（1 から 100。平原のニワトリは 10）、`min` と `max` は 1 度に出る数（1 から 8）です。めったに出さない生き物には `"rarity": 4` のように書きます（1 から 1,000。書かなければ 1）。選ばれた場所のうち、その数に 1 回だけ出ます。誤りは、ビルドの時点で止めます（CF1308）。

### 音声

バニラの音声を、別の名前で鳴らせます。自作の音声ファイルには未対応です。

```json
{ "type": "crossforge:alias", "sound": "cf:block.anvil.land" }
```

## バニラの要素の指定（cf: ID）

バニラのアイテムや音声は、バージョンによって ID が違います。レシピと音声では、26.2 の ID の `minecraft:` を `cf:` に替えて書きます。1.21.1 から 26.4.1 までの ID は 26.2 と同じです。のちのバージョンで ID が変わっても、同じ書き方で使えるようにするためです。素材の総称（タグ）は `cf:ingots/iron` のように書きます。

| 例 | 1.21.1 以降の ID |
| --- | --- |
| `cf:oak_planks` | `minecraft:oak_planks` |
| `cf:ingots/iron` | タグの `c:ingots/iron` |
| `cf:block.note_block.bell` | `minecraft:block.note_block.bell` |

使えるのは、すべてのバージョンにあるものです。一覧は配布物の `docs/content/` にあり、行の左端が書ける ID です。右側には、名前が違うターゲットだけが書いてあります。書き間違えると、近い ID を表示します。

この MOD のアイテムは `mymod:wand` のように指定します。

### 素材の総称

`tags("cf:ingots/tin")` で付けた総称は、ほかの MOD からも見えます。ほかの MOD のスズも、レシピの `cf:ingots/tin` で受け付けます。

- 対応表に無い材料も、`dusts/`、`gears/`、`gems/`、`ingots/`、`nuggets/`、`ores/`、`plates/`、`rods/`、`storage_blocks/` のあとに名前を続ければ書けます。
- バニラにもこの MOD にも当てはまるアイテムが無い総称をレシピで使うと、ビルドで警告します（CF1305）。ほかの MOD が付けていれば動くので、書き間違いでなければそのままで構いません。
- 使えない総称を `tags` に書くと、ビルドで止まります（CF1301）。文字列を組み立てて渡したときと、ブロックやアイテムなどの名前を渡したときは、起動時に止まります（CF2107）。

## ターゲットごとの差

- 差がある機能の一覧は [Capability Matrix](capability-matrix.md) にあります。
- クリエイティブタブは、同じ名前のバニラのタブに並びます。1.19.2 までは区分が古いので、近いタブに並びます。

### 1.16.1 から 1.16.5 の違い

- ブロックやアイテムに `tags` で付けた、バニラに無い総称をレシピで使うと、サーバーの起動のとき、ログに `Unknown item tag` のエラーが 1 度出ます。Forge が、総称を渡す前に 1 度レシピを読むためです。すぐあとの読み直しで読み込まれるので、そのままで構いません。

### 1.13.2 から 1.14.4 の違い

- 使用の結果の `CONSUME` は `SUCCESS` と同じで、腕を振ります。ブロックでは、`FAIL` は `PASS` と同じです。
- 1.13.2、1.14.2、1.14.3 の Forge には、液体のしくみがありません。液体をやり取りできるのは、CrossForge で作った MOD のブロックとバケツの間だけです。ほかの MOD の配管やタンクとはつながりません。
- 1.13.2 には総称の一部がありません。レシピに書いた総称がそのターゲットに無ければ、ビルドが知らせます（CF1301）。

### 1.12.2 だけの違い

- ブロックの状態は、項目を足した順に 16 通りまでがブロックの番号（メタデータ）に、残りがブロックエンティティに保存されます。公開したあとに項目の順を変えると、置いてあるブロックの状態が変わります。明るさ（`light`）も、ブロックの番号に入る項目だけで決まります。
- 使用の結果の `CONSUME` は `SUCCESS` と同じで、腕を振ります。ブロックでは、`FAIL` は `PASS` と同じです。
- 番号で種類を分けているアイテムの `itemId()` は、`minecraft:planks/2`（シラカバの板材）のように、番号を後ろに付けた形です。番号が 0 なら付きません。
- 総称は鉱石辞書の名前になります。バニラのアイテムが入っていない総称もあり、レシピに書くと警告が出ます（CF1305）。染料の総称（`cf:dyes/black` など）には、イカスミや骨粉も含まれます。
- 機械のレシピは、起動のときに MOD の JAR から読むだけです。データパックが無いので、サーバーの管理者は変えられません（`recipe.machine.datapack` が `unsupported`）。
- 鉱石辞書に、種類をまとめて 1 つで登録されているアイテムは、クリエイティブの一覧に出る種類だけが、機械のレシピの総称に合います。
- かまどのレシピに ID と時間が無いので、`smelting()` で見つかるレシピの `id()` は完成品の ID、`duration()` は 200 になります。
- 爆発で壊れたブロックは、爆発の大きさ分の 1（TNT なら 4 分の 1）の確率でしか落ちません。落ちなければ、`keptOnItem()` を付けた中身も消えます。Forge 1.13.2 も同じです。
- 翻訳の値に改行は書けません（CF1303）。

## コマンド

どのコマンドも MOD のフォルダで実行します。別の場所から実行するときは、`--project <MOD のフォルダ>` を付けます。

| コマンド | すること |
| --- | --- |
| `crossforge build` | 検査し、ターゲットごとの JAR を `build/crossforge/` に作る。`report.json` に、使った機能と警告も書く。`--target neoforge-26.2` のように付けると、そのターゲットだけを作り、ほかの JAR は残す |
| `crossforge sync` | `crossforge.toml` とリソースから、`.crossforge/` を作り直す |
| `crossforge ide` | IntelliJ IDEA 用のファイルを作る |
| `crossforge xref <名前>` | 1.12.2 のクラスやメソッドが、26.2 ではどれに当たるかの候補を表示する |

`xref` は、Minecraft 本体のコードを読み比べる人のための検索です。MOD のビルドには要りません。対応表のデータは同梱していないので、初めて使うときに `crossforge xref --download` で配布元から取得します（約 55 MB）。候補には必ず根拠と信頼度が付きます。名前が対応していても、意味が同じとは限りません。

## 配布するとき

MOD の JAR は CrossForge を含みません。配布ページで、同じターゲットの CrossForge 2 のランタイム（MOD ID は `crossforge2`）を前提MOD に指定してください。入っていなければ、ゲームの起動時にローダーが不足を知らせます。

Forge 1.20.6 と 1.21 で遊ぶ人には、サーバーとクライアントに、同じ CrossForge 製の MOD を入れるように伝えてください。違うと、つながったあとで、アイテムのデータを読めずに切断されることがあります。クライアントの記録には、`container_set_slot` の `larger than I expected, found 13 bytes extra`（数は場合によって違う）のような例外が出ます。Forge は、つなぐときにこの違いを知らせません。ほかのバージョンの Forge と、NeoForge では起きません。

## いまの API でできないこと

文字の入力欄のある GUI、動物のほかの生き物の追加（敵、乗り物など）、弓と鎧、光線と生き物のほかの独自の描画、鉱石の塊と鉱脈のほかのワールド生成、設定ファイル、右クリック以外のイベント、溶鉱炉などのレシピ、自作の音声ファイル、ターゲットごとの固有コードです。

作りたいものがここに当たる場合は、[trial.md](trial.md) の方法で教えてください。次の版で何を優先するかの材料になります。
