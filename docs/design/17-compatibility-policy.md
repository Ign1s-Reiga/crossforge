# 17. リリース／互換性ポリシー

> **実装の状況**
>
> - `main` の版は `2.0.0`（`gradle.properties` の `crossforgeVersion`）、実装する API は 2.0（`crossforgeApiVersion`）。API 2.0 は `2.0.0` で固定した。
> - 開発版（alpha）からベータ版（beta）に上げた（2027-01-01）。全機能を使う検査用の MOD（Showyard）が 71 ターゲットのすべてで検査に合格し、CrossForge 自身の不具合の修正が、版ごとに 22 件（alpha.3）、3 件（alpha.4）、2 件（alpha.5）、4 件（beta.1）と、大きく減ったまま少なく続いているため。検査だけの修正は数えていない。
> - ベータ版から候補版（rc）に上げた（2027-01-01）。目安にしていた 2 つがそろったため。`v2.0.0-beta.1` で 71 ターゲットすべての検査を通して、新しい不具合が 1 つも出なかったこと（[25 章](25-all-versions.md) の「検査の結果」）と、仮に入れていた API（`CrossWorld.grow` と `ItemDef.tooltip`）を、いまの形で確定したこと。`2.0.0-beta.1` から、配布物に入るコードは変えていない。
> - 候補版から正式版に上げた（2027-01-02）。`2.0.0` で 71 ターゲットすべての検査を通して、新しい不具合が出なかったため（[25 章](25-all-versions.md) の「検査の結果」）。`2.0.0-rc.1` から変えたのは、版の番号と、それで決まる前提MODの範囲（`[2.0,3.0)`）と文書だけ。外部の試用は、まだしていない。
> - 2.0.0-rc.1 で作った MOD は、作り直さずに 2.0.0 のランタイムで `tck` と `tckNetwork` に合格した（forge-1.12.2 と neoforge-26.2、2027-01-02）。
> - API 1 は、`1.1.0`（タグ `v1.1.0`）で固定した。API 1 の最後のマイナー版で、1.2 は作らない（[24 章](24-api-2.md)）。修正は `v1.1.x` のタグから作るブランチで行い、`main` には入れない。
> - API 1.0 の正式版 `1.0.0` は、コミット `3a8cd25` の内容。外部の試用は待たずに、候補版を 3 回レビューして直したあとで出した（2026-12-18）。`1.0.0-rc.1`（`d583984`）から API は変えていない。1.0 系のいまの版は `1.0.1`（コミット `e085673`）で、1.0.0 のコードレビューで見つけた不具合を直したもの。
> - 1.0.0-rc.1 で作った MOD は、作り直さずに 1.1.0-alpha.1 のランタイムで動くことを確かめた（2026-12-17）。
> - 1.0.1 の配布物で作った例の MOD は、作り直さずに 1.1.0 のランタイムで `tck` に合格した（forge-1.12.2 と neoforge-26.2、2026-12-23）。
> - API 1 の約束は、`v1.1.x` のタグの `api/api-1.0.txt` と `api/api-1.1.txt` に記録してある。`main` には API 2 の `api/api-2.0.txt` を置く。2.0.0 で固定したので、この記録は書き換えない。
> - API を足すときは、`crossforgeApiVersion` を上げ、`api/api-<版>.txt` と、増えた分だけの `api-<版>.toml` を新しく作る。固定した版のファイルは変えない。モジュールを足すときは、使える版を生成器の `CommonBuild.MODULES` にも書く。
> - MOD が実装してよいインターフェースは `ModInitializer`、`ItemUseHandler`、`BlockUseHandler`、`MessageHandler`、`MessageCodec`、`BlockEntityHandler`、`PortRule`、`SideLevel`、`PlacedHandler`、`PlayerHandler`、`ButtonHandler`、`SampleHandler`、`StockHandler`、`LivingUseHandler`、`MobHandler`、`BreedHandler`、`GearHitHandler`、`GearMinedHandler`、`GearDropHandler`、`ProjectileHandler`、`ProjectileHitHandler`、`StrikeHandler`、`BreakingHandler`、`KillHandler`、`SpawnHandler`、`ChestLootHandler` だけ。ほかのインターフェースへのメソッドの追加は、互換性を壊さない変更として扱う。
> - ターゲットを足す具体的な手順は [adding-a-target.md](../adding-a-target.md)。

互換性の約束は「API 世代 × ターゲット」の組に対して行い、Minecraft のバージョン番号と API のバージョン番号を結び付けない。

