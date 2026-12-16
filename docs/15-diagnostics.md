# 15. エラー診断設計

> **実装の状況**
>
> - 使っている番号は CF1001 から CF1006、CF1101、CF1201、CF1202、CF1301 から CF1304、CF1501、CF1502、CF2001 から CF2003、CF2101、CF2102。
> - 場所は「ファイル:行」まで出す。ソースの該当行の表示、`-Dcrossforge.strict`、生成コードの行の対応づけは未実装。
> - 出力例の `ifSupported` は、実際には `Capabilities.ifUsable` という名前になっている。

診断は番号、原因、場所、取れる手段の4点を必ず持ち、ビルド時に出せるものは実行時まで持ち越さない。

| 番号帯 | 段階 | 例 |
| --- | --- | --- |
| CF10xx | 設定 | CF1001 `crossforge.toml` のターゲットが未知 |
| CF11xx | 共通コード検査 | CF1101 共通コードからのプラットフォーム参照 |
| CF12xx | Capability | CF1201 unsupported な機能の使用、CF1202 limited の警告 |
| CF13xx | コンテンツ生成 | CF1301 対応表に無い中立ID |
| CF14xx | 固有実装 | CF1401 必須サービスの実装欠落 |
| CF15xx | ターゲットビルド | CF1501 ターゲットの Gradle ビルド失敗(元のログを添付) |
| CF20xx | 実行時の起動 | CF2001 SPI 不一致、CF2002 API 範囲外 |
| CF21xx | 実行時の登録 | CF2101 凍結後の登録 |
| CF22xx | 実行時の誤用 | CF2203 ラッパーの保持 |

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
