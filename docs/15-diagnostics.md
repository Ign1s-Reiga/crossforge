# 15. エラー診断設計

> **実装の状況**
>
> - 使っている番号は CF1001 から CF1007、CF1101、CF1201、CF1202、CF1301 から CF1304、CF1501、CF1502、CF1601 から CF1603、CF2001 から CF2004、CF2101 から CF2104、CF2203、CF2301、CF2302。CF1203（非推奨の API）と CF14xx（固有実装）は、対象になる機能がまだ無い。CF1305（1.12.2 のバニラに中身が無い素材の総称）は API 1 でだけ出る。API 2 では、API 1 の MOD（`crossforge.api` が `"1.x"`）を CF1002 で止める。
> - 4 点のうち手段は、`Diagnostic` を作るときに必ず渡す形にしてある。CLI は該当する行の内容も表示する。桁を指す `^` は出さない。
> - 出力例の `ifSupported` は、実際には `Capabilities.ifUsable` という名前になっている。問い合わせている Capability については、CF1201 も CF1202 も出さない。
> - 生成コードが原因でターゲットのビルドが失敗しないよう、`mod.entrypoint` を先に調べる（CF1002）。それでも失敗したら CF1501 で、共通ソースか `crossforge.toml` の行と、Gradle が示した原因を表示する。
> - 実行時の警告は 2 つ。読めないメッセージを受け取ったときの CF2301 と、開発環境で窓口（`CrossItemStack` など）をイベントのあとに使った場合の CF2203。CF2203 は、使った場所ごとに 1 回出す。配布した環境では調べないが、`-Dcrossforge.strict=true` を付けると調べて例外にする。
> - 起動を止めるエラーは、両ターゲットともローダーのエラー画面に番号と対処が出ることを確認した。1.12.2 は、専用の例外に替えないとクラッシュレポートになる。1.21.1 の CF2104 は、dedicated server では読み込みのエラーとして、ログとクラッシュレポートに番号と対処が出ることを確かめた。

診断は番号、原因、場所、取れる手段の4点を必ず持ち、ビルド時に出せるものは実行時まで持ち越さない。

| 番号帯 | 段階 | 例 |
| --- | --- | --- |
| CF10xx | 設定 | CF1001 `crossforge.toml` のターゲットが未知 |
| CF11xx | 共通コード検査 | CF1101 共通コードからのプラットフォーム参照 |
| CF12xx | Capability | CF1201 unsupported な機能の使用、CF1202 limited の警告 |
| CF13xx | コンテンツ生成 | CF1301 対応表に無い中立ID |
| CF14xx | 固有実装 | CF1401 必須サービスの実装欠落 |
| CF15xx | ターゲットビルド | CF1501 ターゲットの Gradle ビルド失敗(元のログを添付) |
| CF16xx | xref | CF1602 対応表のデータが無い |
| CF20xx | 実行時の起動 | CF2001 SPI 不一致、CF2002 API 範囲外 |
| CF21xx | 実行時の登録 | CF2101 凍結後の登録 |
| CF22xx | 実行時の誤用 | CF2203 ラッパーの保持 |
| CF23xx | 通信 | CF2301 読めないメッセージ |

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