## バージョンの軸

| 軸 | 形式 | 変わる契機 |
| --- | --- | --- |
| API 世代 | `1`, `2` | 対応ターゲット集合の変更、core の破壊的変更 |
| API バージョン | `1.0`, `1.1` | 世代内の追加。後方互換(ソース互換) |
| モジュールバージョン | モジュールごとに独立 | そのモジュールだけの追加や修正 |
| SPI レベル | 整数 | SPI の変更。MOD には影響しない |
| ターゲットID | `forge-1.12.2`, `neoforge-26.2` | 新しい backend の追加 |
| ランタイムバージョン | `<API バージョン>.<patch>` | backend の修正 |

## ターゲットの保守段階

| 段階 | 受けるもの | 受けないもの |
| --- | --- | --- |
| Active | 新 API、新モジュール、修正 |  |
| Maintenance | 不具合修正、セキュリティ修正 | 新 API。新モジュールは `unsupported` で登録される |
| Frozen | 重大なセキュリティ修正のみ | それ以外すべて |
| Dropped | なし。次の API 世代に backend が存在しない |  |

- **API 1 の割り当て。** `neoforge-26.2` は Active、`forge-1.12.2` は 1.0 のリリース時点から Maintenance 相当とする。1.12.2 は API 1.0 の機能集合を満たすが、以降の新モジュールへの対応を約束しない。
- **API 2 の割り当て。** 1.12.2 以降で Forge か NeoForge が出ているすべての Minecraft をターゲットにし、すべて Active とする（2026-12-24、[25 章](25-all-versions.md)）。実装の済んだターゲットは [24 章](24-api-2.md) と `Target` にある。「平坦化より前には新しい API を足さない」と「現代側は 2 本まで」という以前の決定は、これで取りやめた。
- **世代更新。** API 1 は API 2 のリリース後、期限を明示した LTS として不具合修正だけを続ける。期間は API 2.0 の正式版から 12 か月と決めた（2026-12-23）。終わりの日は 2028-01-02（`2.0.0` を出した 2027-01-02 の 12 か月後）。LTS の間、API 1 のターゲットはすべて Maintenance とする。
- **新しい Minecraft への追随。** 新しいバージョンが出たら、Forge と NeoForge の両方を足す。古いターゲットは落とさない。
- **API 1 の `forge-1.12.2`。** Maintenance のままにし、新しい API は足さない。不具合とセキュリティの修正に加えて、2.x との互換を保つための修正をする（登録名や保存の形をそろえるなど。[24 章](24-api-2.md)）。
- **前提MODに入れた補助クラス。** Java 17 より古いターゲットの前提MODには、下げる道具の補助クラスが入る。前の版でビルドした MOD が参照するので、同じ API 世代の間は消さず、形も変えない（[25 章](25-all-versions.md)）。
  - 対象は、補助クラスの public と protected の型とメンバー、その親クラスとインターフェース。組ごとに `api/jvmdg-java8.txt` と `api/jvmdg-java16.txt` に記録し、`HelperSurfaceTest` が検査する。1 行でも消えるか変わると失敗する。
  - 増えるのはよい。`api/api-<版>.txt` と同じく、テストが `tooling/crossforge-downgrader/build/api/` に書き出したものを `api/` に写して記録する。写すまではテストが止める。記録しないと、あとで消えたことに気付けないため。
  - 変わりうるのは、`gradle/libs.versions.toml` の `jvmdowngrader` を上げたとき。消えたものがあれば、消えた分を前の版から残すか、上げるのをやめる。
  - 補助クラスは MOD 向けの API ではない。MOD の共通コードに直接書いてはいけない。

## 旧版の制約を将来に持ち込まない仕組み

1. **core は最小公倍数ではなく共通の意味だけを持つ。** 片方にしか無い概念は core に入れず、`crossforge-modern` か `crossforge-legacy` に置く。
2. **新機能は必ず新モジュールとして入る。** 既存モジュールへの追加は、全 Active ターゲットで `native` か `adapted` にできる場合に限る。
3. **`emulated` には予算を設ける。** エミュレーションの追加は、実装と TCK の両方を伴う提案としてのみ受ける。旧版のためのエミュレーションを理由に API の形を変えない。
4. **旧版都合の API は名前で分かるようにする。** `crossforge-legacy` のものは API 2 で削除される前提を文書に明記する。
5. **廃止は2段階。** 非推奨化(ビルド警告 CF1203)を1つ以上のマイナー版で告知し、次の世代で削除する。
