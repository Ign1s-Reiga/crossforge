# リファレンス

API 2.0（開発版）で書ける内容の一覧です。API 1 から変わったところは [migration.md](migration.md) にあります。Java の型の詳しい説明は、配布物の `docs/api/index.html`（Javadoc）にあります。

## crossforge.toml

| 項目 | 内容 |
| --- | --- |
| `mod.id` | MOD ID。小文字で始まる、小文字、数字、アンダースコア。2 文字以上。`cf`、`crossforge`、`crossforge2`、`minecraft`、`mcp`、`fml`、`forge`、`neoforge` は使えない |
| `mod.name` | 表示名 |
| `mod.version` | MOD の版 |
| `mod.entrypoint` | `ModInitializer` を実装したクラス。パッケージを含めて書く |
| `mod.license` | MOD のライセンス |
| `crossforge.api` | 使う API の版。`"2.0"`。API 1（`"1.0"`、`"1.1"`）の MOD は CrossForge 1.x でビルドする |
| `crossforge.modules` | 使う API モジュール。`core`、`item-data`、`events`、`registry`、`networking`、`modern` |
| `targets."forge-1.19.2"` | `forge` に Forge の版を書く。例: `43.5.2` |
| `targets."forge-1.19.4"` | `forge` に Forge の版を書く。例: `45.4.5` |
| `targets."neoforge-1.21.1"` | `neoforge` に NeoForge の版を書く。例: `21.1.268` |
| `targets."neoforge-26.2"` | `neoforge` に NeoForge の版を書く |

書いたターゲットの JAR だけを作ります。`crossforge.toml` は UTF-8 で保存します。BOM は付いていても構いません。

## 共通コードの決まり

- Java 17 の文法と標準ライブラリだけを使います。
- Minecraft、Forge、NeoForge のクラスは使えません。リフレクションで名前を書いても、ビルドで止まります（CF1101）。
- `use.stack()`、`use.player()`、`use.world()` で得たものは、そのイベントの中だけで使えます。フィールドに残さず、必要な値だけを取り出してください。
- `onUse` の処理は、クライアント側とサーバー側の両方で呼ばれます。状態を変えるのは `use.isClientWorld()` が false のときだけにします。
- API のインターフェースのうち、MOD が実装してよいのは `ModInitializer`、`ItemUseHandler`、`BlockUseHandler`、`MessageHandler`、`MessageCodec` だけです。ほかは、あとの版でメソッドが増えることがあります。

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
| `creativeTab(tab)` | クリエイティブタブ。バニラの 10 のタブ（`BUILDING_BLOCKS`、`COLORED_BLOCKS`、`NATURAL_BLOCKS`、`FUNCTIONAL_BLOCKS`、`REDSTONE_BLOCKS`、`TOOLS_AND_UTILITIES`、`COMBAT`、`FOOD_AND_DRINKS`、`INGREDIENTS`、`SPAWN_EGGS`）のどれか | `INGREDIENTS` |
| `onUse(handler)` | 右クリックしたときの処理 | 何もしない |

### ブロック

状態を持たない立方体だけを作れます。壊すと自分自身を 1 個落とします。

| 設定 | 内容 | 指定しない場合 |
| --- | --- | --- |
| `create(material)` | 材質。`STONE`、`METAL`、`WOOD`、`DIRT`。地図の色と音符ブロックの音色を決め、下の 3 つの初めの値にもなる | 必須 |
| `sound(sound)` | 置いたり壊したりしたときの音。`STONE`、`METAL`、`WOOD`、`GRAVEL`、`GRASS`、`SAND`、`GLASS`、`WOOL` | 材質で決まる |
| `tool(type)` | 速く掘れる道具。`PICKAXE`、`AXE`、`SHOVEL`、`HOE` | 材質で決まる |
| `requiresTool(true)` | `tool` の道具で壊したときだけ落とす | 材質で決まる |
| `toolTier(tier)` | 採るのに要る道具の等級。`STONE`、`IRON`、`DIAMOND`。指定すると `requiresTool(true)` にもなる | どの等級でも採れる |
| `strength(硬さ, 爆発耐性)` | 石は 1.5 と 6.0 | 石と同じ |
| `creativeTab(tab)` | クリエイティブタブ | `BUILDING_BLOCKS` |
| `onUse(handler)` | 右クリックされたときの処理 | 何もしない |

材質ごとの初めの値は次のとおりです。

| 材質 | 音 | 道具 | 道具が無いと落とさない |
| --- | --- | --- | --- |
| `STONE` | `STONE` | `PICKAXE` | はい |
| `METAL` | `METAL` | `PICKAXE` | はい |
| `WOOD` | `WOOD` | `AXE` | いいえ。溶岩で燃える |
| `DIRT` | `GRAVEL` | `SHOVEL` | いいえ |

ドロップ、採掘道具、道具の等級のタグは、ランタイムが自動で用意します。MOD やデータパックで上書きできます。

