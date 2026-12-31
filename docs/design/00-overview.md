# 0. 概要

CrossForge は、単一の共通ソースから Minecraft のバージョンごとに別々の Forge 系 MOD の JAR を生成するフレームワークです。初期ターゲットは `forge-1.12.2` と `neoforge-26.2` の 2 つです。Phase 5 で、中間の世代として `neoforge-1.21.1` を足しました（[adding-a-target.md](../adding-a-target.md)）。

## 仕組み

1. MOD 作者は CrossForge の API だけで共通コードを書く。共通コードは Minecraft に依存しない Java 8 のライブラリとして 1 回だけコンパイルし、同じクラスファイルを両方の JAR に入れる。
2. 翻訳、モデル、レシピは中立形式で書き、生成器がターゲットごとの形式へ変換する。
3. Minecraft との接点は、ターゲットごとの前提MOD（ランタイム）が持つ。ランタイムは SPI を実装する。
4. ターゲット間の機能差は Capability Matrix で管理し、使えない機能はビルド時に止める。

## 現在の状態

アイテム（Phase 1）と、単純なブロック、コンテンツID対応表、診断（Phase 2）が全ターゲットで動きます。同じ共通ソースから作ったターゲットごとの JAR を dedicated server で動かし、観測結果が一致することを確認しています。API 1.0 は正式版 `1.0.0` として確定し、いまの 1.0 系は不具合を直した `1.0.1` です（Phase 3）。並行して、通信と現代版だけの機能を加えた API 1.1 を作っています（Phase 4）。第三ターゲットの `neoforge-1.21.1` は、SPI を変えずに足しました（Phase 5）。部分ごとの状態は [ルートの README](../../README.md)、確認項目と未決定事項は [docs/README.md](../README.md) にあります。

MOD を作る人向けの文書は [guide/README.md](../guide/README.md) です。この先は、CrossForge 自体を作る人向けの設計資料です。

## 章の一覧

ファイル番号は設計書の章番号と同じです。コードのコメントにある「設計書 13 章」は `13-capability-matrix.md` を指します。01 章から 23 章は API 1（`forge-1.12.2` と `neoforge-26.2` を対象にした初めの設計）の内容です。API 2 で変えたところは [24 章](24-api-2.md) にまとめてあり、MOD の移し方は [guide/migration.md](../guide/migration.md) にあります。

