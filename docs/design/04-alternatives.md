# 4. 代替案比較

| 観点 | 案A 標準Loader上のランタイムMOD | 案B Loader フォーク | 案C NeoForge 風APIのみフォーク | 案D プリプロセッサ(Stonecutter 型) |
| --- | --- | --- | --- | --- |
| 既存 Forge MOD との共存 | 高い。普通のMODとして読み込まれる | 低い。フォーク側で互換パッチを持ち続ける | 高い | 高い |
| 実装量 | 小。backend のみ | 特大。FML、起動系、インストーラー | 大。NeoForge API の再実装 | 小。ただしMOD側の負担が大 |
| 保守量 | Minecraft 更新ごとに backend を追随 | 上流2系統への追随が永続 | NeoForge API の変更すべてに追随 | 低い |
| 内部 hook の自由度 | 公開APIの範囲。不足分は任意の Mixin 連携 | 最大 | 公開APIの範囲 | 対象外 |
| インストールUX | JAR を1つ追加 | 専用インストーラーと専用プロファイル | JAR を1つ追加 | 追加なし |
| バージョン追加 | backend を1つ追加 | Loader を1つ移植 | API 実装を1つ追加 | 条件分岐が増える |
| Minecraft 型の隠蔽 | できる | できる | できない。NeoForge API は Minecraft 型を全面的に露出する | できない |
| 判定 | **採用** | 不採用 | API 設計の語彙だけ採用 | 不採用。backend 内部での利用は可 |

**案B を採らない理由。** 1.12.2 の Forge フォークである Cleanroom が実例になる。Cleanroom は Java 25 以降と LWJGL 3 で動く 1.12.2 環境を提供するが、既存MODの非互換を吸収する専用パッチMOD(Fugue)と、通常の Forge インスタンスから起動し直す Relauncher を別途必要としている(`CleanroomMC/Cleanroom` 0f5118e3b9 の `README.md`)。同じ負担を CrossForge が2世代分背負う理由はない。

**案C をそのまま採らない理由。** NeoForge の MOD 作者向けAPIは `Item`、`ItemStack`、`Level` などの Minecraft 型を引数に取る。これを基準にすると、1.12.2 側で現代 Minecraft の型階層まで再現することになり、「Minecraft 型を露出しない」という必須条件と両立しない。採るのは語彙と構造である([7章](07-api-design.md))。

**Cleanroom の扱い。** 必須環境にはしない。Forge 1.12.2 向け JAR が Cleanroom 上でも動くことを互換性テストの追加環境として扱う。

**既存マルチローダーとの違い。** Architectury は同一 Minecraft バージョンで複数ローダーを跨ぐ設計で、共通コードは Minecraft 型を直接使う。`@ExpectPlatform` は static メソッドの実装をローダー別に差し替える仕組みで、CrossForge の固有実装方式([14章](14-target-specific-code.md))はこれを interface とサービス解決に置き換えたものにあたる。Stonecutter 型のコメント式プリプロセッサは、近いバージョン間では有効だが、1.12.2 と 26.2 の間ではほぼ全行が分岐になる。
