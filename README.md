# CrossForge

単一の共通ソースから、Minecraft のバージョンごとに別々の MOD の JAR を生成するフレームワークです。

`main` は API 2（CrossForge 2）の正式版 `2.0.0` です。ターゲットは次の 71 個です。

- Forge 1.12.2、1.13.2、1.14.2 から 1.14.4、1.15 から 1.15.2、1.16.1 から 1.16.5、1.17.1、1.18 から 1.18.2、1.19 から 1.19.4、1.20 から 1.20.4、1.20.6、1.21、1.21.1、1.21.3 から 1.21.11、26.1 から 26.4.1（46 個）
- NeoForge 1.20.1 から 1.20.6、1.21 から 1.21.11、26.1 から 26.4.1（25 個）。このうち 1.20.3、1.20.5、1.21.2、1.21.6、1.21.7、1.21.9、26.1、26.1.1、26.4、26.4.1 は、NeoForge が beta

API 1（CrossForge 1.x。Forge 1.12.2、NeoForge 1.21.1、26.2）は `1.1.0` で固定しました。`v1.1.x` のタグから不具合の修正だけを続けます（API 2.0 の正式版から 12 か月）。API 2 の決定と設計は [docs/design/24-api-2.md](docs/design/24-api-2.md) にあります。

MOD 作者は CrossForge の API だけで共通コードを書きます。共通コードは Minecraft に依存しない Java 17 のライブラリとして 1 回だけコンパイルされ、同じクラスファイルが JAR に入ります。Java 8 で動く 1.16.5 までの Forge の JAR には、そのクラスファイルを Java 8 向けに変換したものが入ります。Java 16 で動く 1.17.1 も同じです。Minecraft との接点は、ターゲットごとの前提MOD（ランタイム）が持ちます。API 2 の前提MODは MOD ID が `crossforge2` で、API 1 の前提MODと並べて入れられます。

MOD を作る人は [docs/guide/README.md](docs/guide/README.md) から読んでください。以下は、CrossForge 自体を開発する人向けの説明です。

## 現在の状態

