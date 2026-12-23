# CrossForge

単一の共通ソースから、Minecraft のバージョンごとに別々の MOD の JAR を生成するフレームワークです。

`main` は API 2（CrossForge 2）の開発版 `2.0.0-alpha.1` です。ターゲットは次の 4 つです。

- Forge 1.19.2
- Forge 1.19.4
- NeoForge 1.21.1
- NeoForge 26.2

Forge 1.12.2 を含む API 1（CrossForge 1.x）は `1.1.0` で固定しました。`v1.1.x` のタグから不具合の修正だけを続けます（API 2.0 の正式版から 12 か月）。API 2 の決定と設計は [docs/24-api-2.md](docs/24-api-2.md) にあります。

MOD 作者は CrossForge の API だけで共通コードを書きます。共通コードは Minecraft に依存しない Java 17 のライブラリとして 1 回だけコンパイルされ、同じクラスファイルがすべての JAR に入ります。Minecraft との接点は、ターゲットごとの前提MOD（ランタイム）が持ちます。API 2 の前提MODは MOD ID が `crossforge2` で、API 1 の前提MODと並べて入れられます。

MOD を作る人は [docs/guide/README.md](docs/guide/README.md) から読んでください。以下は、CrossForge 自体を開発する人向けの説明です。

## 現在の状態

アイテム、単純なブロック、レシピ、右クリック、耐久、ItemStack のデータ、音声の別名、通信、プレイヤーに保存するデータがすべてのターゲットで動きます。レシピと音声では、各バージョンにあるバニラの要素を `cf:stick` のような中立IDで指定できます。公開はまだしていません。

| 部分 | 状態 |
| --- | --- |
| API 2.0（core、item-data、events、registry、content、networking、modern） | 実装済み。開発版なので形は変わりうる。いまの形は `api/api-2.0.txt` に記録してある |
| ランタイム（forge-1.19.2、forge-1.19.4、neoforge-1.21.1、neoforge-26.2） | 実装済み。すべて適合性テストに合格 |
| CLI | `build`、`sync`、`ide`、`xref` は実装済み |
| 生成器、検査器 | 実装済み。ターゲット固有のソースには未対応 |
| 適合性テスト（TCK） | dedicated server と、通信には実際のクライアントを使って自動実行。Forge 1.19 のサーバーは Forge のインストーラーで作り、配るのと同じ JAR で動かす。API 1 との混在と、API 1 で保存したデータの引き継ぎも `tckCompat` で確かめる（NeoForge のターゲットだけ）。CI は未整備 |

## フォルダ構成

```text
crossforge/
├─ api/                 MOD が依存する API。Java 17、Minecraft 依存なし
│  ├─ crossforge2-core
│  ├─ crossforge2-item-data
│  ├─ crossforge2-events
│  ├─ crossforge2-registry
│  ├─ crossforge2-content
│  ├─ crossforge2-networking
│  └─ crossforge2-modern      API 1 では 1.12.2 で使えなかった機能
├─ spi/
│  └─ crossforge2-spi   backend が実装する契約
├─ runtime/
│  ├─ crossforge2-runtime-common
│  ├─ runtime.gradle.kts                   ターゲット別ランタイムの共通設定
│  ├─ forge-server.gradle.kts              Forge 1.19 の適合性テストのサーバー
│  ├─ crossforge2-runtime-forge-1.19.2     独立した Gradle ビルド
│  ├─ crossforge2-runtime-forge-1.19.4     独立した Gradle ビルド
│  ├─ crossforge2-runtime-neoforge-1.21.1  独立した Gradle ビルド
│  └─ crossforge2-runtime-neoforge-26.2    独立した Gradle ビルド
├─ tooling/             ビルド時だけ動くツールとデータ。ゲームに入らないので名前は crossforge-* のまま
│  ├─ crossforge-project    crossforge.toml の読み込みと診断
│  ├─ crossforge-cli
│  ├─ crossforge-generators
│  ├─ crossforge-verifier
│  ├─ crossforge-capability-db
│  ├─ crossforge-content-db
│  └─ crossforge-xref        1.12.2 の名前から 26.2 の候補を引く
├─ testkit/
│  └─ crossforge2-tck
├─ examples/
│  └─ example-mod       テストMOD（copper_hammer と copper_bell）
└─ docs/
```

モジュール間の依存は一方向です。

```text
crossforge2-core ← crossforge2-item-data ← crossforge2-events ← crossforge2-registry ← crossforge2-spi ← crossforge2-runtime-common
```

## ビルド

Gradle は JDK 25 で動かします。コンパイルに使う JDK（17、21、25）は Gradle の toolchain が選び、無ければ取得します。依存とプラグインの版は `gradle/libs.versions.toml` にまとめています。

```bash
# ツールと共通ランタイム
./gradlew build

# ターゲット別ランタイム
./gradlew -p runtime/crossforge2-runtime-forge-1.19.2 publish
./gradlew -p runtime/crossforge2-runtime-forge-1.19.4 publish
./gradlew -p runtime/crossforge2-runtime-neoforge-1.21.1 publish
./gradlew -p runtime/crossforge2-runtime-neoforge-26.2 publish

# テストMODを全ターゲット向けにビルドする。出力先は examples/example-mod/build/crossforge/
./gradlew :crossforge-cli:run --args="build --project examples/example-mod"
```

MOD 作者に渡す配布物は、上の手順のあとで作ります。`tooling/crossforge-cli/build/distributions/` に ZIP ができます。

```bash
./gradlew :crossforge-cli:distZip
```

適合性テストは開発用のサーバーを起動します。[Minecraft EULA](https://aka.ms/MinecraftEULA) に同意する場合だけ `-Peula=true` を付けてください。

```bash
./gradlew -p runtime/crossforge2-runtime-forge-1.19.2 tck -Peula=true
./gradlew -p runtime/crossforge2-runtime-forge-1.19.4 tck -Peula=true
./gradlew -p runtime/crossforge2-runtime-neoforge-1.21.1 tck -Peula=true
./gradlew -p runtime/crossforge2-runtime-neoforge-26.2 tck -Peula=true

# 通信。ゲームのクライアントが開き、このPCのサーバーに接続して自動で終わる
./gradlew -p runtime/crossforge2-runtime-forge-1.19.2 tckNetwork -Peula=true
./gradlew -p runtime/crossforge2-runtime-forge-1.19.4 tckNetwork -Peula=true
./gradlew -p runtime/crossforge2-runtime-neoforge-1.21.1 tckNetwork -Peula=true
./gradlew -p runtime/crossforge2-runtime-neoforge-26.2 tckNetwork -Peula=true
```

## 診断

問題は `CF1301` のような番号と、場所、対処を添えて表示します。番号の一覧は [docs/15-diagnostics.md](docs/15-diagnostics.md) にあります。開発用のゲームを `-Dcrossforge.strict=true` で起動すると、API の誤用の警告が例外になります。

## 設計

設計の全体は [docs/README.md](docs/README.md) から辿れます。01 章から 23 章は API 1 の設計で、API 2 での違いは [24 章](docs/24-api-2.md) にあります。ターゲットを足す手順は [docs/adding-a-target.md](docs/adding-a-target.md) にあります。

## ライセンス

[MIT License](LICENSE) です。配布物に含まれるほかのソフトウェアは [THIRD-PARTY-NOTICES.md](THIRD-PARTY-NOTICES.md) にあります。
