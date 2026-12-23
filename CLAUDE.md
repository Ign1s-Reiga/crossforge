# CLAUDE.md

CrossForge は、単一の共通ソースから Minecraft のバージョンごとに別々の MOD の JAR を生成するフレームワーク。`main` は API 2（CrossForge 2、`2.0.0-alpha.1`）の開発の系列で、ターゲットは `forge-1.19.2`、`forge-1.19.4`、`neoforge-1.21.1`、`neoforge-26.2`。API 1（`forge-1.12.2` を含む 3 ターゲット）は `1.1.0` で固定し、`v1.1.x` のタグから修正だけを続ける（LTS は API 2.0 の正式版から 12 か月）。API 2 の決定と設計は [24 章](docs/24-api-2.md)。状態を持つブロックとターゲット固有実装は未実装。

## コマンド

Gradle は JDK 25 で動く（`gradle/gradle-daemon-jvm.properties`）。コンパイルに使う JDK は toolchain が選ぶ。

```bash
./gradlew build                                   # ルートの全モジュールのビルドと単体テスト
./gradlew :crossforge-generators:test --tests '*matchesGoldenFiles*'

# テストMODを全ターゲット向けにビルドする。ランタイムを変えたら publish からやり直す
./gradlew -p runtime/crossforge2-runtime-forge-1.19.2 publish
./gradlew -p runtime/crossforge2-runtime-forge-1.19.4 publish
./gradlew -p runtime/crossforge2-runtime-neoforge-1.21.1 publish
./gradlew -p runtime/crossforge2-runtime-neoforge-26.2 publish
./gradlew :crossforge-cli:run --args="build --project examples/example-mod"

# 適合性テスト。上のビルドが済んでいること。サーバーを 2 回起動する
# Forge 1.19 のサーバーは、初回に Forge のインストーラーで build/tck/server に作る
./gradlew -p runtime/crossforge2-runtime-forge-1.19.2 tck -Peula=true
./gradlew -p runtime/crossforge2-runtime-forge-1.19.4 tck -Peula=true
./gradlew -p runtime/crossforge2-runtime-neoforge-1.21.1 tck -Peula=true
./gradlew -p runtime/crossforge2-runtime-neoforge-26.2 tck -Peula=true

# 通信の適合性テスト。ゲームのクライアントのウィンドウが開く
./gradlew -p runtime/crossforge2-runtime-forge-1.19.2 tckNetwork -Peula=true
./gradlew -p runtime/crossforge2-runtime-forge-1.19.4 tckNetwork -Peula=true
./gradlew -p runtime/crossforge2-runtime-neoforge-1.21.1 tckNetwork -Peula=true
./gradlew -p runtime/crossforge2-runtime-neoforge-26.2 tckNetwork -Peula=true

# API 1 との混在と、API 1 で保存したデータの引き継ぎ。NeoForge のターゲットだけ。サーバーを 2 回起動する
# 先に検査用の MOD を両方の CLI でビルドしておく（API 1 版は API 1 の配布物の bin/crossforge で）
#   testkit/crossforge2-tck/compat/carryover-v1、testkit/crossforge2-tck/compat/carryover-v2
./gradlew -p runtime/crossforge2-runtime-neoforge-26.2 tckCompat -Peula=true -Papi1=<v1.1.x で作った API 1 の配布物を展開したフォルダ>

# MOD 作者に渡す配布物。全ランタイムの publish が済んでいること
./gradlew :crossforge-cli:distZip
```

- `-Peula=true` は Minecraft EULA への同意を表す。ユーザーが同意していない環境では付けない。
- ルートのプロジェクト名はフォルダに関係なく平坦（`:api:crossforge2-core` ではなく `:crossforge2-core`）。

## 構成

| フォルダ | 役割 | Java |
| --- | --- | --- |
| `api/` | MOD が依存する API（`net.reiga7953.crossforge2.api`） | 17 |
| `spi/` | ランタイムが実装する契約 | 17 |
| `runtime/crossforge2-runtime-common` | 全ランタイムの共通実装 | 17 |
| `runtime/crossforge2-runtime-{forge-1.19.2,forge-1.19.4,neoforge-1.21.1,neoforge-26.2}` | ターゲット別の前提MOD（MOD ID は `crossforge2`）。独立した Gradle ビルド。共通設定は `runtime/runtime.gradle.kts`、Forge 1.19 の適合性テストのサーバーは `runtime/forge-server.gradle.kts` | 17 / 17 / 21 / 25 |
| `tooling/` | 設定の読み込み（project）、生成器、検査器、CLI、Capability Matrix、コンテンツID対応表、xref。ゲームに入らないので名前は `crossforge-*` のまま | 21 |
| `testkit/crossforge2-tck` | 全ターゲット共通の適合性テストの手順と期待値 | 17 |
| `examples/example-mod` | テストMOD（copper_hammer と copper_bell）。CLI でビルドする | 17 |

ランタイムの依存は一方向: `core ← item-data ← events ← registry ← spi ← runtime-common ← ターゲット別ランタイム`。`networking` は core、`modern` は item-data の上に置く。

## 守ること

