# 9. mappingパイプライン

> **実装の状況**
>
> - 対応表の実際の置き場所は `tooling/crossforge-content-db/src/main/resources/crossforge/content/` の `items.toml`、`blocks.toml`、`groups.toml`、`sounds.toml`。1 行に 1 つの中立IDを書く。
> - 行には、`cf:` を元の名前空間に戻した名前と違うターゲットだけを、範囲をキーにして書く（[25 章](25-all-versions.md)）。違いが無ければ `{}`。下の例の書き方は古い。
> - 1.12.2 と 26.2 の両方にあるバニラの要素を載せてある（アイテム 636、素材の総称 89、音声 537）。中立IDは、26.2 の ID やタグの名前空間を `cf:` に替えたもの。
> - neoforge-1.21.1 の名前は 26.2 と同じ。1.21.1 のサーバーのレジストリとタグで、すべてあることと、総称の中身が 26.2 と同じこと（1.21.1 に無いアイテムを除く）を確かめた。
> - アイテムの対応は、1.12.2 のサーバーから書き出した全アイテムを、26.2 のセーブデータ変換（DataFixerUpper）に通して求めた。総称は中身のアイテムを、音声は使っている音声ファイルを突き合わせて決めた。
> - 全行が実際のゲームで使えることを、全ターゲットの TCK で毎回確かめる。
> - 種類を NBT で区別するアイテム（ポーション、スポーンエッグ、エンチャントの本など）は、いまの形では表せないので載せていない。ブロックの表は、使う機能がまだ無いので作っていない。
> - 1.12.2 のバニラに中身が無い総称（`cf:ingots/copper`）は `vanilla = false` と書き、使うと CF1305 の警告を出す。
> - `crossforge-xref` は実装済み。1.12.2 から 26.2 への一方向だけを引く。データは `crossforge xref --download` を実行したときにだけ取得し、SHA-256 を固定して `~/.crossforge/xref` に置く。
> - 26.2 まで届く割合は、クラス 53%（1,786 / 3,344）、メソッド 42%（4,042 / 9,684。SRG 名で数えた）、フィールド 41%（4,336 / 10,695）。`World#getBlockState` のように、よく使うものでも元データに対応が無いことがある。その場合も、クラスの対応は示す。
> - 上書きしたメソッドには intermediary が書かれていないので、同じ SRG 名の宣言から補っている。
> - 1.21.11 から 26.2 への改名は追っていない。同じ名前が 26.2 に無ければ、信頼度を「低」にする。

mapping は3つの別々の問題に分かれ、MOD 作者のビルドに関わるのは1つ目だけである。

| 問題 | 対象 | 自動化の程度 | 担当 |
| --- | --- | --- | --- |
| ターゲット内 mapping | 1.12.2 の MCP 名から SRG 名への reobf | 完全自動。既存プラグインの機能 | RetroFuturaGradle |
| コンテンツIDの対応 | アイテム、ブロック、音声、鉱石辞書とタグ | 半自動。表は人手で確定させる | `crossforge-content-db` |
| バージョン間のコード要素対応 | 1.12.2 のクラスやメソッドと 26.2 のそれ | 候補提示まで。確定は人 | `crossforge-xref` |

## ターゲット内 mapping

- **forge-1.12.2:** 固有コードと生成グルーは MCP 名でコンパイルし、プラグインの reobf で SRG 名へ戻す。共通コードのクラスは Minecraft 参照を持たないので reobf の対象外になる。MCP の版は `crossforge.toml` で固定する。
- **neoforge-26.2:** 変換工程は無い。開発時の名前が実行時の名前である。Parchment は Javadoc 目的の任意設定とする。

## コンテンツID対応表(semantic database の本体)

共通レシピや共通コードがバニラの要素を指すとき、バージョン間でIDが一致しない。1.13 の「平坦化」以前はブロックとアイテムがメタデータ値で区別され、素材の総称は鉱石辞書で表されていた。表は中立IDをキーにして両方の表現を持つ。

```toml
# crossforge-content-db/items.toml
["cf:oak_planks"]
"forge-1.12.2"  = { item = "minecraft:planks", meta = 0 }
"neoforge-26.2" = { item = "minecraft:oak_planks" }

["cf:stick"]
"forge-1.12.2"  = { item = "minecraft:stick" }
"neoforge-26.2" = { item = "minecraft:stick" }

# crossforge-content-db/groups.toml
["cf:ingots/copper"]
"forge-1.12.2"  = { oredict = "ingotCopper" }
"neoforge-26.2" = { tag = "c:ingots/copper" }
```

表に無いIDを共通リソースが参照したら、ビルドは CF1301 で止まる。片方のターゲットにしか存在しない要素は `unsupported` として表に明記する。

**MVP に直接効く注意点がある。** バニラの銅は 1.12.2 に存在しない。`copper_hammer` のレシピ素材を銅インゴットにすると、1.12.2 では他MODが `ingotCopper` を登録していない限りクラフトできない。MVP は「両方に存在する素材(鉄インゴットと棒)を使う」か「テストMOD自身が銅インゴットを登録する」のどちらかに決める必要がある([22章](22-open-questions.md))。

## バージョン間のコード要素対応(`crossforge-xref`)