| ファイル | 内容 |
| --- | --- |
| [01-executive-summary.md](01-executive-summary.md) | 結論と設計の要点、設計を変えた調査結果 |
| [02-premises-and-non-goals.md](02-premises-and-non-goals.md) | 両ターゲットの前提と、やらないこと |
| [03-architecture.md](03-architecture.md) | 全体構成と 6 つの設計判断 |
| [04-alternatives.md](04-alternatives.md) | Loader フォークなどの代替案を採らない理由 |
| [05-modules.md](05-modules.md) | SDK と MOD 側のフォルダ構成 |
| [06-dependencies.md](06-dependencies.md) | 依存関係図と Gradle モジュール間の依存 |
| [07-api-design.md](07-api-design.md) | 公開 API の規則と型 |
| [08-backend-spi.md](08-backend-spi.md) | ランタイムが実装する契約と、各ターゲットの写し先 |
| [09-mapping-pipeline.md](09-mapping-pipeline.md) | reobf、コンテンツID対応表、`crossforge-xref` |
| [10-build-pipeline.md](10-build-pipeline.md) | `./crossforge build` の手順、`crossforge.toml`、リソース生成 |
| [11-ide-integration.md](11-ide-integration.md) | IntelliJ IDEA での集約ビルドと実行構成 |
| [12-runtime-distribution.md](12-runtime-distribution.md) | 前提MODとしての配布と導入 |
| [13-capability-matrix.md](13-capability-matrix.md) | 対応状態の 6 段階と API 1.0 の表 |
| [14-target-specific-code.md](14-target-specific-code.md) | ターゲット固有実装の書き方と検査 |
| [15-diagnostics.md](15-diagnostics.md) | 診断番号（CFxxxx）と出力の形 |
| [16-testing.md](16-testing.md) | テストの層と TCK |
| [17-compatibility-policy.md](17-compatibility-policy.md) | 版の軸、ターゲットの保守段階、core を小さく保つ規則 |
| [18-security.md](18-security.md) | 攻撃面と対策 |
| [19-mvp.md](19-mvp.md) | MVP の範囲と受け入れ条件 |
| [20-roadmap.md](20-roadmap.md) | Phase 0 から 6 と、次へ進む条件 |
| [21-risks.md](21-risks.md) | 技術リスクと対策 |
| [22-open-questions.md](22-open-questions.md) | 未解決事項 |
| [23-go-no-go.md](23-go-no-go.md) | Go / No-Go の判断と、No-Go に切り替える条件 |
| [24-api-2.md](24-api-2.md) | API 2 の決定事項と設計（Phase 6。設計書には無い） |
| [25-all-versions.md](25-all-versions.md) | 1.12.2 以降の Forge と NeoForge のすべてのバージョンへの対応。設計書には無い |
| [26-machines-api.md](26-machines-api.md) | 機械を作るための API（ブロックの状態、ブロックエンティティ、画面、エネルギー、液体、レシピ）の設計。設計書には無い |
| [28-entities-and-rendering.md](28-entities-and-rendering.md) | 生き物、プレイヤー、ポーション効果、粒子、光線の描画の設計。設計書には無い |
| [36-mobs.md](36-mobs.md) | 独自の生き物、生き物の種類の ID、アイテムでの右クリックの設計。設計書には無い |
| [38-gear.md](38-gear.md) | 性能がデータで決まる道具と武器、アイテムの色、かまどで焼いた結果の設計。設計書には無い |
| [40-mod-dependencies.md](40-mod-dependencies.md) | ほかの MOD を前提にする宣言（`dependencies` と `exports`）の設計。設計書には無い |
| [41-plants-and-projectiles.md](41-plants-and-projectiles.md) | 草花のブロックと生え方、飛んでいく弾の設計。設計書には無い |
| [42-values-and-chunk-data.md](42-values-and-chunk-data.md) | 値の表（モジュール `values`）、チャンクごとの保存、`CrossWorld.gameTime` の設計。設計書には無い |
| [43-equipment-enchantments-loot.md](43-equipment-enchantments-loot.md) | どの装備にも効く力、エンチャント、チェストの戦利品の設計。設計書には無い |
| [44-mob-growth-and-riding.md](44-mob-growth-and-riding.md) | 成長する生き物、指示、戦い、山と雪原の湧き、乗って飛ぶことの設計。設計書には無い |
| [45-showyard.md](45-showyard.md) | 全機能を使う検査用の MOD（Showyard）と、足し忘れの検査の設計。設計書には無い |
| [adding-a-target.md](../adding-a-target.md) | 1.7.10 などのターゲットを足す手順（設計書には無い） |
| [appendix-a-design-questions.md](appendix-a-design-questions.md) | 設計時の 16 の論点と結論 |
| [appendix-b-references.md](appendix-b-references.md) | 調査したリポジトリと資料、未確認の記述 |

番号 27、29 から 35、37、39 は使っていない。

## 設計書との関係

番号と appendix の付いたファイルは、[設計書](https://claude.ai/artifact/KhqVp3hPtTRz8kkv5CAGic)（2026-12-08 作成）の 2026-12-17 時点の本文を章ごとに分けたものです。設計書を更新しても、ここには自動で反映されません。

実装と設計書が食い違う章には、冒頭に「実装の状況」を付けています。設計書の本文から変えたのは、6 章の図（Gradle の依存の節を追加）、7 章（コード例の `ctx.module(...)` への置き換えと「ブロック」の節の追加）、13 章の表の 4 行と例だけです。
