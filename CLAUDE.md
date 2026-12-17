# CLAUDE.md

CrossForge は、単一の共通ソースから `forge-1.12.2` と `neoforge-26.2` の MOD の JAR を別々に生成するフレームワーク。アイテム（Phase 1）と、状態を持たない立方体のブロック（Phase 2）が両ターゲットで動く。状態を持つブロック、ターゲット固有実装、`xref` は未実装。将来 1.7.10 や 1.10.2 などを足せる形を保つ。

## コマンド

Gradle は JDK 25 で動く（`gradle/gradle-daemon-jvm.properties`）。コンパイルに使う JDK は toolchain が選ぶ。

```bash
./gradlew build                                   # ルートの全モジュールのビルドと単体テスト
./gradlew :crossforge-generators:test --tests '*matchesGoldenFiles*'

# テストMODを両ターゲット向けにビルドする。ランタイムを変えたら publish からやり直す
./gradlew -p runtime/crossforge-runtime-forge-1.12.2 publish
./gradlew -p runtime/crossforge-runtime-neoforge-26.2 publish
./gradlew :crossforge-cli:run --args="build --project examples/example-mod"

# 適合性テスト。上のビルドが済んでいること。サーバーを 2 回起動する
./gradlew -p runtime/crossforge-runtime-forge-1.12.2 tck -Peula=true
./gradlew -p runtime/crossforge-runtime-neoforge-26.2 tck -Peula=true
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
| `runtime/crossforge-runtime-{forge-1.12.2,neoforge-26.2}` | ターゲット別の前提MOD。独立した Gradle ビルド。共通設定は `runtime/runtime.gradle.kts` | 8 / 25 |
| `tooling/` | 設定の読み込み（project）、生成器、検査器、CLI、Capability Matrix、コンテンツID対応表 | 17 |
| `testkit/crossforge-tck` | 全ターゲット共通の適合性テストの手順と期待値 | 8 |
| `examples/example-mod` | テストMOD（copper_hammer と copper_bell）。CLI でビルドする | 8 |

ランタイムの依存は一方向: `core ← item-data ← events ← registry ← spi ← runtime-common ← ターゲット別ランタイム`

## 守ること

- **Minecraft に依存させない。** `api/`、`spi/`、`runtime-common`、TCK の共通部、テストMODの共通コードに、Minecraft、Forge、NeoForge、DFU、Netty、Guava の型を出さない。SPI でプラットフォームの型を渡すのは `StackBackend` の `wrap` / `unwrap` だけで、`Object` を使う。
- **ターゲット名で分岐しない。** 共通部とツールに `if (forge)` のような分岐を書かず、`TargetProfile` の組み合わせ、対応表の列、SPI の実装で差を表す。
- **core に機能モジュールを知らせない。** 入口は `ctx.module(Registrar.class)` で取る。`ModContext` に `registrar()` などを足すとモジュールが循環する。
- **公開 API の型は interface、final な値クラス、enum だけ。** 登録は `Handle<T>` を返す。機能差は例外ではなく Capability か `Optional` で表す。
- **片方のターゲットにしか無い概念を core に入れない。** 新機能は新しいモジュールにする（[17 章](docs/17-compatibility-policy.md)）。
- **ラッパーを保持しない。** `CrossItemStack`、`CrossPlayer`、`CrossWorld` はイベント 1 回の範囲でだけ有効。
- **coremod、ASM 変換、Mixin を標準経路で使わない。** ランタイムは Forge / NeoForge の公開 API だけを使う。
- **生成先の外に触れない。** 生成物の読み書きは `GeneratedFiles` を通す。`crossforge.toml` の値は `ModProject` で形を検証してから埋め込む。

## 変更するときに一緒に直すもの

- **依存とプラグインの版:** `gradle/libs.versions.toml` だけを変える。ランタイムのビルドも、生成される MOD のビルドもここを参照する。例外は `settings.gradle.kts` に直接書いた foojay の版。
- **モジュールの追加:** `settings.gradle.kts` に `module("<フォルダ>", "<名前>")` を足す。Java の版はフォルダで決まる（`tooling/` は 17、それ以外は 8）。
- **API の機能追加:** メンバーに `@Requires` を付け、`tooling/crossforge-capability-db` の `api-1.0.toml` に全ターゲットの行を足す。
- **`cf:` ID の追加:** `tooling/crossforge-content-db` の `items.toml`、`groups.toml`、`sounds.toml` に全ターゲットの対応を足す。ID は 26.2 の ID やタグの名前空間を `cf:` に替えたもの。実物との照合は `tck` がする。
- **診断の追加:** 番号、原因、場所（分かれば行まで）、手段の 4 点を必ず書き、[15 章](docs/15-diagnostics.md) の番号を更新する。
- **生成物の変更:** `tooling/crossforge-generators/src/test/resources/golden` の期待値も直す。
- **挙動の変更:** `testkit/crossforge-tck` の手順と `expected/` を直し、全ターゲットで `tck` を通す。
- **ターゲットの追加:** [docs/adding-a-target.md](docs/adding-a-target.md) の手順に従う。

## 未決定のもの

レシピ素材、音声の中立形式（いまは `crossforge:alias` だけ）、クリエイティブタブの対応表、グループID `dev.crossforge`、ライセンスはどれも仮のもの。確定したものとして扱わず、決めるときはユーザーに確認する。一覧は [docs/README.md](docs/README.md)。

## ドキュメント

- [docs/00-overview.md](docs/00-overview.md): 設計資料の入口と章の一覧。ファイル番号は、コードのコメントにある「設計書 N 章」の番号と同じ。
- 設計を変えたら、該当する章と、`docs/README.md` の「設計書からの変更点」を更新する。
- ドキュメント、Javadoc、例外メッセージは日本語で書く。
