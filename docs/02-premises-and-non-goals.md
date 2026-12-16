# 2. 前提と非目標

## 確認済みの前提

| 項目 | Forge 1.12.2 | NeoForge 26.2 |
| --- | --- | --- |
| 実行 Java | 8 | 25（`java_version=25`） |
| 名前空間 | 実行時 SRG、開発時 MCP（Forge 1.12.x ブランチは `MAPPING_VERSION = '20171003-1.12'`） | 難読化なし。公式名がそのまま実行時名 |
| MOD メタデータ | `mcmod.info` ＋ `@Mod` | `META-INF/neoforge.mods.toml` ＋ `@Mod` |
| ビルドプラグイン | RetroFuturaGradle（第一候補）、unimined、ForgeGradle 2.3 フォーク | ModDevGradle 2.0.x |
| ItemStack の追加データ | NBT | Data Components |
| アイテム登録 | `RegistryEvent.Register<Item>` | `DeferredRegister` / `RegisterEvent` |
| 参照コミット | `MinecraftForge/MinecraftForge` 1.12.x 3effde4f1f | `neoforged/NeoForge` 26.2.x b6c967adb1 |

補足が2点ある。NeoForge の最新系列はすでに 26.3 であり、26.2 は一つ前の系列になる。公式 ForgeGradle 2.3 は保守対象外で、[2.3.8 の changelog](https://maven.minecraftforge.net/net/minecraftforge/gradle/ForgeGradle/2.3.8/ForgeGradle-2.3.8-changelog.txt) も研究・保存目的の変更だと明記している。

## 設計上の前提

- MOD 作者は最初から CrossForge API で書く。既存MODの変換は扱わない。
- 生成物はターゲットごとに別の JAR。ソース互換を目指し、バイナリ互換は約束しない。
- 共通ロジックは Java 8 の言語機能と標準ライブラリに限る。ターゲット固有コードはそのターゲットの Java を使える。
- 既存 Forge MOD との共存を優先し、coremod、ASM 変換、Mixin を標準経路では使わない。

## 非目標

- 単一 JAR での全バージョン対応、Fabric 対応、全 Minecraft バージョン対応。
- 現代版の機能を 1.12.2 へ網羅的にエミュレーションすること。
- 独自 javac、Java 全体を表す汎用 IL、バイトコード変換による API 差の吸収。
- NeoForge 本体・FML・ModLauncher・インストーラーの 1.12.2 への移植。
- Entity、GUI、カスタム描画、ワールド生成、複雑な networking、他MOD連携の共通API化（MVP 対象外）。
