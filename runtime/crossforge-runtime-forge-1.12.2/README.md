# crossforge-runtime-forge-1.12.2

Forge 1.12.2 向けの前提MOD（backend）です。ルートの Gradle ビルドには含めず、このフォルダを独立した Gradle ビルドにします。

- JDK: 8（Gradle の toolchain で取得）
- ビルドプラグイン: RetroFuturaGradle を第一候補とする
- 出力: `crossforge-runtime-forge-1.12.2-<版>.jar`（API、SPI、runtime-common を同梱した単体の JAR。MOD ID は `crossforge`）

## 未着手

ビルド設定はまだ置いていません。Phase 0 で次を確定させてから追加します。

- RetroFuturaGradle の版、Forge のビルド番号、MCP の版の、実際に解決できる組み合わせ
- クリーンな環境からビルドを再現できること
- 空の MOD が dedicated server に読み込まれること
