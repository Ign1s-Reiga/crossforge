# CLAUDE.md

CrossForge は、単一の共通ソースから `forge-1.12.2`、`neoforge-1.21.1`、`neoforge-26.2` の MOD の JAR を別々に生成するフレームワーク。アイテム（Phase 1）と、状態を持たない立方体のブロック（Phase 2）が全ターゲットで動く。API 1.0 は正式版 `1.0.0` で確定し、いまの 1.0 系は不具合を直した `1.0.1`（コミット `e085673`）（Phase 3）。API 1.1 は、通信（networking）と現代版だけの機能（modern）を足した版で、`1.1.0` で固定した（Phase 4）。API 1 の最後のマイナー版で、このあとは `1.1.x` の修正だけをする。第三ターゲットとして `neoforge-1.21.1` を、SPI を変えずに足した（Phase 5）。1.12.2 を外す API 2 は設計だけがある（Phase 6、[24 章](docs/24-api-2.md)）。状態を持つブロックとターゲット固有実装は未実装。将来 1.7.10 や 1.10.2 などを足せる形を保つ。

## コマンド

Gradle は JDK 25 で動く（`gradle/gradle-daemon-jvm.properties`）。コンパイルに使う JDK は toolchain が選ぶ。

```bash
./gradlew build                                   # ルートの全モジュールのビルドと単体テスト
./gradlew :crossforge-generators:test --tests '*matchesGoldenFiles*'

# テストMODを全ターゲット向けにビルドする。ランタイムを変えたら publish からやり直す
./gradlew -p runtime/crossforge-runtime-forge-1.12.2 publish
./gradlew -p runtime/crossforge-runtime-neoforge-1.21.1 publish
./gradlew -p runtime/crossforge-runtime-neoforge-26.2 publish
./gradlew :crossforge-cli:run --args="build --project examples/example-mod"

# 適合性テスト。上のビルドが済んでいること。サーバーを 2 回起動する
./gradlew -p runtime/crossforge-runtime-forge-1.12.2 tck -Peula=true
./gradlew -p runtime/crossforge-runtime-neoforge-1.21.1 tck -Peula=true
./gradlew -p runtime/crossforge-runtime-neoforge-26.2 tck -Peula=true

# 通信の適合性テスト。ゲームのクライアントのウィンドウが開く
./gradlew -p runtime/crossforge-runtime-forge-1.12.2 tckNetwork -Peula=true
./gradlew -p runtime/crossforge-runtime-neoforge-1.21.1 tckNetwork -Peula=true
./gradlew -p runtime/crossforge-runtime-neoforge-26.2 tckNetwork -Peula=true

# MOD 作者に渡す配布物。全ランタイムの publish が済んでいること
./gradlew :crossforge-cli:distZip
```

- `-Peula=true` は Minecraft EULA への同意を表す。ユーザーが同意していない環境では付けない。
- ルートのプロジェクト名はフォルダに関係なく平坦（`:api:crossforge-core` ではなく `:crossforge-core`）。
- 1.12.2 のビルドは、初回だけ逆コンパイルで数分かかる。

## 構成

| フォルダ | 役割 | Java |
| --- | --- | --- |
| `api/` | MOD が依存する API | 8 |
| `spi/` | ランタイムが実装する契約 | 8 |
| `runtime/crossforge-runtime-common` | 全ランタイムの共通実装 | 8 |
| `runtime/crossforge-runtime-{forge-1.12.2,neoforge-1.21.1,neoforge-26.2}` | ターゲット別の前提MOD。独立した Gradle ビルド。共通設定は `runtime/runtime.gradle.kts` | 8 / 21 / 25 |
| `tooling/` | 設定の読み込み（project）、生成器、検査器、CLI、Capability Matrix、コンテンツID対応表、xref | 17 |
| `testkit/crossforge-tck` | 全ターゲット共通の適合性テストの手順と期待値 | 8 |
| `examples/example-mod` | テストMOD（copper_hammer と copper_bell）。CLI でビルドする | 8 |

ランタイムの依存は一方向: `core ← item-data ← events ← registry ← spi ← runtime-common ← ターゲット別ランタイム`。`networking` は core、`modern` は item-data の上に置く。

## 守ること

