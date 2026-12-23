# 設計資料

- 設計書: <https://claude.ai/artifact/KhqVp3hPtTRz8kkv5CAGic>
- 章ごとの説明: [00-overview.md](00-overview.md)
- MOD を作る人向けの文書: [guide/README.md](guide/README.md)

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

### 固定する前に変えた API

API 1.0 を固定すると直せなくなるので、次の点を先に変えました。

- **`ModContext.service()` を外した。** 固有実装の仕組み（[14 章](14-target-specific-code.md)）がまだ無く、常に空を返すだけだった。あとから足しても互換性は壊れない。
- **`Id` が、ほかの MOD の ID も表せるようにした。** ハイフンやドットを含む ID のアイテムを持って右クリックすると、例外になっていた。登録に使える名前の制限は `Registrar` に移した（CF2103）。
- **登録した時点の定義を使う。** `ItemDef` と `BlockDef` に `copy()` を足し、ランタイムが登録時に写し取る。使い回した定義の結果が、ターゲットによって違っていた。
- **空のスタックへの書き込みは何もしない。** 26.2 では、ゲーム全体で共有される空のスタックを書き換えていた。
- **保存できる文字列の長さを決めた。** UTF-8 で 32767 バイトまで。1.12.2 の NBT と 26.2 の通信の両方で安全な長さにした。
- **Capability Matrix から、API の無い機能を外した。** `modern.*` などに「使える」と答えていた。

### 通信の形

設計書は、networking を「payload 登録型を手本にした型付きメッセージ」とだけ書いていました。向きごとに型を分け、変換と検査をすべて `crossforge-runtime-common` に置く形にしています。ターゲットごとの実装はバイト列の送受信だけです（[7 章](07-api-design.md)）。

### API 1.0 を出す条件

設計書は、外部の試用で core の破壊的な変更が要らないと分かってから、API を凍結する計画でした（[20 章](20-roadmap.md)）。試用を待たずに、候補版を 3 回レビューして直したあとで、1.0.0 を出しました（2026-12-18）。試用で破壊的な変更が要ると分かったときは、1.0 を変えずに API 2.0 として扱います（[17 章](17-compatibility-policy.md)）。

### 第三ターゲット

設計書 20 章は、Phase 5 で足すターゲットの候補に Forge 1.20.1 を挙げていました。NeoForge 1.21.1 を足しています（2026-12-21）。中間の世代で、Data Attachment、Data Component、payload による通信が 26.2 と同じ仕組みで使えます。

SPI、API、共通ランタイム、CLI、検査器は変えていません。追加に要したのは [adding-a-target.md](adding-a-target.md) の手順の範囲だけです。

### 1.12.2 の Forge の版

RetroFuturaGradle 2.0.6 が 14.23.5.2847 に固定しているため、`crossforge.toml` の例にあった 14.23.5.2860 は使えません。2847 はビルドに使う版です。利用者には、Log4j の対処（2856）と、その直後の不具合の修正が済んだ 14.23.5.2860 以降を勧めています。古い版でも起動は止めません。

### API 2 の Forge 1.19

24 章は、API 2 の対象を NeoForge の 2 系列だけにしていました。`forge-1.19.2` と `forge-1.19.4` を足しています（2026-12-23）。1.19 には NeoForge が無いので、Forge で動かします。

- 共通コードの Java を 21 から 17 に下げました。1.19 の Forge が Java 17 で動くためです。ツールと CLI は 21 のままです。
- 17 章の「現代側は 2 本まで」は、NeoForge の系列だけに数えます。Forge 1.19 は、API 1 の 1.12.2 と同じく、旧版側として別に数えます。
- `modern.data-attachment` と、保存していない値の既定値（`itemdata.default-on-item`）は、1.19 では `emulated` です。Data Attachment と Data Component が無いので、プレイヤーの永続データと NBT で同じ振る舞いにしています（[24 章](24-api-2.md) の「Forge 1.19」）。
- SPI、共通ランタイム、CLI、検査器は変えていません。API に足したのは `Target` の 2 つの定数だけで、ほかは [adding-a-target.md](adding-a-target.md) の手順の範囲です。

## Phase 0 の確認項目

