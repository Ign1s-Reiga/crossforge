# Capability Matrix（API 2.0）

CrossForge の機能が、各ターゲットでどう実現されているかの一覧です。このファイルは `tooling/crossforge-capability-db` の表から生成しています。

| 状態 | 意味 | ビルド時の扱い |
| --- | --- | --- |
| `native` | プラットフォームに同じ概念がある | 通過 |
| `adapted` | 別の仕組みに写すが、観測できる挙動は同じ | 通過 |
| `emulated` | ランタイムが自前で再現する | 通過 |
| `limited` | 動くが既知の差がある | CF1202 の警告 |
| `unsupported` | 使えない | CF1201 のエラー |

共通コードからは `ctx.capabilities().status("item.use")` のように、左端の名前で問い合わせられます。この表に無い名前は `unsupported` になります。

| Capability | 機能 | API | forge-1.19.2 | forge-1.19.4 | neoforge-1.21.1 | neoforge-26.2 |
| --- | --- | --- | --- | --- | --- | --- |
| `block.interact` | ブロックの右クリック | 2.0 | native | native | native | native |
| `content.lang` | 翻訳 | 2.0 | adapted | adapted | adapted | adapted |
| `content.model.block` | ブロックのモデル（1 枚のテクスチャの立方体） | 2.0 | adapted | adapted | adapted | adapted |
| `content.model.item` | アイテムのモデル | 2.0 | adapted | adapted | adapted | adapted |
| `content.recipe.crafting` | 定形のクラフトレシピ | 2.0 | adapted | adapted | adapted | adapted |
| `content.recipe.group` | レシピの素材に使う、素材の総称 | 2.0 | adapted | adapted | adapted | adapted |
| `core.entrypoint` | MOD の初期化 | 2.0 | adapted | adapted | adapted | adapted |
| `core.side` | 物理的な実行側の判定 | 2.0 | native | native | native | native |
| `item.durability` | アイテムの耐久 | 2.0 | adapted | adapted | adapted | adapted |
| `item.use` | アイテムの右クリック | 2.0 | native | native | native | native |
| `item.use.consume` | 使用の結果 `UseResult.CONSUME` | 2.0 | native | native | native | native |
| `itemdata.bool` | ItemStack への真偽値の保存 | 2.0 | adapted | adapted | adapted | adapted |
| `itemdata.default-on-item` | 保存していない値の既定値 | 2.0 | emulated | emulated | native | native |
| `itemdata.int` | ItemStack への整数の保存 | 2.0 | adapted | adapted | adapted | adapted |
| `itemdata.string` | ItemStack への文字列の保存 | 2.0 | adapted | adapted | adapted | adapted |
| `modern.data-attachment` | プレイヤーに保存するデータ（Data Attachment） | 2.0 | emulated | emulated | native | native |
| `networking.message` | サーバーとクライアントの間のメッセージ | 2.0 | native | native | native | native |
| `registry.block.properties` | ブロックの音、合う道具、道具が無いとドロップしないか、必要な道具の等級の個別指定 | 2.0 | native | native | native | native |
| `registry.block.simple` | 状態を持たない立方体のブロックの登録 | 2.0 | native | native | native | native |
| `registry.item` | アイテムの登録 | 2.0 | native | native | native | native |
| `registry.sound` | 音声の登録と、バニラの音声の別名 | 2.0 | native | native | native | native |
| `sound.play` | 音声の再生 | 2.0 | native | native | native | native |

## 既知の差

