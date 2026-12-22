# crossforge2-runtime-neoforge-1.21.1

NeoForge 1.21.1 向けの前提MOD（backend）です。ルートの Gradle ビルドには含めず、このフォルダを独立した Gradle ビルドにしています。

- JDK: 21（Gradle の toolchain で取得）
- ビルドプラグイン: ModDevGradle 2.0.150。NeoForge は 21.1.268
- 出力: `crossforge2-runtime-neoforge-1.21.1-<版>.jar`（API、SPI、共通ランタイムを同梱した単体の JAR。MOD ID は `crossforge2`）

ルートから実行します。

```bash
./gradlew -p runtime/crossforge2-runtime-neoforge-1.21.1 publish
./gradlew -p runtime/crossforge2-runtime-neoforge-1.21.1 tck -Peula=true
```

26.2 のランタイムとの主な違いは次のとおりです。

- 登録の時点でアイテムの上限が決まるので、バニラのアイテムを結果にするレシピの検査（CF2104）を、ゲームの読み込み中（`FMLCommonSetupEvent`）にします。
- ブロックの右クリックの結果は `ItemInteractionResult` で返します。`UseResult.PASS` は、ブロックの既定の処理を飛ばして、手に持ったアイテムの処理に進めます（26.2 の `InteractionResult.PASS` と同じ流れ）。