- **Minecraft に依存させない。** `api/`、`spi/`、`runtime-common`、TCK の共通部、テストMODの共通コードに、Minecraft、Forge、NeoForge、DFU、Netty、Guava の型を出さない。SPI でプラットフォームの型を渡すのは `StackBackend` の `wrap` / `unwrap` だけで、`Object` を使う。
- **ターゲット名で分岐しない。** 共通部とツールに `if (forge)` のような分岐を書かず、`TargetProfile` の組み合わせ、対応表の列、SPI の実装で差を表す。
- **core に機能モジュールを知らせない。** 入口は `ctx.module(Registrar.class)` で取る。`ModContext` に `registrar()` などを足すとモジュールが循環する。
- **約束した API を変えない。** `api/api-1.0.txt` に記録した型とメンバーは、消したり変えたりしない。`ApiSurfaceTest` が検査する。手順は [17 章](docs/17-compatibility-policy.md)。
- **公開 API の型は interface、final な値クラス、enum だけ。** 登録は `Handle<T>` を返す。機能差は例外ではなく Capability か `Optional` で表す。
- **片方のターゲットにしか無い概念を core に入れない。** 新機能は新しいモジュールにする（[17 章](docs/17-compatibility-policy.md)）。
- **相手から届いた内容を信用しない。** 通信の検査は `crossforge-runtime-common` の `MessageTable` と `MessageBuffer` に置き、backend はバイト列を運ぶだけにする。
- **ラッパーを保持しない。** `CrossItemStack`、`CrossPlayer`、`CrossWorld` はイベント 1 回の範囲でだけ有効。
- **coremod、ASM 変換、Mixin を標準経路で使わない。** ランタイムは Forge / NeoForge の公開 API だけを使う。
- **生成先の外に触れない。** 生成物の読み書きは `GeneratedFiles` を通す。`crossforge.toml` の値は `ModProject` で形を検証してから埋め込む。

## 変更するときに一緒に直すもの

- **依存とプラグインの版:** `gradle/libs.versions.toml` だけを変える。ランタイムのビルドも、生成される MOD のビルドもここを参照する。例外は `settings.gradle.kts` に直接書いた foojay の版。
- **モジュールの追加:** `settings.gradle.kts` に `module("<フォルダ>", "<名前>")` を足す。Java の版はフォルダで決まる（`tooling/` は 17、それ以外は 8）。
- **API の機能追加:** メンバーに `@Requires` を付け、`tooling/crossforge-capability-db` の `api-<版>.toml` に全ターゲットの行を足して、`./gradlew :crossforge-capability-db:writeMatrix` で公開用の表を作り直す。`api/` の記録と [docs/guide/reference.md](docs/guide/reference.md) も直す。
- **`cf:` ID の追加:** `tooling/crossforge-content-db` の `items.toml`、`groups.toml`、`sounds.toml` に全ターゲットの対応を足す。ID は 26.2 の ID やタグの名前空間を `cf:` に替えたもの。1.21.1 の ID は 26.2 と同じ。実物との照合は `tck` がする。
- **診断の追加:** 番号、原因、場所（分かれば行まで）、手段の 4 点を必ず書き、[15 章](docs/15-diagnostics.md) の番号を更新する。
- **生成物の変更:** `tooling/crossforge-generators/src/test/resources/golden` の期待値も直す。
- **挙動の変更:** `testkit/crossforge-tck` の手順と `expected/` を直し、全ターゲットで `tck` を通す。
- **ターゲットの追加:** [docs/adding-a-target.md](docs/adding-a-target.md) の手順に従う。

## 未決定のもの

決定事項と未決定事項の一覧は [docs/README.md](docs/README.md)。未決定のものを決めるときは、ユーザーに確認する。

## ドキュメント

- [docs/00-overview.md](docs/00-overview.md): 設計資料の入口と章の一覧。ファイル番号は、コードのコメントにある「設計書 N 章」の番号と同じ。
- [docs/guide/](docs/guide/README.md): MOD を作る人向け。配布物に入る。コード例は、配布物だけで実際にビルドして確かめる。
- 設計を変えたら、該当する章と、`docs/README.md` の「設計書からの変更点」を更新する。
- ドキュメント、Javadoc、例外メッセージは日本語で書く。