アイテム、向きなどの状態を持つブロック、データとインベントリを持つブロック、そのブロックの画面、レシピ、右クリック、耐久、ItemStack のデータ、音声の別名、通信、プレイヤーに保存するデータがすべてのターゲットで動きます。レシピと音声では、各バージョンにあるバニラの要素を `cf:stick` のような中立IDで指定できます。配布物は [Releases](https://github.com/Ign1s-Reiga/crossforge/releases) にあります。

| 部分 | 状態 |
| --- | --- |
| API 2.0（core、item-data、events、registry、content、networking、modern） | 実装済み。2.0.0 で固定した。約束した形は `api/api-2.0.txt` に記録してある |
| 機械を作るための API（block-entity、fluids、screens、recipes、structures、entities、mobs、gear、projectiles、equipment、enchantments、loot、world-data、values） | 実装済み。同じく 2.0.0 で固定した。ブロックの状態、データ、インベントリ、エネルギー、機械のレシピ、枠と矢印とエネルギーの棒を並べた画面、生き物とプレイヤーの操作、持ち主とチャンクごとのデータ、値の表、液体、ブロックどうしのつながりは、全ターゲットで動く（[26 章](docs/design/26-machines-api.md)） |
| ランタイム（71 ターゲット。一覧は上） | 実装済み。すべて適合性テスト（`tck` と `tckNetwork`）に合格。ターゲットごとの違いは、[25 章](docs/design/25-all-versions.md) の「検査の結果」にある |
| CLI | `build`、`sync`、`ide`、`xref` は実装済み |
| 生成器、検査器 | 実装済み。ターゲット固有のソースには未対応 |
| 適合性テスト（TCK） | dedicated server と、通信には実際のクライアントを使って自動実行。Forge のサーバーは Forge のインストーラーで作り、配るのと同じ JAR で動かす。API 1 との混在と、API 1 で保存したデータの引き継ぎも `tckCompat` で確かめる（API 1 にもある 3 つのターゲットだけ）。CI は未整備 |

## フォルダ構成

```text
crossforge/
├─ api/                 MOD が依存する API。Java 17、Minecraft 依存なし
│  ├─ crossforge2-core
│  ├─ crossforge2-item-data
│  ├─ crossforge2-events
│  ├─ crossforge2-registry
│  ├─ crossforge2-fluids
│  ├─ crossforge2-block-entity
│  ├─ crossforge2-screens
│  ├─ crossforge2-recipes
│  ├─ crossforge2-entities
│  ├─ crossforge2-mobs
│  ├─ crossforge2-gear
│  ├─ crossforge2-projectiles
│  ├─ crossforge2-equipment
│  ├─ crossforge2-enchantments
│  ├─ crossforge2-loot
│  ├─ crossforge2-world-data
│  ├─ crossforge2-values
│  ├─ crossforge2-structures
│  ├─ crossforge2-content
│  ├─ crossforge2-networking
│  └─ crossforge2-modern      API 1 では 1.12.2 で使えなかった機能
├─ runtime/
│  ├─ crossforge2-spi       backend が実装する契約
│  ├─ crossforge2-runtime-common
│  ├─ settings.gradle.kts   ターゲット別ランタイムのビルド。-Ptarget で 1 つを選ぶ
│  ├─ tools/                道具ごとのビルドスクリプトと、共通の設定
│  └─ platform/             ターゲット別ランタイムのソース。バージョンの範囲ごとのフォルダ
├─ lib/
│  └─ crossforge2-jvmdg   古い Java 向けの前提MODに入れる、JvmDowngrader の補助クラス（LGPL-2.1）
├─ tooling/             ビルド時だけ動くツールとデータ。ゲームに入らないので名前は crossforge-* のまま
│  ├─ crossforge-project    crossforge.toml の読み込みと診断
│  ├─ crossforge-cli
│  ├─ crossforge-generators
│  ├─ crossforge-verifier
│  ├─ crossforge-downgrader  共通コードを Java 8 と 16 向けに下げる
│  ├─ crossforge-capability-db
│  ├─ crossforge-content-db
│  ├─ crossforge-xref        1.12.2 の名前から 26.2 の候補を引く
│  └─ crossforge-tck-runner  ターゲットを選んで、ビルドから適合性テストまでをまとめて動かす
├─ testkit/
│  ├─ crossforge2-tck    全ターゲット共通の適合性テストの手順と期待値
│  └─ test-mods          検査用の MOD（showyard、annex、carryover-v1、carryover-v2）
├─ examples/
│  └─ example-mod       テストMOD（copper_hammer と copper_bell）
└─ docs/
   ├─ guide/           MOD を作る人向け。配布物に入る
   ├─ design/          設計書。章ごとに 1 ファイル
   └─ adding-a-target.md
```

モジュール間の依存は一方向です。

```text
crossforge2-core ← crossforge2-item-data ← crossforge2-events ← crossforge2-registry ← crossforge2-block-entity ← crossforge2-screens ← crossforge2-spi ← crossforge2-runtime-common
crossforge2-block-entity ← crossforge2-recipes ← crossforge2-spi
crossforge2-block-entity ← crossforge2-entities ← crossforge2-mobs ← crossforge2-spi
crossforge2-entities ← crossforge2-gear ← crossforge2-spi
crossforge2-block-entity ← crossforge2-projectiles ← crossforge2-spi
crossforge2-entities ← crossforge2-equipment ← crossforge2-enchantments ← crossforge2-spi
crossforge2-item-data ← crossforge2-loot ← crossforge2-spi
crossforge2-item-data ← crossforge2-world-data ← crossforge2-spi
crossforge2-core ← crossforge2-values ← crossforge2-spi
crossforge2-registry ← crossforge2-structures ← crossforge2-runtime-common
```

## ビルド

Gradle は JDK 25 で動かします。コンパイルに使う JDK（17、21、25）と、古い Java 向けの組の単体テストに使う JDK（8、16）は Gradle の toolchain が選び、無ければ取得します。依存とプラグインの版は `gradle/libs.versions.toml`、ターゲットの一覧とローダーの版は `gradle/targets.toml` にまとめています。

```bash
# ツールと共通ランタイム
./gradlew build

# ターゲット別ランタイム。上の 71 個（forge-1.21.1 など。名前は gradle/targets.toml）のそれぞれで実行する
./gradlew -p runtime -Ptarget=<ターゲット> publish

# テストMODを全ターゲット向けにビルドする。出力先は examples/example-mod/build/crossforge/
./gradlew :crossforge-cli:run --args="build --project examples/example-mod"
```

MOD 作者に渡す配布物は、上の手順のあとで作ります。`tooling/crossforge-cli/build/distributions/` に ZIP ができます。

```bash
./gradlew :crossforge-cli:distZip
```

適合性テストは開発用のサーバーを起動します。[Minecraft EULA](https://aka.ms/MinecraftEULA) に同意する場合だけ `-Peula=true` を付けてください。

```bash
# 検査用の MOD。上のテストMODと一緒に入れる
./gradlew :crossforge-cli:run --args="build --project testkit/test-mods/showyard"
# 上の MOD を前提にする MOD。続けてビルドする
./gradlew :crossforge-cli:run --args="build --project testkit/test-mods/annex"

./gradlew -p runtime -Ptarget=<ターゲット> tck -Peula=true

# 通信。ゲームのクライアントが開き、このPCのサーバーに接続して自動で終わる
./gradlew -p runtime -Ptarget=<ターゲット> tckNetwork -Peula=true

# ビルドから上の 2 つまでを、全ターゲットでまとめて動かし、結果の表を出す。--targets で絞れる
./gradlew :crossforge-tck-runner:run --args="--eula"
```

## 診断

問題は `CF1301` のような番号と、場所、対処を添えて表示します。番号の一覧は [docs/design/15-diagnostics.md](docs/design/15-diagnostics.md) にあります。開発用のゲームを `-Dcrossforge.strict=true` で起動すると、API の誤用の警告が例外になります。

## 設計

設計の全体は [docs/README.md](docs/README.md) から辿れます。01 章から 23 章は API 1 の設計で、API 2 での違いは [24 章](docs/design/24-api-2.md) にあります。ターゲットを足す手順は [docs/adding-a-target.md](docs/adding-a-target.md) にあります。

## ライセンス

[MIT License](LICENSE) です。配布物に含まれるほかのソフトウェアは [THIRD-PARTY-NOTICES.md](THIRD-PARTY-NOTICES.md) にあります。
