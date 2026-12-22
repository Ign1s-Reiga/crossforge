# CrossForge

単一の共通ソースから、Minecraft のバージョンごとに別々の Forge 系 MOD の JAR を生成するフレームワークです。

ターゲットは次の 3 つです。NeoForge 1.21.1 は、ターゲットを足せる形になっているかを確かめるために、あとから足しました（Phase 5）。

- Minecraft Forge 1.12.2
- NeoForge 1.21.1
- NeoForge 26.2

MOD 作者は CrossForge の API だけで共通コードを書きます。共通コードは Minecraft に依存しない Java 8 のライブラリとして 1 回だけコンパイルされ、同じクラスファイルが両方の JAR に入ります。Minecraft との接点は、ターゲットごとの前提MOD（ランタイム）が持ちます。

MOD を作る人は [docs/guide/README.md](docs/guide/README.md) から読んでください。以下は、CrossForge 自体を開発する人向けの説明です。

## 現在の状態

アイテム、単純なブロック、レシピ、右クリック、耐久、ItemStack のデータ、音声の別名がすべてのターゲットで動きます。API 1 のいまの正式版は `1.1.0` で、API 1.0 に通信と現代版だけの機能（API 1.1）を加えたものです。API 1 の最後のマイナー版で、このあとは不具合の修正だけをします。レシピと音声では、すべてのバージョンにあるバニラの要素を `cf:stick` のような中立IDで指定できます。公開はまだしていません。

| 部分 | 状態 |
| --- | --- |
| API 1.0（core、item-data、events、registry） | アイテムと、状態を持たない立方体のブロックは実装済み。1.0 として記録した形から変わると、テストが失敗する |
| API 1.1（networking、modern） | 通信と、プレイヤーに保存するデータ（1.21.1 と 26.2 だけ）を実装済み。`1.1.0` で固定した |
| ランタイム（forge-1.12.2、neoforge-1.21.1、neoforge-26.2） | 実装済み。すべて適合性テストに合格 |
| CLI | `build`、`sync`、`ide`、`xref` は実装済み |
| 生成器、検査器 | 実装済み。ターゲット固有のソースには未対応 |
| 適合性テスト（TCK） | dedicated server と、通信には実際のクライアントを使って自動実行。CI は未整備 |

## フォルダ構成

```text
crossforge/
├─ api/                 MOD が依存する API。Java 8、Minecraft 依存なし
│  ├─ crossforge-core
│  ├─ crossforge-item-data
│  ├─ crossforge-events
│  ├─ crossforge-registry
│  ├─ crossforge-content
│  ├─ crossforge-networking   API 1.1
│  └─ crossforge-modern       API 1.1。現代版だけの機能
├─ spi/
│  └─ crossforge-spi    backend が実装する契約
├─ runtime/
│  ├─ crossforge-runtime-common
│  ├─ runtime.gradle.kts                  ターゲット別ランタイムの共通設定
│  ├─ crossforge-runtime-forge-1.12.2     独立した Gradle ビルド
│  ├─ crossforge-runtime-neoforge-1.21.1  独立した Gradle ビルド
│  └─ crossforge-runtime-neoforge-26.2    独立した Gradle ビルド
├─ tooling/             ビルド時だけ動くツールとデータ
│  ├─ crossforge-project    crossforge.toml の読み込みと診断
│  ├─ crossforge-cli
│  ├─ crossforge-generators
│  ├─ crossforge-verifier
│  ├─ crossforge-capability-db
│  ├─ crossforge-content-db
│  └─ crossforge-xref        1.12.2 の名前から 26.2 の候補を引く
├─ testkit/
│  └─ crossforge-tck
├─ examples/
│  └─ example-mod       テストMOD（copper_hammer と copper_bell）
└─ docs/
```

モジュール間の依存は一方向です。

```text
crossforge-core ← crossforge-item-data ← crossforge-events ← crossforge-registry ← crossforge-spi ← crossforge-runtime-common
```

## ビルド

Gradle は JDK 25 で動かします。コンパイルに使う JDK（8、17、25）は Gradle の toolchain が選び、無ければ取得します。依存とプラグインの版は `gradle/libs.versions.toml` にまとめています。

```bash
# ツールと共通ランタイム
./gradlew build

# ターゲット別ランタイム。1.12.2 は初回だけ逆コンパイルで数分かかる
./gradlew -p runtime/crossforge-runtime-forge-1.12.2 publish
./gradlew -p runtime/crossforge-runtime-neoforge-1.21.1 publish
./gradlew -p runtime/crossforge-runtime-neoforge-26.2 publish

# テストMODを全ターゲット向けにビルドする。出力先は examples/example-mod/build/crossforge/
./gradlew :crossforge-cli:run --args="build --project examples/example-mod"
```

MOD 作者に渡す配布物は、上の手順のあとで作ります。`tooling/crossforge-cli/build/distributions/` に ZIP ができます。

```bash
./gradlew :crossforge-cli:distZip
```

適合性テストは開発用のサーバーを起動します。[Minecraft EULA](https://aka.ms/MinecraftEULA) に同意する場合だけ `-Peula=true` を付けてください。

```bash
./gradlew -p runtime/crossforge-runtime-forge-1.12.2 tck -Peula=true
./gradlew -p runtime/crossforge-runtime-neoforge-1.21.1 tck -Peula=true
./gradlew -p runtime/crossforge-runtime-neoforge-26.2 tck -Peula=true

# 通信。ゲームのクライアントが開き、このPCのサーバーに接続して自動で終わる
./gradlew -p runtime/crossforge-runtime-forge-1.12.2 tckNetwork -Peula=true
./gradlew -p runtime/crossforge-runtime-neoforge-1.21.1 tckNetwork -Peula=true
./gradlew -p runtime/crossforge-runtime-neoforge-26.2 tckNetwork -Peula=true
```

## 診断

問題は `CF1301` のような番号と、場所、対処を添えて表示します。番号の一覧は [docs/15-diagnostics.md](docs/15-diagnostics.md) にあります。開発用のゲームを `-Dcrossforge.strict=true` で起動すると、API の誤用の警告が例外になります。

## 設計

設計の全体は [docs/README.md](docs/README.md) から辿れます。1.7.10 などのターゲットを足す手順は [docs/adding-a-target.md](docs/adding-a-target.md) にあります。

## ライセンス

[MIT License](LICENSE) です。配布物に含まれるほかのソフトウェアは [THIRD-PARTY-NOTICES.md](THIRD-PARTY-NOTICES.md) にあります。
