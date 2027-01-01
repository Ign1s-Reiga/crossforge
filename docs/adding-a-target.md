# ターゲットの追加

`neoforge-26.3` のような新しいターゲットを足すときに触る場所をまとめたものです。API（`api/`）、SPI（`runtime/crossforge2-spi`）、共通ランタイム（`runtime/crossforge2-runtime-common`）、CLI、検査器は変えません。ここを変えたくなったら、共通化の範囲を見直す合図です（[17 章](design/17-compatibility-policy.md)）。

## 手順

| 順 | 場所 | すること |
| --- | --- | --- |
| 1 | `gradle/targets.toml` | `[targets]` に、ターゲットの名前とローダーの版を 1 行足す。続けて規則（`[rules.…]`）を見て、合う範囲が無いものに行を足すか、範囲を広げる。範囲は `1.18-1.20.4`（両端を含む）、`26.1+`、`1.17.1` のどれかで書き、前に `neoforge ` のようにローダーを付けられる。合う規則が 0 個か 2 個以上ならエラーになる |
| 2 | `tooling/crossforge-capability-db` の `api-2.0.toml`（と、その後の版のファイル） | 各行の状態が、新しいターゲットでも正しいかを見る。違えば範囲を足すか分ける。合う状態が無い行があると、読み込みで止まる。直したら `writeMatrix` で公開用の表を作り直す |
| 3 | `tooling/crossforge-content-db` の `items.toml`、`blocks.toml`、`groups.toml`、`sounds.toml`、`entities.toml` | 既定の名前と違うものだけを、範囲で書く。存在しない要素は `{ unsupported = true }` と書く。書き忘れはビルドでは見つからず、`tck` が実際のレジストリと照合して見つける |
| 4 | `tooling/crossforge-generators` | 生成規則の組み合わせは、`targets.toml` の値から `TargetProfile` が作る。既存の値で表せないときだけ、値と `Generator` か `PlatformBuild.Toolchain` を新しく書く |
| 5 | `tooling/crossforge-generators/src/test/resources/golden` | 期待値を足し、`ProjectGeneratorTest` と `TargetsTest` の対象に加える |
| 6 | `runtime/platform` | `./gradlew -p runtime -Ptarget=<ターゲット> compileJava` を動かす。範囲がターゲットに合うフォルダのソースがすべて足されるので、止まったファイルだけを直す。途中から形が変わったファイルは、フォルダの範囲をそこで閉じ（`26.1+` から `26.1-26.3` に `git mv`）、新しい方を `26.4+` に置く。違う行が少なければ、違う行だけを小さなクラスに抜き出し、そのクラスだけを分ける。シンボルが無いと言われたクラスが別の範囲にあれば、写さずに、その範囲を広げられないかを先に試す |
| 7 | 同じフォルダの `tck/` | `compileTckJava` で同じように直す。`TckHost` の実装（`PlatformTck`）と、版で書き方が変わるところ（`TckVersion`）だけがターゲットに依存し、手順と期待値は共有なので書かない |

コンパイルが通っても、動作が同じとは限りません。`publish` と例の MOD のビルドのあとで `./gradlew -p runtime -Ptarget=<ターゲット> tck -Peula=true` を動かし、対応表の違いと挙動の違いを直します。`tckNetwork` も通れば、既存のターゲットと観測結果が一致しています。

`publish` からここまでは、`./gradlew :crossforge-tck-runner:run --args="--eula --targets <ターゲット>"` でまとめて動かせます。共有のソースの範囲を変えたら、`--targets 1.19.3-1.20.1` のように、その範囲のターゲットもすべて動かします。オプションは [25 章](design/25-all-versions.md) の「71 を回すコマンド」にあります。

### ソースを置く場所

- `platform/minecraft/` は Minecraft だけに触れるもの、`platform/forge/` と `platform/neoforge/` はローダーに触れるもの。`Player#getPersistentData` のように、ローダーが Minecraft のクラスに足したメソッドを使うものは、`import` に出なくてもローダーの側に置く。
- 範囲は `1.19.3-1.20.1`（両端を含む）、`26.1+`（以降すべて）、`1.19.4`（その版だけ）の 3 通り。上の端は、壊れると分かったところで閉じる。
- 1.13.2 と 1.14.2 の間、1.16.1 と 1.16.2 の間、1.16.5 と 1.17.1 の間は、名前の付け方が変わるのでまたがない。その名前に触れないファイルだけは、またいで共有できる（[25 章](design/25-all-versions.md)）。
- パッケージは `net.reiga7953.crossforge2.runtime.platform`。クラスの名前にローダーの名前を入れない。
- `mods.toml` と `pack.mcmeta` は、版の数字を `targets.toml` から埋めるひな形なので、ふつうは直さない。
- 新しい道具が要るときだけ、`rules.toolchain` の値と、同じ名前の `runtime/tools/<値>.gradle.kts` を足す。`common.gradle.kts` を apply し、Minecraft を用意するプラグインの設定と、サーバーとクライアントを起動する `runTck...` のタスクを書く。2 回目の起動には `-Dcrossforge.strict=true` を付ける。Forge のサーバーは `server.gradle.kts` が定義する。

## 古い Forge のターゲット

Forge の道具は、どの版も ForgeGradle 7（`runtime/tools/forgegradle.gradle.kts` と、生成器の `ForgeGradle`）です。NeoForge 1.20.1 だけは ModDevGradle の legacyforge（`moddev-legacy`）、1.20.2、1.20.3、1.20.5 は NeoGradle（`neogradle`）、ほかは ModDevGradle（`moddev`）を使います。生成器の `ForgeMod` は 1.13.2 から 26.4.1 まで、すべての Forge で使っています。版ごとに変えるところと落とし穴は、[25 章](design/25-all-versions.md) の「ForgeGradle 7 で Forge を足すとき」にあります。レシピの形とクリエイティブタブは版ごとに違います。

