# 15. エラー診断設計

> **実装の状況**
>
> - 使っている番号は CF1001 から CF1008、CF1101、CF1102、CF1201、CF1202、CF1301 から CF1309、CF1501 から CF1505、CF1601 から CF1603、CF2001 から CF2004、CF2101 から CF2113、CF2203 から CF2207、CF2301、CF2302、CF2401、CF2402。CF1203（非推奨の API）と CF14xx（固有実装）は、対象になる機能がまだ無い。CF1306（`crossforge/blockstates/` の誤り）は [26 章](26-machines-api.md) の「見た目の中立形式」にある。CF1307（`crossforge/entity_models/` と画像の誤り）と CF1308（`crossforge/spawns/` の誤り）は [36 章](36-mobs.md) に、CF1309（`crossforge/values/` の誤り）は [42 章](42-values-and-chunk-data.md) にある。CF1305 は、バニラに中身が無く、MOD の `tags` にも無い素材の総称を、レシピで使ったときの警告。コードを読まない `crossforge sync` では、出さない。API 2 では、API 1 の MOD（`crossforge.api` が `"1.x"`）を CF1002 で止める。CF1008（前提にする MOD を読めない、版が範囲の外、そのターゲットの JAR が無い）は [40 章](40-mod-dependencies.md) にある。
> - CF1102（Java 8 に下げると toString が落ちる record）、CF1503（下げた JAR から、その Java にも JAR にも前提MODなどにも無いものを参照）、CF1504（ターゲットの Java より新しいクラスファイル）、CF1505（動いている JDK で古い Java の API の一覧を読めない）は、検査器の `DowngradeCheck` にある。CrossForge 自身の共通コードを下げるときと、Java 17 より古いターゲットを含む MOD の `build` で使う（[25 章](25-all-versions.md) の「MOD のビルド」）。下げるのは生成したビルドの中の別の JVM なので、そこで表示した診断を CLI が読み戻して、ほかの診断と同じ形で出す。
> - 4 点のうち手段は、`Diagnostic` を作るときに必ず渡す形にしてある。CLI は該当する行の内容も表示する。桁を指す `^` は出さない。
> - 出力例の `ifSupported` は、実際には `Capabilities.ifUsable` という名前になっている。問い合わせている Capability については、CF1201 も CF1202 も出さない。
> - 生成コードが原因でターゲットのビルドが失敗しないよう、`mod.entrypoint` を先に調べる（CF1002）。それでも失敗したら CF1501 で、共通ソースか `crossforge.toml` の行と、Gradle が示した原因を表示する。
> - 実行時の警告は 6 つ。道具の性能（`GearDef.stats`）、アイテムの色（`ItemDef.colors`）、落とす物（`GearDef.changeDrops`）、装備の力と説明（`Equipment.bonuses` と `tooltip`）を決める処理が使えない値を返したときの CF2206（アイテムごとに 1 回。[38 章](38-gear.md)、[43 章](43-equipment-enchantments-loot.md)）、チェストの戦利品に足す下準備ができないときの CF2207（[43 章](43-equipment-enchantments-loot.md)）、データパックの機械のレシピか値の表を読めないときの CF2401（MOD の JAR の中のレシピなら、警告ではなく起動を止める）、保存されたブロックの内容か、ワールドに保存した値を直したときの CF2402、読めないメッセージか `synced` の値を受け取ったときの CF2301、開発環境で窓口（`CrossItemStack` など）をイベントのあとに使った場合の CF2203。CF2203 は、使った場所ごとに 1 回出す。配布した環境では調べないが、`-Dcrossforge.strict=true` を付けると調べて例外にする。
> - 起動を止めるエラーは、両ターゲットともローダーのエラー画面に番号と対処が出ることを確認した。1.12.2 は、専用の例外に替えないとクラッシュレポートになる。1.21.1 の CF2104 は、dedicated server では読み込みのエラーとして、ログとクラッシュレポートに番号と対処が出ることを確かめた。