backend 開発者と固有コードを書く人が「1.12.2 のこのメソッドは 26.2 ではどれか」を引くための検索ツールである。ビルドの必須経路には入れない。

```text
MCP 名(1.12.2)
  ↔ SRG 名            MCP の配布データ
  ↔ 難読化名(1.12.2)   MCP の配布データ
  ↔ Legacy intermediary(1.12.2)   Legacy-Intermediaries mappings/1.12.2.tiny
  =  Fabric intermediary           同じ class_N / method_N / field_N を持つ要素に限る
  ↔ 公式名(1.21.11)               難読化された最後の版。Fabric intermediary と公式 mapping
  → 公式名(26.2)                  難読化なし。1.21.11 からの改名差分を当てる
```

この連鎖が使える根拠は Legacy Intermediaries のデータそのものにある。リポジトリは Fabric の 18w43b intermediary(`18w43b-fabricmc.tiny`)を同梱しており、1.12.2 の名前の多くがそれと共通である。本調査で `mappings/1.12.2.tiny` と照合した結果は次のとおり。

| 種別 | 1.12.2 の要素数 | 18w43b と同名 | 割合 |
| --- | --- | --- | --- |
| クラス | 3,344 | 2,649 | 79% |
| メソッド(一意な名前) | 11,224 | 8,696 | 77% |
| フィールド(一意な名前) | 11,910 | 9,309 | 78% |

この数字の読み方には3つの制約がある。

- **上限値である。** 18w43b から 1.21.11 までの間に消えた要素は辿れない。26.2 まで届く割合は未計測で、Phase 0 で測る([20章](20-roadmap.md))。
- **同名は同義を保証しない。** 対応は Matcher による照合と人手の確認の産物で、リポジトリの手順書もクラス一致率およそ7割を続行の目安にしている。メソッドの引数や意味が変わっていても名前は残る。
- **データは凍結されている。** 最終コミットは 2023-05 で、Legacy Fabric API の現行ブランチは Ornithe のツールチェーンへ移行している(`gradle.properties` の `osl_version`、ブランチ `old/legacy-fabric-intermediaries`)。1.12.2 自体が凍結済みなので実害は小さい。

したがって Legacy Intermediaries は「MCP と公式名を統一する mapping」としてではなく、「対応候補を生成する補助データ」として使える。xref の出力には必ず信頼度を付ける。

```text
$ ./crossforge xref net.minecraft.item.ItemStack#damageItem
1.12.2  MCP   net.minecraft.item.ItemStack#damageItem(int, EntityLivingBase)
        SRG   func_77972_a
26.2    候補  net.minecraft.world.item.ItemStack#hurtAndBreak(...)
        根拠  intermediary 同名 / シグネチャ不一致(引数 2 → 3)
        信頼度 中 — 手動確認が必要
```

## Legacy Fabric からの流用区分

| 区分 | 対象 | 理由 |
| --- | --- | --- |
| そのまま流用 | Legacy Intermediaries の tiny ファイルと matches | CC0。xref の入力データになる |
| そのまま流用 | Matcher と Stitch | 将来、別の旧版ターゲットを足すときの対応伝搬に使う |
| 設計を流用 | API モジュールの `common` ＋バージョン別ディレクトリ構成 | `legacy-fabric-networking-api-v1` は `common`、`1.7.10`、`1.8.9`、`1.12.2` を並べている。runtime の構成に採る |
| 設計を流用 | 機能別モジュールと個別バージョニング | `gradle.properties` がモジュールごとの版を持つ。API モジュールの版管理に採る |
| 設計を流用 | README のバージョン別対応表 | モジュール × バージョンを4段階で示す。Capability Matrix の原型 |
| Forge 向けに再実装 | 各 API モジュールの実装 | Legacy Fabric 側は Mixin でバニラを直接変更する(例: `ItemRegistryImplMixin`)。Forge ではイベントとレジストリで書き直す |
| Forge 向けに再実装 | レジストリ同期、リソースローダー | Forge が同等機能を持つ |
| 使わない | Fabric Loader、Legacy Fabric の実行基盤 | Forge 系必須の条件に反する |
| 使わない | Legacy Looming | Fabric Loom の拡張であり、Forge の userdev を扱えない |
| 使わない | Legacy Fabric API のバイナリ | Fabric Loader 前提 |
| 使わない | intermediary を実行時名前空間にすること | Forge 1.12.2 の実行時は SRG。別の名前空間を持ち込むと既存MODと共存できない |

Fabric Loader のバージョン非依存部分は、構造の参考にとどめる。本体の `GameProvider` 抽象(`src/main/java/net/fabricmc/loader/impl/game/GameProvider.java`)と、`minecraft/` 配下の Minecraft 固有実装(`MinecraftGameProvider`、`McVersionLookup`)の分離は、SPI と backend の分け方と同じ考え方である。

## ライセンス上の扱い

xref は mapping データを同梱せず、利用者の環境で配布元から取得して結合する。Legacy Intermediaries は CC0 だが、MCP のデータと Mojang の公式 mapping はそれぞれ独自の条件を持つ。結合結果の再配布可否は未確認である([22章](22-open-questions.md))。
