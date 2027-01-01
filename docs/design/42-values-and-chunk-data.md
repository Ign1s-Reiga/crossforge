# 42. 値の表と、チャンクごとの値

> **実装の状況**
>
> - 値の表（`crossforge2-values`）、`WorldData.perChunk`、`CrossWorld.gameTime` を作った（2026-12-27）。偽のゲームで動かす単体テストを通した。
> - `tck` と `tckNetwork` は、71 ターゲットすべてで合格した（[25 章](25-all-versions.md) の「検査の結果」）。

アイテムと生き物に数を割り当てる表、チャンクごとに保存する値、戻らない時刻の API を決める。

## 決めたこと

| 論点 | 決定 | 理由 |
| --- | --- | --- |
| 見ている生き物 | **足さない。** `Entities.onItemUse` を使う | 右クリックした相手がそのまま渡る |
| 見ている落ちた物 | **足さない。** `droppedItems` と `pointInSight` を MOD で組み合わせる（20 行ほど。書いて `javac` を通した） | 使う MOD が 1 本だけ |
| 値の表 | 新しいモジュール `values`。表は中立の JSON。**backend は変えない** | レシピの読み込みに乗せられる |
| チャンクごとの値 | `WorldData.perChunk`。`perOwner` と同じ保存に入れる | 保存のファイル、時期、版ごとの読み書きを使い回せる |
| チャンクごとの値で backend を変えずに済むか | **済まない。1 つだけ足す。** `WorldDataBackend.dimension(world)` | 保存は全次元で 1 つ。いまの API と SPI には、次元の名前を返すものが 1 つも無い |
| 時刻 | `CrossWorld.gameTime()` を足す | `dayTime()` は `/time set` で戻り、`doDaylightCycle` を切ると止まる。たった時間を計るのに使えない |

`gameTime()` は、チャンクごとの値を時間で変えるために要る。[26 章](26-machines-api.md) に案があった。

## 値の表

### 公開 API（`crossforge2-values`。`core` の上だけに置く）

```java
package net.reiga7953.crossforge2.api.values;

/** ctx.module(Values.class) */
public interface Values {
    /** @param names 行に書いてよい値の名前。書いていない値は 0 */
    @Requires("values.table")
    ValueTable table(String path, String... names);
}

public interface ValueTable {
    Id id();
    /** CrossItemStack.itemId() の形で引く。サーバー側のワールドでなければ空 */
    Optional<ValueRow> item(CrossWorld world, Id item);
    /** CrossLiving.typeId() の形で引く */
    Optional<ValueRow> living(CrossWorld world, Id type);
}

/**
 * @param name   行の名前。JSON の初めの候補で、cf: のまま。どの版でも同じなので、保存に使える
 * @param values 宣言した名前の全部
 */
public record ValueRow(Id name, Map<String, Integer> values) {}
```

- アイテムと生き物を分けるのは、`cf:chicken` のように同じ名前が両方にあるため。
- `CrossWorld` を取るのは、表がサーバーにしか無いため。アイテムの説明（クライアント）から引くと、一人用では動きサーバーでは動かない、という誤りになる。クライアント側では常に空にして、初めから気付けるようにする。
- `Handle` は返さない。`OwnerData` と同じく、ゲームに登録するものではない。

### JSON

`src/common/resources/crossforge/values/elements.json`。1 つの表に 1 つのファイル。

```json
{
  "items": [
    { "item": "cf:blaze_powder", "values": { "heat": 10, "light": 2 } },
    { "item": ["cf:sand", "cf:red_sand"], "values": { "earth": 2, "wind": 1 } },
    { "item": "cf:logs", "values": { "earth": 2, "life": 8 } }
  ],
  "living": [
    { "living": "cf:chicken", "values": { "wind": 2, "life": 4 } }
  ]
}
```

| 決まり | 中身 |
| --- | --- |
| `item` | レシピの素材と同じ書き方。1 つ、総称、候補の配列。総称にも `#` は付けない。読む処理も同じもの（`Recipes.candidates`）を使う |
| 引く順 | ID で書いた行が、総称で書いた行より先。どちらも同じなら、先に書いた行 |
| 誤り | 同じ ID を 2 回書く、同じ名前の行が 2 つある、値が 0 から 10,000 の整数でない |
| 行の名前 | 初めの候補。公開したあとは、初めの候補を変えない（保存した「調べた物」が消える） |
| その版に無い物 | 使える候補だけを残す。全部が無ければ CF1301 で止める（レシピと同じ） |
| 上書き | データパックはファイルごと置き換える。行だけを足す書き方は作らない |

### 読み込み（いまのレシピの道をそのまま使う）

