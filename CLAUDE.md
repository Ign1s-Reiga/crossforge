# CLAUDE.md

CrossForge は、単一の共通ソースから Minecraft のバージョンごとに別々の MOD の JAR を生成するフレームワーク。`main` は API 2（CrossForge 2、`2.0.0`）の開発の系列で、ターゲットの一覧は `gradle/targets.toml` にある。API 1（`forge-1.12.2`、`neoforge-1.21.1`、`neoforge-26.2`）は `1.1.0` で固定し、`v1.1.x` のタグから修正だけを続ける（LTS は API 2.0 の正式版から 12 か月）。API 2 の決定と設計は [24 章](docs/design/24-api-2.md)。

目標は、1.12.2 以降の Forge と NeoForge の全バージョン（71 ターゲット、[25 章](docs/design/25-all-versions.md)）に対応し、独自の検査用の MOD 1 つで全機能を確かめること（Showyard、[45 章](docs/design/45-showyard.md)）。機械を作るための API は [26 章](docs/design/26-machines-api.md)。ターゲットごとに何が動くかは、[Capability の表](docs/guide/capability-matrix.md)で見る。

## コマンド

Gradle は JDK 25 で動く（`gradle/gradle-daemon-jvm.properties`）。コンパイルに使う JDK は toolchain が選ぶ。

```bash
./gradlew build                                   # ルートの全モジュールのビルドと単体テスト
./gradlew :crossforge-generators:test --tests '*matchesGoldenFiles*'

# テストMODを全ターゲット向けにビルドする。ランタイムを変えたら publish からやり直す
# <ターゲット> は gradle/targets.toml の名前（forge-1.19.2 など）。1 回に 1 つなので、全ターゲットの分をくり返す
./gradlew -p runtime -Ptarget=<ターゲット> publish
./gradlew :crossforge-cli:run --args="build --project examples/example-mod"
./gradlew :crossforge-cli:run --args="build --project testkit/test-mods/showyard"   # tck と tckNetwork が使う
./gradlew :crossforge-cli:run --args="build --project testkit/test-mods/annex"      # 上の MOD を前提にする MOD。showyard のあとにビルドする

# 適合性テスト。上のビルドが済んでいること。サーバーを 2 回起動する
# Forge のサーバーは、初回に Forge のインストーラーで runtime/build/<ターゲット>/tck/server に作る
./gradlew -p runtime -Ptarget=<ターゲット> tck -Peula=true

# 通信の適合性テスト。ゲームのクライアントのウィンドウが開く
./gradlew -p runtime -Ptarget=<ターゲット> tckNetwork -Peula=true

# 長い運転。Showyard の小さな工場を、普通の地形で 72,000 tick 動かす
./gradlew -p runtime -Ptarget=<ターゲット> tckSoak -Peula=true

# API 1 との混在と、API 1 で保存したデータの引き継ぎ。API 1 にもある 3 つのターゲットだけ。サーバーを 2 回起動する
# 先に検査用の MOD を両方の CLI でビルドしておく（API 1 版は API 1 の配布物の bin/crossforge で）
#   testkit/test-mods/carryover-v1、testkit/test-mods/carryover-v2
./gradlew -p runtime -Ptarget=neoforge-26.2 tckCompat -Peula=true -Papi1=<v1.1.x で作った API 1 の配布物を展開したフォルダ>

# 上の publish から通信のテストまでを、選んだターゲットでまとめて行い、最後に結果の表を出す（25 章）
./gradlew :crossforge-tck-runner:run --args="--eula --targets forge-1.19.2,1.20+ --jobs 2"

# MOD 作者に渡す配布物。全ランタイムの publish が済んでいること
./gradlew :crossforge-cli:distZip
```

- `-Peula=true` は Minecraft EULA への同意を表す。ユーザーが同意していない環境では付けない。
- 違うターゲットを同時に動かすときは、`--project-cache-dir runtime/build/<ターゲット>/.gradle` を付けて Gradle の作業フォルダを分ける。サーバーを起動するものは、`-PtckPort`（既定は 25599）でポートも分ける。25565 は、ふだんのサーバーとぶつかるので使わない。
- ルートのプロジェクト名はフォルダに関係なく平坦（`:api:crossforge2-core` ではなく `:crossforge2-core`）。

## 構成