Java 17 より古い Java で動く Forge（1.17.1 まで）も、手順は同じです。`targets.toml` の `rules.java` に 8 か 16 と書けば、共通コードと API を下げた組が、前提MOD、TCK、MOD の JAR に入ります。違うのは次の点です。

- `runtime/platform` のソースも、そのターゲットの Java で書きます。Java 8 では record、`instanceof` のパターン、switch 式、`var`、内部クラスの static メンバーが使えません。
- 1.16.5 までの Forge のソースは、1.17.1 からのフォルダと共有できません（クラスの名前が違うため）。1.13.2 から 1.16.5 の違いは、[25 章](design/25-all-versions.md) の「forge-1.16.5 の実装」と「1.16.5 より前の Forge の実装」にあります。
- 1.12.2 は `platform/forge/1.12.2/` に独立した 1 組があります。同じ MCP の名前を使う 1.13.2 でも、平坦化でブロックとアイテムの表し方が違うので、共有していません。

## 例: neoforge-1.21.1

Phase 5（API 1）で、当時の手順のとおりに `neoforge-1.21.1` を足しました。版と JDK は、いまは `gradle/targets.toml` にあります。API 2 にはそのまま引き継いでいます。SPI、API、共通ランタイム、CLI、検査器は変えていません。

| 順 | したこと |
| --- | --- |
| 1 | `java-neoforge1211 = "21"` と `neoforge1211 = "21.1.268"` を足した |
| 2 | すべての行を 26.2 と同じ状態にした |
| 3 | 26.2 と同じ ID を書いた。1.21.1 のサーバーのレジストリとタグで、すべての ID があり、総称の中身も同じことを確かめた |
| 4 | `ModDevGradle`、`NeoForgeMod`、`Lang.JSON`、`Sounds` は 26.2 のものを使い回した。`Models(true, false)` は `assets/<id>/items/` を書かない設定。レシピだけ、素材を `{"item": ...}` か `{"tag": ...}` で書く `Recipes.DATA_PACK_1_21` を新しく書いた |
| 5 | 期待値は、26.2 の期待値との違い（エントリクラスの名前、`items/` の有無、レシピの素材、`minecraft` の版の範囲）から手で書き、生成器の出力と照らした |
| 6 | 26.2 のランタイムを写して（当時はターゲットごとにフォルダがあった）、名前（`ResourceLocation`）、右クリックの戻り値、登録の書き方を直した。アイテムの上限は登録の時点で決まるので、`checkRecipeResults()` は `FMLCommonSetupEvent` で呼ぶ |
| 7 | 26.2 の `TckHost` を写して直した。最初の実行で、耐久を 0 だけ減らしたときに、使い切ったアイテムが壊れる差が見つかった。1.21.1 の `hurtAndBreak` が、0 でも上限に達しているかを調べるためで、ランタイムで補った |

## 例: forge-1.19.2 と forge-1.19.4

API 2 に、当時の手順で 2 つを足しました（2026-12-23）。版と JDK は、いまは `gradle/targets.toml` にあります。表の中の道具は ModDevGradle の legacyforge ですが、いまは ForgeGradle 7 で、classifier `dev` の JAR はもう出しません。1.19 には NeoForge が無いので Forge で動かします。共通コードの Java を 17 に下げ、`Target` に定数を 2 つ足したほかは、SPI、共通ランタイム、CLI、検査器を変えていません。

| 順 | したこと |
| --- | --- |
| 1 | `java-forge1192 = "17"`、`forge1192 = "1.19.2-43.5.2"`、`java-forge1194 = "17"`、`forge1194 = "1.19.4-45.4.5"` と、プラグイン `moddevgradle-legacyforge` を足した。共通コードを動かすため、`java-common` を 17 にした |
| 2 | 1.21.1 の列を写し、`itemdata.default-on-item`（NBT に既定値の仕組みが無い）と `modern.data-attachment`（Data Attachment が無い）を `emulated` にした |
| 3 | 26.2 の ID から書き、`c:` のタグを `forge:` の名前に置き換えた。1.19 のデータ生成器が出したレジストリとタグで照らし、名前の違う 15 の総称を対応表に書き、無い 4 つを `unsupported` にした |
| 4 | `LegacyForge`（配る JAR は `reobfJar`、開発環境では前提MODの classifier `dev` を使う）、`ForgeMod`（`@Mod` のクラス、`mods.toml`、`pack.mcmeta`）、`Recipes.FORGE_1_19` を新しく書いた |
| 5 | 1.21.1 の期待値との違いから手で書き、生成器の出力と照らした |
| 6 | 1.21.1 のランタイムを写して直した。アイテムのデータは NBT、プレイヤーのデータは Forge の永続データと `PlayerEvent.Clone` で表した。1.19.2 のクリエイティブタブは古いタブなので近いタブに寄せ、1.19.4 は `BuildCreativeModeTabContentsEvent` に当たる `CreativeModeTabEvent.BuildContents` で並べる。名前を変換した JAR を配り、変換前の JAR も classifier `dev` で出す。JAR に `pack.mcmeta` が無いと、1.19 のクライアントは起動時に警告の画面で止まる。2 つで同じだったソースとビルドスクリプトは、あとから 1 つにまとめた。いまは `runtime/platform` にある |
| 7 | サーバーは `runtime/tools/server.gradle.kts` で、配るのと同じ JAR を本物のサーバーに読み込ませる。通信のクライアントは開発環境で動かし、前提MODと TCK の JAR を `MOD_CLASSES` で渡す。1.19 の FML は、空の `MOD_CLASSES` を空のパスとして読んで止まるため |
