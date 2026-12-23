# ターゲットの追加

`neoforge-26.3` のような新しいターゲットを足すときに触る場所をまとめたものです。API（`api/`）、SPI（`spi/`）、共通ランタイム（`runtime/crossforge2-runtime-common`）、CLI、検査器は変えません。ここを変えたくなったら、共通化の範囲を見直す合図です（[17 章](17-compatibility-policy.md)）。

## 手順

| 順 | 場所 | すること |
| --- | --- | --- |
| 1 | `gradle/libs.versions.toml` | `java-<短い名前>` に JDK の版を、`<短い名前>` にローダーの版を足す。短い名前はターゲット名から記号を除いたもの（`neoforge-26.3` なら `neoforge263`） |
| 2 | `tooling/crossforge-capability-db` の `api-2.0.toml`（と、その後の版のファイル） | 全行に新しいターゲットの列を足す。書き忘れた行は `unsupported` になる |
| 3 | `tooling/crossforge-content-db` の `items.toml`、`groups.toml`、`sounds.toml` | 全行に新しいターゲットでの表現を足す。存在しない要素は `{ unsupported = true }` と書く。`ContentDbTest` のターゲットの一覧にも加える |
| 4 | `tooling/crossforge-generators` の `TargetProfile.ALL` | 生成規則の組み合わせを 1 件足す。既存の規則で表せない部分だけ `Generator` か `PlatformBuild.Toolchain` を新しく書く |
| 5 | `tooling/crossforge-generators/src/test/resources/golden` | 期待値を足し、`ProjectGeneratorTest` の対象に加える |
| 6 | `runtime/crossforge2-runtime-<ターゲット>` | 独立した Gradle ビルドを作り、`CrossForgeBackend` を実装する。MOD ID は `crossforge2`。共通の設定は `../runtime.gradle.kts` を apply すれば済む。バニラのアイテムの上限を読めるようになった時点で、`CrossForgeRuntime.checkRecipeResults()` を呼ぶ |
| 7 | 同じフォルダの `src/tck` | `TckHost` を実装する。手順と期待値は共有なので書かない。2 回目の起動には `-Dcrossforge.strict=true` を付ける。通信のために `runTckNetworkServer` と `runTckNetworkClient` も定義する。Forge のターゲットは `../forge-server.gradle.kts` を apply すれば、サーバーの 3 つのタスクを Forge のインストーラーで作ったサーバーで定義する |

`./gradlew -p runtime/crossforge2-runtime-<ターゲット> tck -Peula=true` と `tckNetwork` が通れば、既存のターゲットと観測結果が一致しています。

## 古い Forge のターゲット

Java 17 で動く Forge 1.18 から 1.20.1 には、1.19 の 2 つの規則（ModDevGradle の `net.neoforged.moddev.legacyforge`、`LegacyForge`、`ForgeMod`）を使い回せる見込みです。まだ確かめていません。レシピの形とクリエイティブタブは版ごとに違います。

`forge-1.7.10` や `forge-1.16.5` のように Java 8 で動く Forge は、API 2 には足せません。API 2 の共通コードは Java 17 です。足すなら API 1 の系列（`v1.1.x` のタグ）で扱います。そのときの手順と使い回せる規則は、そのタグのこの文書にあります。

## 例: neoforge-1.21.1

Phase 5（API 1）で、この手順のとおりに `neoforge-1.21.1` を足しました。API 2 にはそのまま引き継いでいます。SPI、API、共通ランタイム、CLI、検査器は変えていません。

| 順 | したこと |
| --- | --- |
| 1 | `java-neoforge1211 = "21"` と `neoforge1211 = "21.1.268"` を足した |
| 2 | すべての行を 26.2 と同じ状態にした |
| 3 | 26.2 と同じ ID を書いた。1.21.1 のサーバーのレジストリとタグで、すべての ID があり、総称の中身も同じことを確かめた |
| 4 | `ModDevGradle`、`NeoForgeMod`、`Lang.JSON`、`Sounds` は 26.2 のものを使い回した。`Models(true, false)` は `assets/<id>/items/` を書かない設定。レシピだけ、素材を `{"item": ...}` か `{"tag": ...}` で書く `Recipes.DATA_PACK_1_21` を新しく書いた |
| 5 | 期待値は、26.2 の期待値との違い（エントリクラスの名前、`items/` の有無、レシピの素材、`minecraft` の版の範囲）から手で書き、生成器の出力と照らした |
| 6 | 26.2 のランタイムを写して、名前（`ResourceLocation`）、右クリックの戻り値、登録の書き方を直した。アイテムの上限は登録の時点で決まるので、`checkRecipeResults()` は `FMLCommonSetupEvent` で呼ぶ |
| 7 | 26.2 の `TckHost` を写して直した。最初の実行で、耐久を 0 だけ減らしたときに、使い切ったアイテムが壊れる差が見つかった。1.21.1 の `hurtAndBreak` が、0 でも上限に達しているかを調べるためで、ランタイムで補った |

## 例: forge-1.19.2 と forge-1.19.4

API 2 に、この手順で 2 つを足しました（2026-12-23）。1.19 には NeoForge が無いので Forge で動かします。共通コードの Java を 17 に下げ、`Target` に定数を 2 つ足したほかは、SPI、共通ランタイム、CLI、検査器を変えていません。

| 順 | したこと |
| --- | --- |
| 1 | `java-forge1192 = "17"`、`forge1192 = "1.19.2-43.5.2"`、`java-forge1194 = "17"`、`forge1194 = "1.19.4-45.4.5"` と、プラグイン `moddevgradle-legacyforge` を足した。共通コードを動かすため、`java-common` を 17 にした |
| 2 | 1.21.1 の列を写し、`itemdata.default-on-item`（NBT に既定値の仕組みが無い）と `modern.data-attachment`（Data Attachment が無い）を `emulated` にした |
| 3 | 26.2 の ID から書き、`c:` のタグを `forge:` の名前に置き換えた。1.19 のデータ生成器が出したレジストリとタグで照らし、名前の違う 15 の総称を対応表に書き、無い 4 つを `unsupported` にした |
| 4 | `LegacyForge`（配る JAR は `reobfJar`、開発環境では前提MODの classifier `dev` を使う）、`ForgeMod`（`@Mod` のクラス、`mods.toml`、`pack.mcmeta`）、`Recipes.FORGE_1_19` を新しく書いた |
| 5 | 1.21.1 の期待値との違いから手で書き、生成器の出力と照らした |
| 6 | 1.21.1 のランタイムを写して直した。アイテムのデータは NBT、プレイヤーのデータは Forge の永続データと `PlayerEvent.Clone` で表した。1.19.2 のクリエイティブタブは古いタブなので近いタブに寄せ、1.19.4 は `BuildCreativeModeTabContentsEvent` に当たる `CreativeModeTabEvent.BuildContents` で並べる。名前を変換した JAR を配り、変換前の JAR も classifier `dev` で出す。JAR に `pack.mcmeta` が無いと、1.19 のクライアントは起動時に警告の画面で止まる |
| 7 | サーバーは `../forge-server.gradle.kts` で、配るのと同じ JAR を本物のサーバーに読み込ませる。通信のクライアントは開発環境で動かし、前提MODと TCK の JAR を `MOD_CLASSES` で渡す。1.19 の FML は、空の `MOD_CLASSES` を空のパスとして読んで止まるため |