1. 生成器が、ターゲットの ID とタグに直して `data/<MOD ID>/crossforge2_recipe/values/elements.json` に書く。中身は `{"type": "crossforge2:values", "items": [{"name": "cf:sand", ...}], "living": [...]}`。
2. backend は、このフォルダの JSON を全部集めて `reloadRecipes` に渡している。71 ターゲットの全部で済んでいるので、**何も変えない**。`/reload`、タグが新しくなってから読むこと、MOD の JAR かデータパックかの見分けも、そのまま付いてくる。
3. 共通部の `RecipeTable` が `type` を見て、`crossforge2:values` を値の表の読み取りに回す。タグは `RecipeBackend.itemsInTag` で開き、`Map<Id, ValueRow>` にする。レシピの表と一緒に丸ごと差し替える。

アイテム 64 行と生き物 15 行の表は、直したあとの JSON で約 7.5 KB だった。1 ファイルの上限の 64 KiB に対して余裕がある。

ファイルの場所が「レシピ」のフォルダになるのは、見た目が少し悪い。別のフォルダにすると、読み込みの登録を全 backend に足すことになるので、選ばない。レシピの側で `values/` から始まる名前を使えなくする（CF1309）。

### 版ごとの違い

| 範囲 | 違い | 扱い |
| --- | --- | --- |
| 1.12.2 | タグが無い | 総称は鉱石辞書の名前になる（`itemsInTag` が `ore:` を開く。いまある） |
| 1.12.2 | データパックが無い | 表は起動時に 1 回読む。変えられない（`recipe.machine.datapack` と同じ） |
| 1.12.2 | アイテムの種類が ID に付く（`minecraft:stone/1`） | `itemId()` と `itemsInTag` が、もう同じ形を返す |
| 1.13.2 以降 | 無い | |

## チャンクごとの値

### 公開 API（`crossforge2-world-data` に足す）

```java
public interface WorldData {
    /** チャンクごとに 1 つずつ値を持つデータ。次元が違えば別の値になる。 */
    @Requires("world-data.chunk")
    <T> ChunkData<T> perChunk(String path, DataType<T> type, T defaultValue);
}

public interface ChunkData<T> {
    Id id();
    /** pos のあるチャンクの値。チャンクを読み込まず、読み込まれていなくても使える */
    T get(CrossWorld world, BlockPosition pos);
    /** 既定値を入れると、記録を消す */
    void set(CrossWorld world, BlockPosition pos, T value);
}
```

`CrossWorld` には次を足す（Capability は `world.time`）。

```java
/** ワールドが動いた tick の数。戻らず、/time の影響を受けない。どの次元でも同じ値。 */
@Requires("world.time")
long gameTime();
```

- 引数は、いまある `BlockPosition`。チャンクの座標の型は足さない。隣のチャンクは x か z に 16 を足して渡す。
- 値は `DataType` の 4 種類（INT、LONG、STRING、BOOL）。
- **既定値を入れたら記録を消す。** 触ったチャンクが増え続けるのを抑えるための決まり。`OwnerData` は変えない。

### SPI

```java
public interface WorldDataBackend {
    Optional<WorldDataCore> find(CrossWorld world, Function<Runnable, WorldDataCore> create);
    /** この次元の名前。版が変わっても同じ文字列を返す。例: minecraft:overworld */
    String dimension(CrossWorld world);
}
```

`SPI_LEVEL` はいま 6。[38 章](38-gear.md)の 7 と同じ版で出すなら、まとめて 1 つ上げればよい。

### 保存の形

いまの `crossforge2_owners`（26.1 からは `crossforge2:owners`）に入れる。

```
{ "mymod:points": { "<UUID>": 12 },
  "mymod:field":  { "minecraft:overworld": { "12,-3": 5242920 } } }
```

- 名前はデータの ID、次元、`<チャンクの x>,<チャンクの z>`。
- 1 つの ID を `perOwner` と `perChunk` の両方に使えない。登録の名前を同じ組（`ownerdata`）で取って、CF2101 から 2103 で止める。
- 値が読めないときは、その 1 つだけを捨てて CF2402。次元やチャンクの名前が形に合わないときも同じ。
- この機能の無い前の前提MODに戻しても、壊れない。登録していない ID は、読んだまま書き戻している（`OwnerValues` の `unknown`）。
- 既定値でない記録は、離れたチャンクの分も残る。1 件は 40 バイトほどで、1 万チャンクで 400 KB ほど（計算だけの見込み）。

チャンクの保存そのものに入れる案は選ばない。Forge は Capability、NeoForge は Attachment で書き方が分かれ、1.12.2 から 26.4 までの全部の実装が要る。読み込まれていない隣のチャンクにも書けない。

### 版ごとの違い