| フォルダ | 役割 | Java |
| --- | --- | --- |
| `api/` | MOD が依存する API（`net.reiga7953.crossforge2.api`） | 17 |
| `runtime/crossforge2-spi` | ランタイムが実装する契約 | 17 |
| `runtime/crossforge2-runtime-common` | 全ランタイムの共通実装 | 17 |
| `runtime/`（上の 2 つを除く） | ターゲット別の前提MOD（`crossforge2-runtime-<ターゲット>`、MOD ID は `crossforge2`）を作る、ルートとは別の 1 つの Gradle ビルド。`-Ptarget` で 1 つを選ぶ。ビルドスクリプトは `runtime/tools/`、ソースは `runtime/platform/<minecraft か forge か neoforge>/<バージョンの範囲>/{main,tck}`。範囲に合うフォルダがすべて足される。パッケージは全ターゲットで `net.reiga7953.crossforge2.runtime.platform` | 8 / 17 / 21 / 25 |
| `tooling/` | 設定の読み込み（project）、生成器、検査器、共通コードを古い Java 向けに下げる道具（downgrader）、CLI、Capability Matrix、コンテンツID対応表、xref、適合性テストをまとめて動かす道具（tck-runner）。ゲームに入らないので名前は `crossforge-*` のまま | 21 |
| `lib/crossforge2-jvmdg` | Java 17 より古いターゲットの前提MODに入れる、JvmDowngrader の補助クラス（LGPL-2.1）。ソースは無く、配布元の JAR から作る | 8 と 16 |
| `testkit/crossforge2-tck` | 全ターゲット共通の適合性テストの手順と期待値 | 17 |
| `testkit/test-mods` | 検査用の MOD。CLI でビルドする。`showyard` は、API だけで全機能を使う MOD（MOD ID は `showyard`）。`annex` は、それを前提にする小さな MOD（`showyardannex`）。`carryover-v1` と `carryover-v2` は、`tckCompat` が使う | 17 |
| `examples/example-mod` | テストMOD（copper_hammer と copper_bell）。CLI でビルドする | 17 |

ランタイムの依存は一方向: `core ← item-data ← events ← registry ← block-entity ← screens ← spi ← runtime-common ← ターゲット別ランタイム`。`recipes` と `entities` は `screens` と並べて `block-entity` の上に、`structures` は `registry` の上に、`world-data` と `modern` は item-data、`networking` と `fluids` は core の上に置く。`mobs` は `entities` の上に置く。

## 守ること

- **既存の MOD をまねたものを、このリポジトリに入れない。** `mods/` は、この PC だけで使う検査用の MOD を置くフォルダで、`.gitignore` に入れてある。使い方は [16 章](docs/design/16-testing.md) の「`-Pmod` のしくみ」。
- **Minecraft に依存させない。** `api/`、`crossforge2-spi`、`runtime-common`、TCK の共通部、テストMODの共通コードに、Minecraft、Forge、NeoForge、DFU、Netty、Guava の型を出さない。SPI でプラットフォームの型を渡すのは `StackBackend` の `wrap` / `unwrap` だけで、`Object` を使う。
- **ターゲット名で分岐しない。** 共通部とツールに `if (neoforge262)` のような分岐を書かず、`gradle/targets.toml` の規則の値、対応表の列、SPI の実装で差を表す。ローダー名と範囲を書いてよいのはデータだけ。
- **core に機能モジュールを知らせない。** 入口は `ctx.module(Registrar.class)` で取る。`ModContext` に `registrar()` などを足すとモジュールが循環する。
- **約束した API を変えない。** `api/api-2.0.txt` に記録した型とメンバーは、2.0.0 で固定した。消したり変えたりせず、足すときは新しい版の記録を作る。`ApiSurfaceTest` が検査する。手順は [17 章](docs/design/17-compatibility-policy.md)。
- **公開 API の型は interface、record、final なクラス、enum だけ。** record 以外は作成を static メソッドに限る。登録は `Handle<T>` を返す。機能差は例外ではなく Capability か `Optional` で表す。
- **ゲームに入るものは API 1 と名前を分ける。** パッケージは `net.reiga7953.crossforge2`、MOD ID は `crossforge2`。API 1 の前提MODと並べて入れられるようにするため（[24 章](docs/design/24-api-2.md)）。
- **補助クラスを消さない。** 古い Java 向けの前提MODに入れる JvmDowngrader の補助クラスは、`api/jvmdg-java8.txt` と `api/jvmdg-java16.txt` に記録したものを、同じ API 世代の間は消さず、形も変えない。`HelperSurfaceTest` が検査する（[17 章](docs/design/17-compatibility-policy.md)）。
- **保存の形を変えない。** 登録名、Data Component の ID と保存の形、Data Attachment の `{value: 値}` の形は API 1 と同じにする。API 1 のワールドを API 2 の MOD で開けるようにするため。
- **鉱石の置き方の計算を変えない。** `OreBlobs` の計算を変えると、既にあるワールドで、これから作るチャンクとの境目で塊が切れる（[26 章](docs/design/26-machines-api.md)）。
- **片方のターゲットにしか無い概念を core に入れない。** 新機能は新しいモジュールにする（[17 章](docs/design/17-compatibility-policy.md)）。
- **相手から届いた内容を信用しない。** 通信の検査は `crossforge2-runtime-common` の `MessageTable` と `MessageBuffer` に置き、backend はバイト列を運ぶだけにする。
- **ラッパーを保持しない。** `CrossItemStack`、`CrossPlayer`、`CrossWorld` はイベント 1 回の範囲でだけ有効。
- **coremod、ASM 変換、Mixin を標準経路で使わない。** ランタイムは Forge と NeoForge の公開 API だけを使う。
- **生成先の外に触れない。** 生成物の読み書きは `GeneratedFiles` を通す。`crossforge.toml` の値は `ModProject` で形を検証してから埋め込む。

