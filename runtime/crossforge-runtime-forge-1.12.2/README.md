# crossforge-runtime-forge-1.12.2

Forge 1.12.2 向けの前提MOD（backend）です。ルートの Gradle ビルドには含めず、このフォルダを独立した Gradle ビルドにしています。

- JDK: 8（Gradle の toolchain で取得）
- ビルドプラグイン: RetroFuturaGradle 2.0.6。Forge 14.23.5.2847 と MCP stable_39 に固定されている
- 出力: `crossforge-runtime-forge-1.12.2-<版>.jar`（API、SPI、共通ランタイムを同梱した単体の JAR。MOD ID は `crossforge`）。開発環境用に、MCP 名のままの `-dev` も出力する

ルートから実行します。

```bash
./gradlew -p runtime/crossforge-runtime-forge-1.12.2 publish
./gradlew -p runtime/crossforge-runtime-forge-1.12.2 tck -Peula=true
```

適合性テスト（`tck`）は、難読化されたままの Forge サーバーに配布用の JAR を読み込ませて行います。