診断は番号、原因、場所、取れる手段の4点を必ず持ち、ビルド時に出せるものは実行時まで持ち越さない。

| 番号帯 | 段階 | 例 |
| --- | --- | --- |
| CF10xx | 設定 | CF1001 `crossforge.toml` か `--target` のターゲットが未知。`--target` のターゲットが `crossforge.toml` に無いときも。CF1008 前提にする MOD の誤り |
| CF11xx | 共通コード検査 | CF1101 共通コードからのプラットフォーム参照 |
| CF12xx | Capability | CF1201 unsupported な機能の使用、CF1202 limited の警告 |
| CF13xx | コンテンツ生成 | CF1301 対応表に無い中立ID、CF1306 blockstate の誤り、CF1307 生き物のモデルの誤り、CF1308 生き物の湧きの誤り、CF1309 値の表の誤り |
| CF14xx | 固有実装 | CF1401 必須サービスの実装欠落 |
| CF15xx | ターゲットビルド | CF1501 ターゲットの Gradle ビルド失敗(元のログを添付) |
| CF16xx | xref | CF1602 対応表のデータが無い |
| CF20xx | 実行時の起動 | CF2001 SPI 不一致、CF2002 API 範囲外 |
| CF21xx | 実行時の登録 | CF2101 凍結後の登録、CF2105 ブロックエンティティの無いブロックの状態が多すぎる、CF2106 ブロック（明るさと形）、ブロックエンティティ、画面の定義の誤り、CF2107 使えない総称、対応表に無い `vanillaBlock` と `vanillaItem`、CF2108 鉱石の一覧の誤り、CF2109 生き物の定義の誤りと、1.12.2 で 33 種類目の登録、CF2110 性能がデータで決まる道具の定義の誤り、CF2111 飛んでいく弾の定義の誤り（[41 章](41-plants-and-projectiles.md)）、CF2112 エンチャントの定義の誤り、CF2113 生き物の成長の段と、乗る設定（`MobRide`）の誤り（[44 章](44-mob-growth-and-riding.md)） |
| CF22xx | 実行時の誤用 | CF2203 ラッパーの保持、CF2204 宣言していないデータ、インベントリ、レシピの項目の使用、CF2205 持ち主かチャンクごとのデータを、サーバーのスレッドの外かクライアント側で使った、CF2206 道具の性能、アイテムの色、落とす物、装備の力と説明を決める処理が、例外を投げたか、使えない値を返した、CF2207 チェストの戦利品に足す下準備の失敗 |
| CF23xx | 通信 | CF2301 読めないメッセージと、読めない `synced` の値 |
| CF24xx | ブロックの内容とデータパック | CF2401 機械のレシピか値の表を読めない、CF2402 保存された内容を直した |

ビルド時の出力例。

```text
error[CF1201]: 'modern.data-attachment' は forge-1.12.2 で unsupported です
  --> src/common/java/com/example/ExampleMod.java:42
   |
42 |         ctx.attachments().register("mana", DataType.INT);
   |             ^^^^^^^^^^^ crossforge-modern の API
   |
   = 対応状況: forge-1.12.2 unsupported / neoforge-26.2 native
   = 手段 1: ctx.capabilities().ifSupported("modern.data-attachment", ...) で囲み、fallback を書く
   = 手段 2: @TargetService として切り出し、src/forge1122/java に固有実装を置く
   = 手段 3: crossforge.toml から forge-1.12.2 を外す
```

実行時の診断は3つの経路で出す。起動を止めるものはローダーのエラー画面に番号と短い説明を出す。止めないものはログに1回だけ出す。開発環境では `-Dcrossforge.strict=true` で警告を例外に格上げできる。ターゲットの Gradle ビルドが失敗したときは、生成コードの行を元の共通ソースや `crossforge.toml` の行へ対応づけて表示する。