## 変更するときに一緒に直すもの

- **依存とプラグインの版:** `gradle/libs.versions.toml` だけを変える。ランタイムのビルドも、生成される MOD のビルドもここを参照する。例外は、`settings.gradle.kts` と `runtime/settings.gradle.kts` に直接書いた foojay の版と、後者の tomlj の版。
- **ターゲットの一覧、ローダーの版、JDK、ターゲットごとの規則:** `gradle/targets.toml` だけを変える。生成器、CLI、ランタイムのビルド、配布物がここを参照する。範囲の書き方を読むのは、ツールの `Targets`（`tooling/crossforge-project`）と `runtime/settings.gradle.kts` の 2 つで、変えるときは両方を直す。
- **モジュールの追加:** `settings.gradle.kts` に `module("<フォルダ>", "<名前>")` を足す。Java の版はフォルダで決まる（`tooling/` は `java-tooling` で 21、それ以外は `java-common` で 17）。
- **API の機能追加:** メンバーに `@Requires` を付け、`tooling/crossforge-capability-db` の `api-<版>.toml` に行を足して（キーはターゲットの範囲。`"*"` は残りすべて。合う状態の無いターゲットがあると、読み込みで止まる）、`./gradlew :crossforge-capability-db:writeMatrix` で公開用の表を作り直す。`api/` の記録と [docs/guide/reference.md](docs/guide/reference.md) も直す。Showyard で使い、`testkit/crossforge2-tck/features.json` に、確かめる期待値のキーを書く（`AllFeaturesTest` が検査する。手順は `testkit/crossforge2-tck/README.md` の「Capability を足したとき」）。
- **`cf:` ID の追加:** `tooling/crossforge-content-db` の `items.toml`、`blocks.toml`、`effects.toml`、`groups.toml`、`sounds.toml` に行を足す。ID は 26.2 の ID やタグの名前空間を `cf:` に替えたもの。`cf:` を元の名前空間に戻しただけの名前なら `{}` と書き、違うターゲットだけを範囲で書く。タグの名前空間は `gradle/targets.toml` の `rules.tag-namespace`（`forge:` か `c:`）。実物との照合は `tck` がする。
- **診断の追加:** 番号、原因、場所（分かれば行まで）、手段の 4 点を必ず書き、[15 章](docs/design/15-diagnostics.md) の番号を更新する。番号は API 1 と共有する。
- **生成物の変更:** `tooling/crossforge-generators/src/test/resources/golden` の期待値も直す。
- **挙動の変更:** `testkit/crossforge2-tck` の手順と `expected/` を直し、全ターゲットで `tck` を通す。
- **ターゲットの追加:** [docs/adding-a-target.md](docs/adding-a-target.md) の手順に従う。
- **API 1 の修正:** 最新の `v1.1.x` のタグから修正のブランチを作り、`main` には入れない。

## 未決定のもの

決定事項と未決定事項の一覧は [docs/README.md](docs/README.md)。未決定のものを決めるときは、ユーザーに確認する。

## ドキュメント

- [docs/design/00-overview.md](docs/design/00-overview.md): 設計資料の入口と章の一覧。ファイル番号は、コードのコメントにある「設計書 N 章」の番号と同じ。01 章から 23 章は API 1 の設計で、API 2 での違いは 24 章にある。
- [docs/guide/](docs/guide/README.md): MOD を作る人向け。配布物に入る。コード例は、配布物だけで実際にビルドして確かめる。
- 設計を変えたら、該当する章と、`docs/README.md` の「設計書からの変更点」を更新する。
- ドキュメント、Javadoc、例外メッセージは日本語で書く。
