# 付録A. 設計時の16の論点

| # | 論点 | 結論 | 参照 |
| --- | --- | --- | --- |
| 1 | 技術的に成立するか | API 1.0 の範囲では成立する | [23章](23-go-no-go.md) |
| 2 | 最も危険な前提 | mapping が本質だという見立て。本質は意味的差異と API 表面積 | [21章](21-risks.md) |
| 3 | Loader フォークの要否 | 不要 | [4章](04-alternatives.md) |
| 4 | 標準 Forge 上の前提MODで実現できるか | できる | [3章](03-architecture.md)、[12章](12-runtime-distribution.md) |
| 5 | NeoForge API の参考範囲 | 登録ハンドル、サイド判定、型付きデータキー、payload 型 networking の語彙。Minecraft 型を取る部分は採らない | [7章](07-api-design.md) |
| 6 | Legacy Fabric からの流用 | intermediary データ、Matcher と Stitch、モジュール構成の設計 | [9章](09-mapping-pipeline.md) |
| 7 | mapping の自動化範囲 | ターゲット内は完全自動。バージョン間は候補提示まで | [9章](09-mapping-pipeline.md) |
| 8 | semantic mapping database の要否 | 必要。ただしコンテンツID対応表として。クラス対応は補助 | [9章](09-mapping-pipeline.md) |
| 9 | Minecraft 型を漏らさず実用性を保てるか | API 1.0 の範囲では保てる。それ以上は固有実装に逃がす | [7章](07-api-design.md)、[14章](14-target-specific-code.md) |
| 10 | ForgeGradle 世代差の隔離 | ターゲット別の独立 Gradle ビルド。1.12.2 は RetroFuturaGradle | [10章](10-build-pipeline.md) |
| 11 | IDE での単一の開発体験 | 複合ビルドを1つ開く。共通モジュールは常に同じ | [11章](11-ide-integration.md) |
| 12 | ランタイムは独立か埋め込みか | 独立前提MOD。26.2 のみ任意で Jar-in-Jar | [12章](12-runtime-distribution.md) |
| 13 | 固有コードの検出と検証 | ソースセット、サービス表、バイトコード走査 | [14章](14-target-specific-code.md) |
| 14 | 対応不能機能のエラー表示 | 番号つき診断。ビルド時に止め、取れる手段を示す | [15章](15-diagnostics.md) |
| 15 | バージョン追加の作業量 | backend 1つと対応表の列1つ。SPI と TCK が作業範囲を決める | [8章](08-backend-spi.md)、[16章](16-testing.md) |
| 16 | 1.12.2 を維持しつつ現代版を妨げない方法 | 保守段階、新機能は新モジュール、API 世代での切り離し | [17章](17-compatibility-policy.md) |
