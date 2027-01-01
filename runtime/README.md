# ターゲット別の前提MOD（ランタイム）

`runtime/` は、ルートとは別の 1 つの Gradle ビルドです。1 回の起動で、`-Ptarget` で選んだターゲットの前提MODを 1 つ作ります。ルートから実行します。

```bash
./gradlew -p runtime -Ptarget=neoforge-26.2 publish
./gradlew -p runtime -Ptarget=neoforge-26.2 tck -Peula=true
```

| 場所 | 中身 |
| --- | --- |
| `settings.gradle.kts` | `gradle/targets.toml` を読み、道具のスクリプトとソースのフォルダを選ぶ |
| `tools/` | 道具ごとのビルドスクリプト（NeoForge は `moddev`、NeoForge 1.20.1 だけ `moddev-legacy`、Forge は `forgegradle`）と、共通の設定（`common`）、Forge のサーバーの用意（`server`） |
| `platform/<minecraft か forge か neoforge>/<範囲>/{main,tck}/` | ソース。範囲がターゲットに合うフォルダを、すべて足す。`forge` と `neoforge` のどちらを使うかは `rules.platform` で決まる |
| `crossforge2-spi/` | ランタイムが実装する契約（SPI）。ルートのビルドに入る |
| `crossforge2-runtime-common/` | 全ターゲットの共通実装。ルートのビルドに入る |
| `build/<ターゲット>/` | 出力。`crossforge2-runtime-<ターゲット>-<版>.jar` は、API、SPI、共通ランタイムを同梱した単体の JAR。MOD ID は `crossforge2` |

## platform/ の中の探し方

- フォルダの名前は、Minecraft のバージョンの範囲です。`1.19.3-1.20.1`（両端を含む）、`26.1+`（以降すべて）、`1.19.4`（その版だけ）の 3 通りです。
- 1 つのターゲットには、範囲に合うフォルダがすべて足されます。1 つを選ぶのではありません。選び間違いは、クラスの重複か不足として、コンパイルで止まります。
- 一覧は文字の順に並ぶので、`1.21.11` は `1.21.2` より前に出ます。バージョンの順ではありません。
- 同じクラスの、バージョンごとの実装を全部見るには、リポジトリのルートで次を実行します。

```bash
git ls-files "runtime/platform/*/PlatformRecipes.java"
```

## 同時に動かす、まとめて動かす

違うターゲットを同時に動かすときは、Gradle の作業フォルダを分けます。サーバーを起動するもの（`tck`、`tckNetwork`、`tckSoak`、`tckCompat`）は、`-PtckPort`（既定は 25599）でポートも分けます。

```bash
./gradlew -p runtime -Ptarget=forge-1.19.2 --project-cache-dir runtime/build/forge-1.19.2/.gradle publish
```

ターゲットを選んで、ビルドから適合性テストまでをまとめて動かすには `./gradlew :crossforge-tck-runner:run --args="--eula"` を使います。オプションは [25 章](../docs/design/25-all-versions.md) の「71 を回すコマンド」にあります。

ターゲットの足し方は [docs/adding-a-target.md](../docs/adding-a-target.md)、設計は [25 章](../docs/design/25-all-versions.md) にあります。
