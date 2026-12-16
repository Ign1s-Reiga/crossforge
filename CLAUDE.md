# CLAUDE.md

CrossForge は、単一の共通ソースから `forge-1.12.2` と `neoforge-26.2` の MOD の JAR を別々に生成するフレームワーク。いまは雛形（Phase 0）で、あるのは API と SPI の型、CLI の入口、対応表の初期データだけ。ランタイム、生成器、検査器、テストは未着手。

## コマンド

JDK 17 以上が必要。

```bash
./gradlew build                              # 全モジュールとテストMODの共通コード
./gradlew :crossforge-registry:build         # 1 モジュールだけ
./gradlew :example-mod-common:compileJava    # API だけで共通コードが書けるかの確認
./gradlew :crossforge-cli:run                # CLI。コマンド一覧を出すだけ
```

プロジェクト名はフォルダに関係なく平坦（`:api:crossforge-core` ではなく `:crossforge-core`）。テストはまだ無く、JUnit の依存も入っていない。

## 構成

| フォルダ | 役割 | Java |
| --- | --- | --- |
| `api/` | MOD が依存する API | 8 |
| `spi/` | ランタイムが実装する契約 | 8 |
| `runtime/crossforge-runtime-common` | 両ランタイムの共通実装 | 8 |
| `runtime/crossforge-runtime-{forge-1.12.2,neoforge-26.2}` | ターゲット別の前提MOD（README のみ） | 8 / 25 |
| `tooling/` | CLI、生成器、検査器、Capability Matrix、コンテンツID対応表 | 17（CLI、生成器、検査器） |
| `testkit/` | 適合性テスト TCK（README のみ） | 8 |
| `examples/example-mod` | MVP のテストMOD（copper_hammer） | 8 |

依存は一方向: `core ← item-data ← events ← registry ← spi ← runtime-common`

## 守ること

- **Minecraft に依存させない。** `api/`、`spi/`、`runtime-common`、テストMODの共通コードに、Minecraft、Forge、NeoForge、DFU、Netty、Guava の型を出さない。SPI でプラットフォームの型を渡すのは `StackBackend` の `wrap` / `unwrap` だけで、`Object` を使う。
- **core に機能モジュールを知らせない。** 入口は `ctx.module(Registrar.class)` で取る。`ModContext` に `registrar()` などを足すとモジュールが循環する。
- **公開 API の型は interface、final な値クラス、enum だけ。** 登録は `Handle<T>` を返す。機能差は例外ではなく Capability か `Optional` で表す。
- **片方のターゲットにしか無い概念を core に入れない。** 新機能は新しいモジュールにする（[17 章](docs/17-compatibility-policy.md)）。
- **ラッパーを保持しない。** `CrossItemStack`、`CrossPlayer`、`CrossWorld` はイベント 1 回の範囲でだけ有効。
- **coremod、ASM 変換、Mixin を標準経路で使わない。** ランタイムは Forge / NeoForge の公開 API だけを使う。

## 変更するときに一緒に直すもの

- **モジュールの追加:** `settings.gradle.kts` に `module("<フォルダ>", "<名前>")` を足す。Java 17 で書くツールは、`build.gradle.kts` の `toolingProjects` にも足す（足さないと Java 8 でコンパイルされる）。
- **API の機能追加:** `tooling/crossforge-capability-db/.../capabilities/api-1.0.toml` に両ターゲットの行を足す。
- **中立リソースでの `cf:` ID の使用:** `tooling/crossforge-content-db/.../content/` の `items.toml` か `groups.toml` に両ターゲットの対応を足す。
- **ターゲット別ランタイム:** それぞれ独立した Gradle ビルドにする。ルートの `settings.gradle.kts` には入れない。

## 未決定のもの

Forge、MCP、NeoForge の版、レシピ素材、グループID `dev.crossforge`、ライセンスはどれも仮の値。確定したものとして扱わず、決めるときはユーザーに確認する。一覧は [docs/README.md](docs/README.md)。

## ドキュメント

- [docs/00-overview.md](docs/00-overview.md): 設計資料の入口と章の一覧。ファイル番号は、コードのコメントにある「設計書 N 章」の番号と同じ。
- 設計を変えたら、該当する章と、`docs/README.md` の「設計書からの変更点」を更新する。
- ドキュメント、Javadoc、例外メッセージは日本語で書く。
