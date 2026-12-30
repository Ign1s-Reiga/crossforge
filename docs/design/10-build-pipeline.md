# 10. ビルドパイプライン

> **実装の状況**
>
> - `build`、`sync`、`ide` は動く。生成するビルドは下の例と細部が違うので、実物は `tooling/crossforge-generators` の `PlatformBuild` を見る。
> - RetroFuturaGradle 2.0.6 は 1.12.2 の Forge を 14.23.5.2847 に固定していて、`crossforge.toml` の `forge` に他の版は書けない。下の例の 14.23.5.2860 はエラーになる。
> - アイテムを 1 つの枠に重ねられる数は、MOD のアイテムではコードで決まり、バニラのアイテムでは版ごとに違うので、生成器には分からない。そこで、2 個以上作るレシピを、そのターゲットでのアイテムの ID とともに `META-INF/crossforge/<MOD ID>/recipe-results.properties` に書き出す。ランタイムは、MOD のアイテムを MOD の初期化の直後に、登録した定義と照らす。バニラのアイテムは、上限を読めるようになってから（1.12.2 は postInit、1.21.1 はゲームの読み込み中、26.2 はデータパックを読み込んだあとのサーバーの起動の直前）、ゲームの値と照らす（CF2104）。読めない行は飛ばす。
> - `build` は最初に、前回までの JAR（版やターゲットを変える前のものも）と `report.json` を消す。途中で止まっても、古い成果物が今回の結果に見えないようにするため。
> - reobf は共通コードのクラスまで書き換えるため、配布する JAR は `modJar` タスクで元のクラスファイルを入れ直して作る。
> - 共通コードは独立した Gradle ビルド（`.crossforge/common`）でコンパイルし、ターゲットのビルドが複合ビルドとして参照する。
> - `crossforge-api` という単一の成果物は無く、API はモジュールごとに分かれている。
> - NeoForge の `pack.mcmeta` はローダーが補うので生成しない。
> - 下のレシピの例は、バニラの鉄のクワと同じ形なので実際には使えない。example-mod は別の形にしている。
> - ブロックは `crossforge/models/block/*.json`（`crossforge:cube_all`、`crossforge:cube`、`crossforge:boxes`）から、モデル、blockstate、アイテムのモデルをまとめて生成する。同じ名前の `models/item/*.json` があれば、アイテムの見た目はそちらを使う。状態を持つブロックは `crossforge/blockstates/*.json` も書く（[26 章](26-machines-api.md)）。
> - 1.12.2 のレシピの素材は、種類を分けていないアイテムなら、どのメタデータ値でもよい（32767）と書く。省くと 0 とみなされ、耐久の減った道具が素材にならず、26.2 と食い違う。
> - neoforge-1.21.1 のビルドは 26.2 と同じ規則で作る。違いは 2 点で、`assets/<MOD ID>/items/` を書かず（1.21.4 から）、レシピの素材を ID の文字列ではなく `{"item": ...}` か `{"tag": ...}` で書く（1.21.2 から）。
> - ターゲット固有のソースセット（`src/forge1122` など）には未対応。

`./crossforge build` は共通コードを1回コンパイルし、ターゲットごとに生成した独立の Gradle ビルドを順に(または並列に)起動する。

## 手順

1. `crossforge.toml` を読み、ターゲットと API バージョンを確定する。
2. Capability 検査と共通コード検査を行う([13章](13-capability-matrix.md)、[14章](14-target-specific-code.md))。失敗すればここで止まる。
3. `src/common/java` を Java 8 向けにコンパイルし、`common.jar` を作る。クラスパスは `crossforge-api` のみ。
4. 生成器が各ターゲットの `.crossforge/targets/<id>/` に Gradle ビルド一式、`@Mod` クラス、メタデータ、assets と data を出力する。
5. ターゲットごとに Gradle を起動する。JDK は Gradle の toolchain 機能で取得する。
6. 成果物を検査し(禁止参照、メタデータ、reobf の完了)、`build/crossforge/` に集約する。

## ターゲット別の道具立て

| 項目 | forge-1.12.2 | neoforge-26.2 |
| --- | --- | --- |
| プラグイン | RetroFuturaGradle | ModDevGradle 2.0.x(NeoForge 26.2.x 自身は 2.0.142 を使用) |
| Gradle | 9.x(RFG 自身の wrapper は 9.2.0) | 9.1.0 以上 |
| JDK(toolchain) | 8 | 25 |
| 出力の後処理 | reobf(MCP 名から SRG 名) | なし |
| 代替 | unimined、`anatawa12/ForgeGradle-2.3` | NeoGradle |

**ForgeGradle 2.3 を第一候補にしない理由。** 公式は保守しておらず、保守フォーク(`anatawa12/ForgeGradle-2.3` 837fb50e5d、最終コミット 2024-05)は存在するが、フォーク自身のビルドも Gradle 6.3 のままである。RetroFuturaGradle は README 上は 1.7.10 向けを名乗るが、リポジトリに `testmod1.12` を持ち、`mcVersion.set("1.12.2")` と Java 8 toolchain でビルドしている。GregTech CEu の共有ビルドスクリプトなど 1.12.2 の現役プロジェクトも採用している。unimined は Forge 1.12 用の設定例(`docs/generated/flat-forge-112.gradle.kts`)を持つが、現行 HEAD は 2.0 の書き直しがプレリリース段階にあり、第二候補とする。

