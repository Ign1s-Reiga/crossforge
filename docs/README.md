# 設計資料

- 設計書: <https://claude.ai/artifact/KhqVp3hPtTRz8kkv5CAGic>
- 章ごとの説明: [00-overview.md](00-overview.md)

## 設計書からの変更点

### 機能モジュールの入口の取り方

設計書 7 章では `ModContext` が `registrar()` を直接持っていました。この形だと `crossforge-core` が `crossforge-registry` に依存し、`crossforge-registry` も `crossforge-core` に依存するため、モジュールが循環します。

雛形では次の形にしています。

```java
Registrar r = ctx.module(Registrar.class);
```

core は個々の機能モジュールを知らないので、新しいモジュールを足しても core は変わりません。

### ワールドとプレイヤーの型の置き場所

`CrossWorld`、`CrossPlayer`、`CrossSound`、`Position`、`SoundCategory`、`Handle` は `crossforge-core` に置いています。item-data、events、registry のすべてから参照されるためです。

### SPI から外したもの

`CrossForgeBackend.capabilities()` と `RegistryBackend.freeze()` は、どのターゲットでも同じ処理になるため `crossforge-runtime-common` に移しました。代わりに、物理サイドを返す `physicalSide()` を足しています。ターゲットを足すときに書く量を減らすためです。

### 共通コードのクラスファイルの扱い

設計書 9 章は「共通コードは reobf の対象外になる」としていましたが、RetroFuturaGradle の reobf は JAR 内の全クラスを書き換えます。両ターゲットで同じバイト列にするため、最後に元のクラスファイルを入れ直しています。

### 耐久値

1.12.2 の `ItemStack#damageItem` は、残りが 0 になってもその場では壊しません。API の約束（0 になれば破壊）と 26.2 の挙動に合わせ、1.12.2 のランタイムで補っています。

### ブロックの定義

設計書は `BlockDef` の中身を決めていませんでした。音、道具、ドロップの条件を 1 つずつ指定するのではなく、材質（`BlockMaterial`）でまとめて指定する形にしています。両バージョンで仕組みが違い、個別に指定すると片方で表せない組み合わせができるためです。

26.2 のドロップと採掘道具は、本来はデータパックで定義します。共通コードに一度書けば済むように、ランタイムが `BlockDef` から組み立てています（[8 章](08-backend-spi.md)）。

### 中立ID の付け方

設計書は `cf:` ID の付け方を決めていませんでした。26.2 の ID とタグの名前空間を `cf:` に替えたものに統一しています。表を見なくても名前が分かり、書き間違えても近い ID を診断で示せます（[9 章](09-mapping-pipeline.md)）。

### 保持したラッパーの検査

設計書は、保持したラッパーの使用を backend が警告する前提でした。動的プロキシで包む形にして `crossforge-runtime-common` だけで実装したので、ターゲットごとの作業は要りません。遅くなるため、開発環境と `-Dcrossforge.strict=true` のときだけ働きます（[15 章](15-diagnostics.md)）。

### 1.12.2 の Forge の版

RetroFuturaGradle 2.0.6 が 14.23.5.2847 に固定しているため、`crossforge.toml` の例にあった 14.23.5.2860 は使えません。2847 はビルドに使う版です。利用者に求める最小の版は、Log4j の対処を含めて未決定です。

## Phase 0 の確認項目

- [x] 1.12.2 のビルドがクリーンな環境から再現できる（RetroFuturaGradle 2.0.6、Forge 14.23.5.2847、MCP stable_39）
- [x] 空の MOD が両ターゲットの dedicated server に読み込まれる
- [ ] 2 つのターゲットのビルドを 1 つの IDE プロジェクトに読み込める（Gradle の複合ビルドとしての同居は確認済み。IntelliJ IDEA での読み込みが未確認）
- [ ] mapping 連鎖（1.12.2 から 26.2）の到達率を測る

## 未決定事項

- [ ] MVP のレシピ素材。バニラの銅は 1.12.2 に無い。仮に鉄インゴットと棒にしている。元の `II / S / S` の形はバニラの鉄のクワと同じだったため、`III / ISI / S` に変えた。銅に替える場合も、26.2 の銅の道具と重ならない形にする
- [ ] カスタム音声の中立形式（`sounds.json` と音声ファイルの置き場所）。仮に、バニラの音声を別名で使う `crossforge:alias` だけを用意した
- [ ] クリエイティブタブの対応表。両ランタイムに仮の対応を入れてある
- [ ] 1.12.2 で利用者に求める最小の Forge ビルド
- [ ] 種類を NBT で区別するアイテム（ポーション、スポーンエッグなど）を、レシピの素材にできるようにするか
- [ ] ブロックに必要な道具の等級（鉄以上、など）を API に入れるか
- [ ] Maven のグループID。仮に `dev.crossforge` としている
- [ ] プロジェクトのライセンス