### 使用の結果

| 値 | 意味 |
| --- | --- |
| `SUCCESS` | 処理した。腕を振る |
| `CONSUME` | 処理したが、腕は振らない |
| `PASS` | 処理しなかった。ブロックなら、手に持ったアイテムの使用や設置に進む |
| `FAIL` | 処理に失敗した。ブロックでは `PASS` と同じ |

### ItemStack のデータ

```java
DataKey<Integer> uses = r.dataKey("uses", DataType.INT, 0);
// イベントの中で
use.stack().set(uses, use.stack().get(uses) + 1);
```

型は `INT`、`STRING`、`BOOL` です。文字列は UTF-8 で 32767 バイトまで保存できます。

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
| `lang/<言語>.json` | 翻訳。キーは `item.<MOD ID>.<名前>` と `block.<MOD ID>.<名前>`。名前の `/` は `.` にする |
| `textures/item/*.png`、`textures/block/*.png` | 画像 |
| `models/item/*.json` | アイテムのモデル |
| `models/block/*.json` | ブロックのモデル。ブロックのアイテムの見た目も、ここから作る |
| `recipes/*.json` | クラフトレシピ |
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

### レシピ

定形のクラフト（`crossforge:shaped`）だけに対応しています。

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
- `count` は 1 から 64 の整数です。省略すると 1 になります。作るアイテムを 1 つの枠に重ねられる数（耐久を持つアイテムは 1、エンダーパールは 16 など）までにします。超えていると、起動時に止めます（CF2104）。1.21.1 では、ゲームの読み込み中に止めます。26.2 でバニラのアイテムを作るレシピは、サーバーの起動の直前（シングルプレイではワールドを開くとき）に止めます。このときは、番号と対処がクラッシュレポートの先頭に出ます。

ゲームはこれに合わないレシピを読み込まないので、ビルドの時点で止めます（CF1303）。

### 音声

バニラの音声を、別の名前で鳴らせます。自作の音声ファイルには未対応です。

```json
{ "type": "crossforge:alias", "sound": "cf:block.anvil.land" }
```

## バニラの要素の指定（cf: ID）

バニラのアイテムや音声は、バージョンによって ID が違います。レシピと音声では、26.2 の ID の `minecraft:` を `cf:` に替えて書きます。1.21.1 の ID は 26.2 と同じです。のちのバージョンで ID が変わっても、同じ書き方で使えるようにするためです。素材の総称（タグ）は `cf:ingots/iron` のように書きます。

| 例 | 1.21.1 と 26.2 |
| --- | --- |
| `cf:oak_planks` | `minecraft:oak_planks` |
| `cf:ingots/iron` | タグの `c:ingots/iron` |
| `cf:block.note_block.bell` | `minecraft:block.note_block.bell` |

使えるのは、すべてのバージョンにあるものです。一覧は配布物の `docs/content/` にあります。書き間違えると、近い ID を表示します。

この MOD のアイテムは `mymod:wand` のように指定します。

## ターゲットごとの差

- 差がある機能の一覧は [Capability Matrix](capability-matrix.md) にあります。
- クリエイティブタブは、同じ名前のバニラのタブに並びます。

## コマンド

どのコマンドも MOD のフォルダで実行します。別の場所から実行するときは、`--project <MOD のフォルダ>` を付けます。

| コマンド | すること |
| --- | --- |
| `crossforge build` | 検査し、ターゲットごとの JAR を `build/crossforge/` に作る。`report.json` に、使った機能と警告も書く |
| `crossforge sync` | `crossforge.toml` とリソースから、`.crossforge/` を作り直す |
| `crossforge ide` | IntelliJ IDEA 用のファイルを作る |
| `crossforge xref <名前>` | 1.12.2 のクラスやメソッドが、26.2 ではどれに当たるかの候補を表示する |

`xref` は、Minecraft 本体のコードを読み比べる人のための検索です。MOD のビルドには要りません。対応表のデータは同梱していないので、初めて使うときに `crossforge xref --download` で配布元から取得します（約 55 MB）。候補には必ず根拠と信頼度が付きます。名前が対応していても、意味が同じとは限りません。

## 配布するとき

MOD の JAR は CrossForge を含みません。配布ページで、同じターゲットの CrossForge 2 のランタイム（MOD ID は `crossforge2`）を前提MOD に指定してください。入っていなければ、ゲームの起動時にローダーが不足を知らせます。

## いまの API でできないこと

向きなどの状態を持つブロック、ブロックエンティティ、インベントリ、GUI、エンティティ、独自の描画、ワールド生成、設定ファイル、右クリック以外のイベント、不定形レシピとかまどのレシピ、自作の音声ファイル、ターゲットごとの固有コードです。

作りたいものがここに当たる場合は、[trial.md](trial.md) の方法で教えてください。次の版で何を優先するかの材料になります。