**プロセス分離の位置づけ。** 両プラグインが同じ Gradle 9.x で動くので、「Gradle の世代が違うから分ける」必要は当初想定より小さい。それでも独立ビルドにする理由は3つある。プラグイン同士の classpath 衝突を避けられる。片方のターゲットの失敗が他方の設定フェーズを壊さない。将来、古い Gradle しか使えないターゲットを足しても構造が変わらない。各ターゲットは自分の `gradle-wrapper.properties` を持ち、オーケストレーターはそれを起動するだけにする。

## 設定ファイル

```toml
# crossforge.toml
[mod]
id = "examplemod"
name = "Example Mod"
version = "1.0"
entrypoint = "com.example.ExampleMod"
license = "MIT"

[crossforge]
api = "1.0"
modules = ["core", "registry", "events", "item-data", "content"]

[targets."forge-1.12.2"]
forge = "14.23.5.2860"
mcp = "stable_39"
toolchain = "retrofuturagradle"

[targets."neoforge-26.2"]
neoforge = "26.2.0.95"
```

## 生成される Gradle ビルド(1.12.2 側)

```kotlin
// .crossforge/targets/forge-1.12.2/build.gradle.kts (生成物。手で編集しない)
plugins {
    id("com.gtnewhorizons.retrofuturagradle") version "<固定版>"
}

java {
    toolchain { languageVersion.set(JavaLanguageVersion.of(8)) }
}

minecraft {
    mcVersion.set("1.12.2")
}

sourceSets.main {
    java.srcDirs("generated/java", "../../../src/forge1122/java")
    resources.srcDirs("generated/resources")
}

dependencies {
    implementation(files("../../common/common.jar"))          // 共通コード。remap しない
    compileOnly("net.reiga7953:crossforge-api:1.0.0")
    runtimeOnly("net.reiga7953:crossforge-runtime-forge-1.12.2:1.0.0")
}
```

## 生成される Gradle ビルド(26.2 側)

```groovy
// .crossforge/targets/neoforge-26.2/build.gradle (生成物)
plugins {
    id 'net.neoforged.moddev' version '2.0.142'
}

java { toolchain { languageVersion = JavaLanguageVersion.of(25) } }

neoForge {
    version = '26.2.0.95'
    runs {
        client { client() }
        server { server() }
    }
    mods { examplemod { sourceSet sourceSets.main } }
}

sourceSets.main {
    java.srcDirs 'generated/java', '../../../src/neoforge262/java'
    resources.srcDirs 'generated/resources'
}

dependencies {
    implementation files('../../common/common.jar')
    compileOnly 'net.reiga7953:crossforge-api:1.0.0'
    runtimeOnly 'net.reiga7953:crossforge-runtime-neoforge-26.2:1.0.0'
}
```

プラグインの版、Forge のビルド番号、MCP の版は Phase 0 で実際に解決できる組み合わせに確定させる。上の値は形を示すもので、動作確認済みの組ではない。

## リソース生成

中立形式から各ターゲットの形式へ変換する。差が大きいのはここである。

| 種類 | 共通の置き場所 | forge-1.12.2 の出力 | neoforge-26.2 の出力 |
| --- | --- | --- | --- |
| 翻訳 | `crossforge/lang/en_us.json` | `assets/<id>/lang/en_us.lang`。キーは `item.<id>.copper_hammer.name` | `assets/<id>/lang/en_us.json`。キーは `item.<id>.copper_hammer` |
| アイテムモデル | `crossforge/models/item/*.json`(中立) | `assets/<id>/models/item/*.json`。テクスチャは `textures/items/` | `assets/<id>/items/*.json`(クライアントアイテム定義)と `models/item/*.json`。テクスチャは `textures/item/` |
| レシピ | `crossforge/recipes/*.json`(中立ID) | `assets/<id>/recipes/*.json`。メタデータ値と鉱石辞書へ展開 | `data/<id>/recipe/*.json`。タグへ展開 |
| メタデータ | `crossforge.toml` | `mcmod.info` と `@Mod` クラス | `META-INF/neoforge.mods.toml`、`pack.mcmeta`、`@Mod` クラス |

中立レシピの例。

```json
{
  "type": "crossforge:shaped",
  "pattern": ["II", " S", " S"],
  "key": { "I": "cf:iron_ingot", "S": "cf:stick" },
  "result": { "item": "examplemod:copper_hammer", "count": 1 }
}
```

## 生成される成果物

```text
build/crossforge/
├─ examplemod-1.0-forge-1.12.2.jar
│  ├─ com/example/ExampleMod.class                 共通コード(両 JAR で同一バイト列)
│  ├─ com/example/cfgen/ExampleModForge1122.class  生成された @Mod クラス
│  ├─ mcmod.info
│  └─ assets/examplemod/{lang,models,recipes,textures}/
├─ examplemod-1.0-neoforge-26.2.jar
│  ├─ com/example/ExampleMod.class
│  ├─ com/example/cfgen/ExampleModNeoForge262.class
│  ├─ META-INF/neoforge.mods.toml
│  ├─ assets/examplemod/{lang,items,models,textures}/
│  └─ data/examplemod/recipe/
└─ report.json                                     Capability 判定と診断の記録
```
