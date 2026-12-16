# 1. Executive Summary

**判定は条件付き Go。** 標準の Forge 1.12.2 / NeoForge 26.2 の上に前提MOD（ランタイム）を載せる案Aを採用し、API は NeoForge の語彙を参考にした自前の小さな安定APIとする。Loader のフォーク（案B）は採用しない。

設計の要点は次の5つ。

- **共通コードは Minecraft に一切依存しない Java 8 ライブラリとして1回だけコンパイルする。** クラスパスに Minecraft が無いので、Minecraft 型の漏出はコンパイルエラーになる。同じクラスファイルを両ターゲットの JAR に入れる。
- **その結果、MCP と Mojang 名の統一は MOD 作者のビルド経路から外れる。** バージョン間 mapping が要るのは、ランタイム（backend）の開発者と、ターゲット固有コードを書く人の補助ツールだけになる。
- **本当に必要な「semantic database」はクラス対応表ではなくコンテンツID対応表である。** アイテムID、ブロックID＋メタデータ、音声ID、鉱石辞書とタグの対応が、共通レシピや共通モデルの成否を決める。
- **ビルドは上位オーケストレーターがターゲットごとに独立した Gradle ビルドを起動する。** 1.12.2 側は ForgeGradle 2.3 ではなく RetroFuturaGradle を第一候補にする。
- **互換性はAPI世代で切る。** API 1 は forge-1.12.2 と neoforge-26.2 を対象とし、API 2 で 1.12.2 backend を落とせる。

調査で設計を変えた事実は3つある。

| 事実 | 設計への影響 | 出典 |
| --- | --- | --- |
| Minecraft 26.1 以降は難読化なしで配布され、NeoForge 26.1 は Java 25 と Gradle 9.1.0 以上を要求する | 現代側に Mojmap 適用や再難読化の工程は不要。Parchment は任意 | [NeoForge 26.1 リリース記事](https://neoforged.net/news/26.1release/) |
| RetroFuturaGradle は Gradle 9.2.0 の wrapper で開発され、1.12.2 のテストMODを Java 8 toolchain でビルドしている | 両ターゲットが同じ Gradle 9.x 系で動く。隔離の主目的は「Gradle 世代差」から「プラグイン classpath の分離」に変わる | `GTNewHorizons/RetroFuturaGradle` e3eaceff02 の `gradle/wrapper/gradle-wrapper.properties`, `testmod1.12/build.gradle.kts` |
| Legacy Intermediaries の 1.12.2 の名前のうち、クラス 79%、メソッド 77%、フィールド 78% が、同梱の Fabric 18w43b intermediary と同じ名前を持つ | 1.12.2 と現代版の対応候補を機械的に引ける。ただし補助データであり、正しさの保証はない | `Legacy-Fabric/Legacy-Intermediaries` 04d5556a2e の `mappings/1.12.2.tiny`, `18w43b-fabricmc.tiny` を本調査で集計 |

最大のリスクは mapping ではなく、**API 表面積の拡大に伴う意味的差異の吸収コスト**である。MVP の範囲（アイテム、レシピ、右クリック、耐久、整数データ）は成立する。Entity、GUI、描画、ワールド生成を「共通API」に入れ始めた時点で成立性は別問題になる。