- **Minecraft に依存させない。** `api/`、`spi/`、`runtime-common`、TCK の共通部、テストMODの共通コードに、Minecraft、Forge、NeoForge、DFU、Netty、Guava の型を出さない。SPI でプラットフォームの型を渡すのは `StackBackend` の `wrap` / `unwrap` だけで、`Object` を使う。
- **ターゲット名で分岐しない。** 共通部とツールに `if (neoforge262)` のような分岐を書かず、`TargetProfile` の組み合わせ、対応表の列、SPI の実装で差を表す。
- **core に機能モジュールを知らせない。** 入口は `ctx.module(Registrar.class)` で取る。`ModContext` に `registrar()` などを足すとモジュールが循環する。
- **約束した API を変えない。** `api/api-2.0.txt` に記録した型とメンバーは、2.0.0 を出したあとは消したり変えたりしない。開発版の間は、意図して変えたら記録も直す。`ApiSurfaceTest` が検査する。手順は [17 章](docs/17-compatibility-policy.md)。
- **公開 API の型は interface、record、final なクラス、enum だけ。** record 以外は作成を static メソッドに限る。登録は `Handle<T>` を返す。機能差は例外ではなく Capability か `Optional` で表す。
- **ゲームに入るものは API 1 と名前を分ける。** パッケージは `net.reiga7953.crossforge2`、MOD ID は `crossforge2`。API 1 の前提MODと並べて入れられるようにするため（[24 章](docs/24-api-2.md)）。
- **保存の形を変えない。** 登録名、Data Component の ID と保存の形、Data Attachment の `{value: 値}` の形は API 1 と同じにする。API 1 のワールドを API 2 の MOD で開けるようにするため。
- **片方のターゲットにしか無い概念を core に入れない。** 新機能は新しいモジュールにする（[17 章](docs/17-compatibility-policy.md)）。
- **相手から届いた内容を信用しない。** 通信の検査は `crossforge2-runtime-common` の `MessageTable` と `MessageBuffer` に置き、backend はバイト列を運ぶだけにする。
- **ラッパーを保持しない。** `CrossItemStack`、`CrossPlayer`、`CrossWorld` はイベント 1 回の範囲でだけ有効。
- **coremod、ASM 変換、Mixin を標準経路で使わない。** ランタイムは Forge と NeoForge の公開 API だけを使う。
- **生成先の外に触れない。** 生成物の読み書きは `GeneratedFiles` を通す。`crossforge.toml` の値は `ModProject` で形を検証してから埋め込む。

## 変更するときに一緒に直すもの

- **依存とプラグインの版:** `gradle/libs.versions.toml` だけを変える。ランタイムのビルドも、生成される MOD のビルドもここを参照する。例外は `settings.gradle.kts` に直接書いた foojay の版。
- **モジュールの追加:** `settings.gradle.kts` に `module("<フォルダ>", "<名前>")` を足す。Java の版はフォルダで決まる（`tooling/` は `java-tooling` で 21、それ以外は `java-common` で 17）。
- **API の機能追加:** メンバーに `@Requires` を付け、`tooling/crossforge-capability-db` の `api-<版>.toml` に全ターゲットの行を足して、`./gradlew :crossforge-capability-db:writeMatrix` で公開用の表を作り直す。`api/` の記録と [docs/guide/reference.md](docs/guide/reference.md) も直す。
- **`cf:` ID の追加:** `tooling/crossforge-content-db` の `items.toml`、`groups.toml`、`sounds.toml` に全ターゲットの対応を足す。ID は 26.2 の ID やタグの名前空間を `cf:` に替えたもの。1.21.1 の ID は 26.2 と同じ。Forge 1.19 は `c:` のタグを `forge:` の名前にしたもの。実物との照合は `tck` がする。
- **診断の追加:** 番号、原因、場所（分かれば行まで）、手段の 4 点を必ず書き、[15 章](docs/15-diagnostics.md) の番号を更新する。番号は API 1 と共有する。
- **生成物の変更:** `tooling/crossforge-generators/src/test/resources/golden` の期待値も直す。
- **挙動の変更:** `testkit/crossforge2-tck` の手順と `expected/` を直し、全ターゲットで `tck` を通す。
- **ターゲットの追加:** [docs/adding-a-target.md](docs/adding-a-target.md) の手順に従う。
- **API 1 の修正:** 最新の `v1.1.x` のタグから修正のブランチを作り、`main` には入れない。

## 未決定のもの

決定事項と未決定事項の一覧は [docs/README.md](docs/README.md)。未決定のものを決めるときは、ユーザーに確認する。

## ドキュメント

- [docs/00-overview.md](docs/00-overview.md): 設計資料の入口と章の一覧。ファイル番号は、コードのコメントにある「設計書 N 章」の番号と同じ。01 章から 23 章は API 1 の設計で、API 2 での違いは 24 章にある。
- [docs/guide/](docs/guide/README.md): MOD を作る人向け。配布物に入る。コード例は、配布物だけで実際にビルドして確かめる。
- 設計を変えたら、該当する章と、`docs/README.md` の「設計書からの変更点」を更新する。
- ドキュメント、Javadoc、例外メッセージは日本語で書く。
