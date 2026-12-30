# 付録B. 参照資料

リポジトリは 2026-12-08 時点の各ブランチ先頭を浅くクローンして確認した。ハッシュは先頭10桁。

| リポジトリ | ブランチ / コミット | 確認したファイル | 確認内容 |
| --- | --- | --- | --- |
| [neoforged/NeoForge](https://github.com/neoforged/NeoForge) | `26.2.x` / b6c967adb1 (2026-11-17) | `gradle.properties`, `src/main/java/net/neoforged/neoforge/event/entity/player/PlayerInteractEvent.java`, `patches/net/minecraft/world/item/ItemStack.java.patch`, `patches/net/minecraft/core/component/` | Java 25、Minecraft 26.2、ModDevGradle 2.0.142、Data Component 関連の拡張点 |
| [MinecraftForge/MinecraftForge](https://github.com/MinecraftForge/MinecraftForge) | `1.12.x` / 3effde4f1f (2025-12-03) | `build.gradle`, `src/main/java/net/minecraftforge/event/RegistryEvent.java`, `.../event/entity/player/PlayerInteractEvent.java`, `.../client/event/ModelRegistryEvent.java`, `mdk/src/main/resources/mcmod.info` | MCP 版、登録イベント、メタデータ形式。このブランチ自体は ForgeGradle 3.0.197 でビルドされる |
| [GTNewHorizons/RetroFuturaGradle](https://github.com/GTNewHorizons/RetroFuturaGradle) | 既定 / e3eaceff02 (2026-09-29)、最新タグ 2.0.6 | `README.MD`, `gradle/wrapper/gradle-wrapper.properties`, `testmod1.12/build.gradle.kts` | Gradle 9.2.0、1.12.2 と Java 8 toolchain のテストMOD |
| [anatawa12/ForgeGradle-2.3](https://github.com/anatawa12/ForgeGradle-2.3) | 既定 / 837fb50e5d (2024-05-06) | `README.md`, `gradle/wrapper/gradle-wrapper.properties` | 公式 FG\_2.3 のフォーク。自身の wrapper は Gradle 6.3 |
| [neoforged/ModDevGradle](https://github.com/neoforged/ModDevGradle) | 既定 / 4d1d35e6d4 (2026-11-26) | `README.md`, `LEGACY.md`, `gradle/wrapper/gradle-wrapper.properties` | legacyforge プラグインの対象は 1.17 から 1.20.1 |
| [unimined/unimined](https://github.com/unimined/unimined) | 既定 / f0f5f94b01 (2026-12-03) | `README.md`, `docs/generated/flat-forge-112.gradle.kts` | Forge 1.12 の設定例。2.0 はプレリリース |
| [Legacy-Fabric/Legacy-Intermediaries](https://github.com/Legacy-Fabric/Legacy-Intermediaries) | 既定 / 04d5556a2e (2023-05-23) | `README.md`, `mappings/1.12.2.tiny`, `18w43b-fabricmc.tiny`, `propagate_names.py` | 名前の重なりの集計、Matcher と Stitch による手順、CC0 |
| [Legacy-Fabric/fabric](https://github.com/Legacy-Fabric/fabric) | 既定 / 8c54f06e14 (2026-12-05) | `README.md`, `settings.gradle`, `gradle.properties`, `legacy-fabric-networking-api-v1/`, `legacy-fabric-item-api-v1/1.8.9/` | common とバージョン別の構成、モジュール別の版、対応表、Ornithe への移行 |
| [Legacy-Fabric/legacy-looming](https://github.com/Legacy-Fabric/legacy-looming) | 既定 / d0842b87a7 (2025-12-03) | `README.md` | Fabric Loom の拡張であること |
| [OrnitheMC/calamus](https://github.com/OrnitheMC/calamus) | 既定 / 5927044ea7 (2026-06-27) | `README.md` | Ornithe の intermediary。CC0 |
| [FabricMC/fabric-loader](https://github.com/FabricMC/fabric-loader) | 既定 / cb9523bc29 (2026-10-19) | `src/main/java/net/fabricmc/loader/impl/game/GameProvider.java`, `minecraft/src/main/java/net/fabricmc/loader/impl/game/minecraft/` | ゲーム非依存部分と Minecraft 固有部分の分離 |
| [CleanroomMC/Cleanroom](https://github.com/CleanroomMC/Cleanroom) | 既定 / 0f5118e3b9 (2026-12-07) | `README.md` | Java 25 以降、LWJGL 3、Fugue、Relauncher |

ウェブ資料は次のとおり。

- [NeoForge for Minecraft 26.1](https://neoforged.net/news/26.1release/): 難読化の廃止、Java 25、Gradle 9.1.0 以上、Parchment が任意になったこと。
- [Minecraft 1.21.11 -> 26.1 Mod Migration Primer](https://docs.neoforged.net/primer/docs/26.1/): Java 25 と難読化廃止、IntelliJ IDEA の必要バージョン。冒頭部分のみ確認。
- [ForgeGradle 2.3.8 changelog](https://maven.minecraftforge.net/net/minecraftforge/gradle/ForgeGradle/2.3.8/ForgeGradle-2.3.8-changelog.txt): 公式が ForgeGradle 2 を保守対象外としていること。検索結果の抜粋で確認。
- [NeoForged Project Listing](https://projects.neoforged.net/neoforged/neoforge): 最新系列が 26.3 であること。検索結果の抜粋で確認。

次の点は一次資料で確認しておらず、既知の仕様に基づく記述である。各リソース形式の細部(1.12.2 の lang キー、テクスチャの置き場所、26.2 のクライアントアイテム定義とレシピ形式)、`ItemStack` の耐久操作のメソッド名、Forge 1.12.2 と NeoForge の依存宣言の書式、`crossforge.toml` に例示した Forge ビルド番号と MCP の版。いずれも Phase 0 と Phase 1 の実装時に実物で確定させる。
