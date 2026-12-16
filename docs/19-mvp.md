# 19. MVP

> **実装の状況**
>
> - 受け入れ条件のうち、サーバーで確かめられる 8 項目は両ターゲットの TCK で自動確認している。
> - 「翻訳とモデルが表示される」は、両クライアントの起動ログに欠損が無いことまで確認した。目視は未実施。
> - レシピ素材は仮に鉄インゴットと棒、音声は仮にバニラの金床の別名にしている。

MVP は「同じ共通ソースから2つの JAR ができ、両方で同じ観測結果が出る」ことを1つのテストMODで示す。

## 成果物

```text
examplemod-1.0-forge-1.12.2.jar
examplemod-1.0-neoforge-26.2.jar
crossforge-runtime-forge-1.12.2-1.0.0.jar
crossforge-runtime-neoforge-26.2-1.0.0.jar
```

## 受け入れ条件

| 条件 | 確認方法 | 関係する Capability |
| --- | --- | --- |
| `copper_hammer` が登録される | 両ターゲットでレジストリに ID が存在 | `registry.item` |
| 翻訳とモデルが表示される | クライアント起動ログに欠損警告が無い。目視 | `content.lang`, `content.model.item` |
| 共通レシピでクラフトできる | サーバー側でレシピ照合の結果を検査 | `content.recipe.crafting` |
| 右クリックで音が鳴る | サーバーの音声送出を観測 | `item.use`, `sound.play` |
| 耐久が減る | 3回使用後の耐久値 | `item.durability` |
| 使用回数が保存される | 3回使用後の `uses` | `itemdata.int` |
| 再読み込み後も残る | 保存、停止、再起動後の `uses` | `itemdata.int` |
| dedicated server で起動する | 両ターゲットで起動完了まで到達 | `core.side` |
| client と server で基本挙動が一致する | TCK の JSON がターゲット間で一致 | 全体 |

## MVP に含める実装

- API: `crossforge-core`, `-registry`(アイテムのみ), `-events`(アイテム使用のみ), `-item-data`(INT と STRING), `-content`(lang、item model、shaped recipe)。
- ランタイム: 2つの backend と `runtime-common`。
- ツール: `build`、`sync`、`ide`、共通コード検査、Capability 検査、3種のリソース生成、メタデータ生成。
- content-db: MVP のレシピが参照する素材だけ。

## MVP に含めない実装

Entity、GUI、カスタム描画、ワールド生成、複雑な networking、他MOD連携、既存MODの変換、単一JAR、他バージョン。ブロック登録、blockstate、block interaction は API の形だけ決め、実装は Phase 2 に置く。`crossforge-xref` も MVP の外に置く。
