# crossforge-runtime-neoforge-26.2

NeoForge 26.2 向けの前提MOD（backend）です。ルートの Gradle ビルドには含めず、このフォルダを独立した Gradle ビルドにします。

- JDK: 25（Gradle の toolchain で取得）
- Gradle: 9.1.0 以上
- ビルドプラグイン: ModDevGradle 2.0.x
- 出力: `crossforge-runtime-neoforge-26.2-<版>.jar`（API、SPI、runtime-common を同梱した単体の JAR。MOD ID は `crossforge`）

## 未着手

ビルド設定はまだ置いていません。Phase 0 で次を確定させてから追加します。

- ModDevGradle と NeoForge の版の組み合わせ
- 空の MOD が dedicated server に読み込まれること
- 1.12.2 側のビルドと同じ IDE プロジェクトに読み込めるかどうか
