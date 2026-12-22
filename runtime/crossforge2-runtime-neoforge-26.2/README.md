# crossforge2-runtime-neoforge-26.2

NeoForge 26.2 向けの前提MOD（backend）です。ルートの Gradle ビルドには含めず、このフォルダを独立した Gradle ビルドにしています。

- JDK: 25（Gradle の toolchain で取得）
- ビルドプラグイン: ModDevGradle 2.0.150。NeoForge は 26.2.0.95
- 出力: `crossforge2-runtime-neoforge-26.2-<版>.jar`（API、SPI、共通ランタイムを同梱した単体の JAR。MOD ID は `crossforge2`）

ルートから実行します。

```bash
./gradlew -p runtime/crossforge2-runtime-neoforge-26.2 publish
./gradlew -p runtime/crossforge2-runtime-neoforge-26.2 tck -Peula=true
```
