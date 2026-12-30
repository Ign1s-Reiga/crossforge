# 13. Capability Matrix

> **実装の状況**
>
> - 公開用の一覧は [guide/capability-matrix.md](../guide/capability-matrix.md)。表から `./gradlew :crossforge-capability-db:writeMatrix` で作り、ずれはテストが見つける。
> - 表には、その API の版で使える機能だけを載せる。版ごとにファイルを分け、`api-1.1.toml` には 1.1 で増えた分だけを書く。
> - 下の表の `content.blockstate`、`modern.datapack-registry`、`legacy.metadata`、`rendering.custom`、`worldgen` は、API ができるまで載せない。
> - 表の機械可読版は `tooling/crossforge-capability-db/src/main/resources/crossforge/capabilities/api-1.0.toml` の1ファイル。`item.toml` などへの分割はしていない。
> - 状態のキーは、ターゲットの名前ではなく範囲で書く（[25 章](25-all-versions.md)）。`"*"` は、ほかの範囲に合わないターゲットすべて。
> - ある行に合う状態の無いターゲットがあれば、`unsupported` とみなさず、表の読み込みで止まる（テストも落ちる）。使えないなら `unsupported` と書く。表に無い名前を問い合わせたときは、いままでどおり `unsupported` になる。
> - 設計書の表に `itemdata.bool`、`content.model.block`、`item.use.consume` を足し、1.12.2 の `item.durability` を native から adapted に変えた（理由は [8章](08-backend-spi.md)）。
> - 状態の無いブロックの blockstate は、ブロックモデルから自動で作る。
> - `@Requires` の照合は実装済み。共通コードが同じメソッドの中で `Capabilities` に問い合わせていれば、fallback があるとみなして通す。
> - `limited` の差の内容は `notes` に日本語で書き、CF1202 がそのまま表示する。機能の一部だけに差がある場合は、`item.use.consume` のように Capability を分ける。

機能ごとの対応状態を6段階で持ち、同じデータをビルド時検査、実行時問い合わせ、ドキュメント生成の3か所で使う。

| 状態 | 意味 | ビルド時の扱い |
| --- | --- | --- |
| `native` | プラットフォームに同じ概念がある | 通過 |
| `adapted` | 別の仕組みに写すが、観測できる挙動は同じ | 通過 |
| `emulated` | ランタイムが自前で再現する | 通過。レポートに記録 |
| `limited` | 動くが既知の差がある | 警告。差の内容を表示 |
| `unsupported` | 提供しない | エラー。明示的な fallback があれば通過 |
| `target-specific` | 固有実装が必要 | 固有実装が無ければエラー |

## API 1.0 の表

| Capability | forge-1.12.2 | neoforge-26.2 | 備考 |
| --- | --- | --- | --- |
| `core.entrypoint` | adapted | adapted | どちらも生成した `@Mod` クラスから呼ぶ |
| `core.side` | native | native |  |
| `registry.item` | native | native |  |
| `registry.block.simple` | native | native | 状態を持たない立方体のみ |
| `registry.sound` | native | native |  |
| `item.durability` | adapted | adapted | 1.12.2 は残り 0 で壊れるように合わせる。現代版では最大耐久も Data Component |
| `item.use` | native | native |  |
| `item.use.consume` | limited | native | `UseResult.CONSUME`。1.12.2 は `SUCCESS` と同じになり、腕を振る |
| `block.interact` | native | native |  |
| `itemdata.int` / `itemdata.string` / `itemdata.bool` | adapted(NBT) | adapted(Data Component) |  |
| `itemdata.default-on-item` | emulated | native | アイテム既定値。1.12.2 は読み出し時に補う |
| `content.lang` | adapted | adapted | キー形式とファイル形式を変換 |
| `content.model.item` | adapted | adapted | 26.2 はクライアントアイテム定義も生成 |
| `content.model.block` | adapted | adapted | 1 枚のテクスチャの立方体のみ |
| `content.blockstate` | limited | adapted | 1.12.2 は単一 variant のみ |
| `content.recipe.crafting` | adapted | adapted | 中立IDを展開 |
| `content.recipe.group` | adapted(鉱石辞書) | adapted(タグ) | 表に無い総称はエラー |
| `sound.play` | native | native |  |
| `networking.message` | native | native | API 1.1 から |
| `modern.data-attachment` | unsupported | native | `crossforge-modern`。API 1.1 から。プレイヤーのみ |
| `modern.datapack-registry` | unsupported | native | `crossforge-modern` |
| `legacy.metadata` | native | unsupported | `crossforge-legacy` |
| `rendering.custom` | target-specific | target-specific | 共通APIなし |
| `worldgen` | target-specific | target-specific | 共通APIなし |

## データの持ち方

```toml
# crossforge-capability-db/api-1.0/item.toml
["item.use"]
since = "1.0"
"forge-1.12.2"  = { status = "native" }
"neoforge-26.2" = { status = "native" }

["itemdata.default-on-item"]
since = "1.0"
"forge-1.12.2"  = { status = "emulated", cost = "read-path" }
"neoforge-26.2" = { status = "native" }
```

API の各メンバーには `@Requires("item.use")` を付ける。検査器は共通コードのバイトコードを走査し、呼び出している API メンバーから必要な Capability の集合を求め、各ターゲットの表と照合する。表はランタイムにも同梱され、`ctx.capabilities().status("...")` で引ける。