`PlatformWorldData` は 5 つのファイル。次元の取り方は、`WorldData` の実装とは別に、TCK の `TckVersion.dimension` がもう使っている書き方。

| 範囲 | `dimension(world)` | 直す所 |
| --- | --- | --- |
| 1.12.2 | `world.provider.getDimension()` の整数。0、-1、1 を `minecraft:overworld`、`the_nether`、`the_end` に、ほかは `dim/<番号>` に直す | `forge/1.12.2` |
| 1.13.2 | `DimensionType.func_212678_a(level.getDimension().getType())` | `forge/1.13.2` |
| 1.14.2 から 1.15.2 | `DimensionType.getKey(level.getDimension().getType())` | `forge/1.14.2-1.16.1` の `LoaderHooks`（3 つに分かれている）|
| 1.16.1 | `level.func_234923_W_().func_240901_a_()` | 同上 |
| 1.16.2 から 1.16.5 | `level.dimension().location()` | `forge/1.16.2-1.16.5` |
| 1.17.1 以降（Forge と NeoForge） | `Locations.id(level.dimension())` | `minecraft/1.17.1+`。`Locations` の `1.17.1-1.20.6` にだけ、`ResourceKey` を取るメソッドが無いので足す |

`gameTime()` は `PlatformWorld` の 5 ファイルに足す。1.12.2 は `getTotalWorldTime()`、1.13.2 以降は全部 `getGameTime()`。名前は全ターゲットのソースで確かめた。ネザーなどで、オーバーワールドの値がそのまま返ることも、1.12.2、1.16.5、26.2、26.4.1 で確かめた。

## Capability と診断

| 名前 | 状態 | 説明 |
| --- | --- | --- |
| `values.table` | `"*" = emulated` | 共通部がレシピの道で読む。データパックで変えられるかは `recipe.machine.datapack` と同じ |
| `world-data.chunk` | `"*" = native` | |
| `world.time` | `"*" = native` | |

| 番号 | いつ | 何が |
| --- | --- | --- |
| CF1309（新しい） | ビルド時 | 値の表の誤り。知らない項目、同じ ID、同じ行の名前、値の範囲、`values/` から始まるレシピの名前。ファイルと、何行目の行かを出す |
| CF1301 | ビルド時 | そのターゲットに無いアイテム（いまの番号） |
| CF2401 | 実行時 | 登録していない表、宣言していない値の名前、登録したのにファイルが無い表。MOD の JAR なら止め、データパックなら警告して、その表を空にする（いまの番号。JAR の表は、同じ場所のファイルに隠れて届かないので戻せない） |
| CF2205、CF2402 | 実行時 | サーバーのメインスレッドの外から使った、保存を読めない（いまの番号） |

38 章が予約した CF2110 と CF2206 とは重ならない。

## 使うときに分かったこと

- **ブロックを、同じ ID でアイテムの行から引くとき。** `blockState(pos).block()` の ID を、そのままアイテムの ID として引ける。ただし、植えたニンジンやジャガイモ、壁の松明、敷いたレッドストーンのように、ブロックとアイテムで名前が違うものは見つからない。
- **1.12.2 で登録名を分け合うブロックは、同じ行に入れる。** ブロックからは登録名しか見えず、1.12.2 では、花崗岩を見ても石に見える。石の仲間 7 つ、土の仲間 3 つ、砂 2 つ、花、草がこれに当たる。原木や羊毛は、総称の 1 行で済む。
- 1.13.2 から 1.14.3 では、`cf:feathers`、`cf:strings`、`cf:bones`、`cf:sands` などの総称が使えない。羽根や糸は ID で書く。
- `droppedItems` は、いま拾える物だけを返す。投げてすぐの物は、2 秒ほど入らない。
- **`Entities.onItemUse` より先に、生き物の側が右クリックを使うことがある。** 1.12.2 と 26.4.1 のソースで、飼いならしたオオカミは先に座り、1.12.2 の村人は取引を開くことを見た。1.12.2 では、鞍を付けたブタも先に乗ることになる。
- **画面の値の関数は、画面が開いている間だけ、毎 tick サーバーで呼ばれる**（`SimpleScreenSession` で確かめた）。関数にはブロックエンティティだけが渡り、だれが見ているかは渡らない。「画面を閉じた」という知らせは API に無いので、1 人だけに使わせる画面は、使っている人の UUID を `CacheKey` に覚え、関数が呼ばれなくなったことで閉じたと見なす。ボタンの処理でも、その人かどうかを調べる。

## 検査

### 単体テスト（ゲーム無し）

