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
| 7 | 同じフォルダの `src/tck` | `TckHost` を実装する。手順と期待値は共有なので書かない。2 回目の起動には `-Dcrossforge.strict=true` を付ける。通信のために `runTckNetworkServer` と `runTckNetworkClient` も定義する |

`./gradlew -p runtime/crossforge2-runtime-<ターゲット> tck -Peula=true` と `tckNetwork` が通れば、既存のターゲットと観測結果が一致しています。

## 古い Forge のターゲット

`forge-1.7.10` や `forge-1.10.2` のような古い Forge のターゲットは、API 2 には足せません。API 2 の共通コードは Java 21 で、生成器にも Forge の規則がありません。足すなら API 1 の系列（`v1.1.x` のタグ）で扱います。そのときの手順と使い回せる規則は、そのタグのこの文書にあります。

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