- [x] 1.12.2 のビルドがクリーンな環境から再現できる（RetroFuturaGradle 2.0.6、Forge 14.23.5.2847、MCP stable_39）
- [x] 空の MOD が両ターゲットの dedicated server に読み込まれる
- [ ] 2 つのターゲットのビルドを 1 つの IDE プロジェクトに読み込める（Gradle の複合ビルドとしての同居は確認済み。IntelliJ IDEA での読み込みが未確認）
- [x] mapping 連鎖（1.12.2 から 26.2）の到達率を測る（クラス 53%、メソッド 42%、フィールド 41%。[9 章](09-mapping-pipeline.md)）

## 決定事項

Phase 3 を始めるときに確定しました（2026-12-17）。

| 項目 | 決定 |
| --- | --- |
| Maven のグループID とパッケージ | `net.reiga7953` と `net.reiga7953.crossforge` |
| ライセンス | MIT |
| API 1.0 の現代側の基準 | 26.2 のまま出す。26.3 以降は固定後にターゲットとして足す |
| テストMOD のレシピ素材 | 鉄と棒。バニラの銅は 1.12.2 に無いため |
| 音声の中立形式 | バニラの音声の別名（`crossforge:alias`）だけ。自作の音声は 1.1 以降に、互換を保って足す |
| クリエイティブタブ | 8 区分と、両ランタイムの今の対応表 |

Phase 5 を始めるときに確定しました（2026-12-21）。

| 項目 | 決定 |
| --- | --- |
| 第三ターゲット | NeoForge 1.21.1（NeoForge 21.1.268、JDK 21） |
| 1.21.1 での `modern.data-attachment` | native。26.2 と同じく NeoForge の Data Attachment で実装する |

Phase 6 を始めるときに確定しました（2026-12-23）。設計は [24 章](24-api-2.md) にあります。

| 項目 | 決定 |
| --- | --- |
| API 2 の対象 | `neoforge-1.21.1` と `neoforge-26.2`。1.12.2 は外す（Forge 1.19 の 2 つを、あとで足した。下の表） |
| API 2 の共通コードの Java | Java 21（あとで 17 に変えた。下の表） |
| API 1 の LTS | API 2.0 の正式版から 12 か月。不具合とセキュリティの修正だけ |
| API 1 と API 2 の混在 | 並べて入れられる。API 2 は別のパッケージ（`net.reiga7953.crossforge2`）と別の MOD ID（`crossforge2`）にする |
| 進める順 | API 1.1 を `1.1.0` として固定してから、API 2 の実装を始める。API 1.2 は作らず、LTS の間は `1.1.x` だけを直す |

1.19 を足すときに確定しました（2026-12-23）。

| 項目 | 決定 |
| --- | --- |
| API 2 に足すターゲット | `forge-1.19.2`（Forge 43.5.2）と `forge-1.19.4`（Forge 45.4.5）。どちらも JDK 17 |
| API 2 の共通コードの Java | Java 17。対象のうち最も古い Forge 1.19 に合わせる |
| 「現代側は 2 本まで」 | NeoForge の系列だけに数える。Forge 1.19 は旧版側として別に数える |
| 1.19 での `modern.data-attachment` | `emulated` |

## 未決定事項

- [ ] 1.12.2 で、古い Forge での起動を止めるか。いまは 14.23.5.2860 以降を勧めるだけにしている
- [ ] 種類を NBT で区別するアイテム（ポーション、スポーンエッグなど）を、レシピの素材にできるようにするか
- [ ] ブロックに必要な道具の等級（鉄以上、など）を API に入れるか。API 1 には入れず、API 2 で `ToolTier` を足す案を [24 章](24-api-2.md) に書いた
- [ ] API 1.1 に入れる範囲。`modern.datapack-registry`、自作の音声、サーバーから大きなデータを送る方法は、まだ入れていない
- [ ] 公開の場所（Maven リポジトリ、配布ページ、報告の受付先）
- [ ] 移行を助ける `crossforge migrate` を作るか
- [ ] API 2 のコンテンツID対応表に、1.12.2 に無かったアイテム（銅など）をいつ、どこまで足すか
- [ ] API 2 での `forge-1.19.2` と `forge-1.19.4` の段階。2.0 の機能はすべて満たすが、2.x の新モジュールに対応し続けるか（Active）、1.12.2 のように約束しないか（Maintenance 相当）
- [ ] 1.19 のワールドを 1.21.1 以降に上げたときに、アイテムのデータとプレイヤーのデータを引き継ぐか。いまは保存の場所が違い、引き継がない