| 対象 | 中身 |
| --- | --- |
| 生成器 | 値の表の JSON が、1.12.2 と新しいターゲットの期待値と同じ。CF1309 と CF1301 |
| 共通部 | ID の行が総称より先。`/reload` で差し替わる。壊れたデータパックの表は空になり、ほかの表とレシピは残る。登録したのにファイルが無ければ CF2401 |
| `perChunk` | 保存して読むと同じ。次元と負の座標が混ざらない。既定値で記録が消える。形の違う名前だけ CF2402。登録していない ID が残る |

### `showyard`（全ターゲット）

- `perChunk` に書き、別の次元の同じ座標が既定値のままなこと、再起動のあとも残ること。
- `gameTime()` が増え、`/time set` で変わらないこと。
- 小さい値の表で、ID、総称、候補の配列、生き物を 1 つずつ引く。

## 行数の見立て

共通のコードと検査の、空行を含む行数の推測。

| 部分 | 行数 |
| --- | --- |
| 値の表: API 60、生成器 110、共通部 150、試験 200 | 520 |
| チャンクごとの値と `gameTime`: API 30、共通部 110、backend 60、試験 130 | 330 |

## 作る順番

| 段 | 中身 | 終わりの条件 |
| --- | --- | --- |
| 1 | チャンクごとの値と `gameTime`。5 つの `PlatformWorldData` と `PlatformWorld`、`Locations`、`LoaderHooks` | `tckmachines` が 1.12.2、1.13.2、1.15.2、1.16.1、1.16.5、1.20.1、1.21.1、26.4.1 で通る |
| 2 | 値の表。生成器と共通部だけ | 同じ 8 ターゲットで引ける |
| 3 | 71 ターゲット | 全部の `tck` |

1 と 2 は互いに触らないので、2 人で同時にできる。

ほかの計画とぶつかるファイル: `CrossWorld`、`PlatformWorld`（5 つ）、`CrossForgeBackend.SPI_LEVEL`、`api/api-2.0.txt`、`api-2.0.toml`、`capability-matrix.md`、`reference.md`、`settings.gradle.kts`、`15-diagnostics.md`。38 章の作業とは、`SPI_LEVEL`、記録、表の 3 つで重なる。どれも足すだけの変更。

## 危ない点

1. **1.12.2 のブロックの種類。** 見分けられないものを、「同じ行に入れる」という表の決まりで隠しているだけ。データパックの無い 1.12.2 では、利用者も直せない。行を足すときに決まりを忘れると、1.12.2 だけ結果が変わる。
2. **画面が閉じたことの判断。** 値の関数が呼ばれなくなったことに頼っている。画面の実装が、開いている間も呼ばない形に変わると、2 人が同時に使えてしまう。

## 選んだ形

どれも左の列で作った。**値の表を API にすることと、チャンクごとの値の置き場所は、この形で確定した（2027-01-01）。** ほかの行は、2.0.0 のあとでも、いまの形を壊さずに変えられる。

| 論点 | 選んだ形 | ほかの案 | 理由 |
| --- | --- | --- | --- |
| 値の表を API にするか | する | Java の表で書く。`vanillaItem("cf:…")` で ID は引けるので、MOD だけでも作れる | ほかの MOD の木材を総称で受けられる。遊ぶ人がデータパックで直せる |
| 表への足し方 | ファイルごと置き換え | 行だけを足せる、ほかの MOD から足せる | 使う人がまだいない。あとから足しても、いまの形は壊れない |
| チャンクごとの値の置き場所 | いまの 1 つの保存ファイル | 次元ごとに分ける | 同じ保存の道で済む。数万チャンクを書く MOD が出たら見直す |
| 1.12.2 のブロック | 同じ行に入れる | ブロックからアイテムを引く API を足す（全 backend） | 1.12.2 だけのために、全部の実装を増やさない |
| 画面の値 | だれが見ているかを渡さない | 人ごとに値を渡す画面の API | 1 つのブロックを 1 人だけに使わせれば済む |

## 省いたもの、確かめていないもの

**省いたもの**

- 置いた物を、ブロックの上に描く API。
- チャンクの値の一覧や、全部を消す API。使う MOD が無い。
- 作業台のレシピを、人ごとに止めること。落ちている物を、だれが投げたかを知ること。

**確かめたこと**

- ID と総称の対応（スクリプト）。新しい型と `WorldDataBackend` への追加が、いまの `api/` と `spi/` のソースと一緒に JDK 17 で通ること。
- `getGameTime` と `dimension()` の名前（全ターゲットのソース）。次元の名前の取り方（1.13.2 から 1.16.5 は、いまの TCK のコードにある）。1.12.2 の `provider.getDimension()`。
- backend がレシピのフォルダを全部渡すこと、登録していない ID を書き戻すこと、画面の値の関数が開いている間だけ呼ばれること（ソース）。

**推測、確かめていないもの**

- 行数の見立ては推測。
