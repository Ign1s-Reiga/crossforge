# 25. すべてのバージョンへの対応

> **実装の状況**
>
> - 段階 1（`gradle/targets.toml`）と段階 2（対応表と Capability Matrix の範囲の書き方）と段階 3（ランタイムを 1 つのビルドと `runtime/platform/` にまとめる）と段階 4（共通コードを下げる組。4 節の「実装」）と段階 5（Forge のビルドを ForgeGradle 7 に移す。7 節の「ForgeGradle 7 で Forge を足すとき」）と段階 6（`forge-1.12.2`。7 節の「forge-1.12.2 の実装」）と段階 7（`forge-1.16.5`。7 節の「forge-1.16.5 の実装」）と段階 8（`forge-1.21.1`。7 節の「forge-1.21.1 の実装」）と段階 9（`forge-1.20.1` と `neoforge-1.20.1`。7 節の「1.20.1 の実装」）と、段階 10（`neoforge-1.20.4`、`neoforge-1.21.11`、`neoforge-26.4.1`、`forge-26.4.1`。7 節の「…の実装」）と、段階 11（残りの 58 ターゲット。7 節の「1.20.2 から 1.21 の実装」、「1.21.2 から 1.21.11 の実装」、「26.1 から 26.4 の実装」、「forge-1.17.1 から forge-1.20 の実装」、「1.16.5 より前の Forge の実装」）を実装した。いまのターゲットは、「対象」に挙げた 71 個すべて。一覧は `gradle/targets.toml` にある。
> - `targets.toml` には、いまのターゲットの行と、いまのビルドと生成器が使う規則（`java`、`toolchain`、`reobf`、`mappings`、`rename-client`、`game-jopt-simple`、`export-launcher`、`platform`、`metadata`、`pack-format`、`recipe`、`item-definitions`、`tag-namespace`、`model-render-type`、`flattened-blockstates`、`lang`、`biome-modifier`、`connect-at-launch`、`tck-modlauncher`、`java-tool-options`）だけがある。ほかの規則は、使うコードと一緒に足す。
> - `pack-format` は、リソースパックとデータパックの番号を `pack-format.resource` と `pack-format.data` に分けて書く。`resource` を使うのは `metadata` が `mcmod`、`mods`、`neoforge-mandatory-mods` のターゲットだけで、`data` を使うのは `mods` だけ。
> - `"*"` は、対応表でも使える（`cf:logs` のように、全ターゲットで `minecraft:` のタグになるもの）。
> - 範囲の書き方を読む処理は、ツールでは `crossforge-project` の `Targets`、Gradle では `runtime/settings.gradle.kts` にある。
> - 段階 3 で、1 節の設計から次を変えた。
>   - ターゲットは、ルートのプロジェクトではなく `:crossforge2-runtime-<ターゲット>` という 1 つのサブプロジェクトにした（フォルダは `runtime/platform/`）。Gradle はタスクの前回の出力をプロジェクトのパスで覚えるので、全ターゲットが同じパスだと、別のターゲットを挟んだあとに、消したクラスが `build/<ターゲット>` と JAR に残った。サブプロジェクトなら、`--project-cache-dir` を分けなくても残らない。
>   - API、SPI、共通ランタイムの出力も `runtime/build/<ターゲット>/modules/` に分ける。`--project-cache-dir` を分けても、これらのフォルダが 1 つだと、同時に動かした 2 つのビルドが書き合ってコンパイルが止まった。
>   - 使うソースのフォルダは `rules.platform` で決める（段階 9 で足した）。ローダーの名前と違うのは、`forge/` を使う NeoForge 1.20.1 だけ。
>   - ターゲットの名前は、JAR の `META-INF/crossforge2-target.txt` に書く。
>   - NeoForge の前提MODが受け入れるローダーの版は、Minecraft の版に当たる数字までで決めている（`26.2.0.95` なら `[26.2,26.3)`、`26.4.1.5-beta` なら `[26.4.1,26.4.2)`）。`26.2` は、のちに `26.2.1` が出れば受け入れる。修正版が別のターゲットになっているもの（`26.1` に対する `26.1.1`、`26.4` に対する `26.4.1`）は、受け入れない（`[26.1.0,26.1.1)`）。生成する MOD の範囲も同じ。
>   - `backend` は、1 節の表の単位に加えて、違う行だけの小さなクラス（`Locations`、`NamedProperties`、`BlockProperties`、`PayloadRegistration`、`AttachmentSerializer` など）に分けた。`PlatformBackend` は部品を束ねるだけになり、全ターゲットで 1 つ。登録待ちの一覧（`RegistrationQueue`）と、ブロックのデータパックの中身（`BlockDataFiles`）は、Minecraft の型に触れないので `runtime-common` に置いた。
>   - `forge/` の `Registration` は 1.20.4 で閉じた。1.20.5 からは Data Component を登録するが、閉じなくてもコンパイルは止まらないため。
> - 対象を「1.12.2 以降で Forge か NeoForge が出ているすべての Minecraft」にすることは、ユーザーの決定（2026-12-24）。CrossForge 自身と MOD の共通コードを Java 17 で書いて下げること、道具を ForgeGradle 7 と ModDevGradle に寄せることは、試作の結果を見て統括が決めた（同日）。それ以外の「決定」は、この章での設計で、2026-12-24 に統括が確かめて採った。
> - 「実測」「確かめた」と書いたものは、2026-12-24 に調べた。調べ方は最後の「調べた方法」にある。「試作」は、下げる道具と ForgeGradle 7 を本物のサーバーまで動かした別の作業を指す。どれでもないものは未確認。

最終の目標は、工業系の大きな MOD を、1 つの共通ソースから全ターゲットで動かすことである。ターゲットは 4 から 71 に増える。増えた分だけコードを写すと、1 つの不具合を 71 か所で直すことになる。この章では、写さずに済ませる構成と、進める順を決める。

## 決めたこと

| 項目 | 決定 |
| --- | --- |
| ソースの共有 | `runtime/platform/<minecraft か forge か neoforge>/<バージョンの範囲>/` に置き、範囲に入るフォルダをまるごと足す。プリプロセッサは使わない |
| ランタイムのビルド | `runtime/` の 1 つのビルドにまとめ、`-Ptarget=forge-1.19.2` で選ぶ。ターゲットごとのフォルダは無くす |
| ターゲットの定義 | `gradle/targets.toml` の 1 か所。1 ターゲット 1 行と、範囲で書く規則 |
| 対応表 | 「中立ID と同じ名前」を既定にし、違う範囲だけを書く |
| Java 17 より古いターゲット | 共通コードは Java 17 のまま書く。1.16.5 までは Java 8、1.17.1 は Java 16 に、JvmDowngrader で下げたものを入れる。補助クラスは前提MODだけに入れる |
| ビルドの道具 | Forge は ForgeGradle 7、NeoForge は ModDevGradle に寄せる |
| 世代 | A から H の 8 つ。代表は 11 ターゲット |
| 検証 | 変更ごとに代表、夜間に影響する全部、リリース前に 71 全部 |
| 同じ Minecraft の 2 つのローダー | 別のターゲット、別の JAR。Minecraft だけに触れるソースを共有する |

## 対象

Forge が 46、NeoForge が 25 で、合わせて 71。Minecraft のバージョンで数えると 48。

| ローダー | Minecraft |
| --- | --- |
| Forge | 1.12.2、1.13.2、1.14.2 から 1.14.4、1.15 から 1.15.2、1.16.1 から 1.16.5、1.17.1、1.18 から 1.18.2、1.19 から 1.19.4、1.20 から 1.20.4、1.20.6、1.21、1.21.1、1.21.3 から 1.21.11、26.1、26.1.1、26.1.2、26.2、26.3、26.4、26.4.1 |
| NeoForge | 1.20.1 から 1.20.6、1.21 から 1.21.11、26.1、26.1.1、26.1.2、26.2、26.3、26.4、26.4.1 |

- NeoForge の 1.20.3、1.20.5、1.21.2、1.21.6、1.21.7、1.21.9、26.1、26.1.1、26.4、26.4.1 は、最新が beta である。ターゲットには入れるが、文書にそう出す（`targets.toml` に `beta = true` と書く）。通らない原因がローダーの不具合だと確かめたときだけ、理由を書いて後に回せる。ほかのターゲットのリリースは、そのために止めない。
- 新しい Minecraft が出たら、両方のローダーを足す。古いターゲットは落とさない。

## 確かめた事実

設計の根拠になるものだけを挙げる。

**名前と実行環境。**

| 境目 | 事実 |
| --- | --- |
| Java | 1.16.5 までは 8、1.17.1 は 16、1.18 から 1.20.4 は 17、1.20.5 から 1.21.11 は 21、26.1 からは 25 |
| クラスの名前 | Forge は 1.16.5 まで MCP の名前（`net.minecraft.util.ResourceLocation`）、1.17.1 から Mojang の名前（`net.minecraft.resources.ResourceLocation`）で参照している。MCPConfig の外側のクラス名で比べると、1.12.2 と 1.13.2 で同じ名前は 2,066 のうち 1,525、1.13.2 と 1.14.4 では 2,714 のうち 1,275 |
| 実行時のメンバーの名前 | Forge は 1.13.2 から 1.16.5 が `func_…`、1.17.1 から 1.20.4 が `m_…`、1.20.6 からは Mojang の名前。NeoForge は 1.20.1 だけが `m_…` で、1.20.2 からは Mojang の名前。つまり JAR の変換（reobf）が要るのは Forge 1.20.4 までと NeoForge 1.20.1 |
| ソースに書く名前 | 4 組ある。1.12.2 と 1.13.2 は、クラスもメンバーも MCP の名前。1.14.2 から 1.16.1 も MCP の名前だが、クラスの名前が新しい（`EntityPlayer` が `PlayerEntity`）。1.16.2 から 1.16.5 は、クラスが MCP、メンバーが Mojang の名前。1.17.1 からは、どちらも Mojang の名前 |
| ローダーのパッケージ | NeoForge 1.20.1 は `net.minecraftforge`。1.20.2 から `net.neoforged` |
| メタデータ | Forge は 1.13.2 からすべて `mods.toml`。NeoForge は 1.20.4 まで `mods.toml`、1.20.5 から `neoforge.mods.toml` |

**いまのコードとデータ。**

- 対応表の 636 のアイテムは、4 ターゲットで名前が違うのが 1 つ（`cf:short_grass`）だけ。1.13.2 から 26.4.1 の間の 13 のバージョンでアイテムのモデルの一覧と比べると、同じ名前が無いのは 1.13.2 で 8、1.14.4 から 1.16.5 で 3、1.17.1 から 1.20.2 で 1、1.20.3 からは 0。音声 537 は、1.13.2 から 1.15.2 で 4 つ（ゾンビピグリン）が無いだけで、1.16.1 からはすべて同じ名前である。
- 平坦化より前の 1.12.2 では、同じ名前で書けるアイテムは 309、音声は 408。残りは API 1 の対応表（`v1.1.0`）をそのまま使える。

**道具。** 試作は、日本語の Windows 11、Gradle 9.7.1 で行った。

- ForgeGradle 7.0.42 と Renamer 1.2.0 で、1.12.2、1.13.2、1.14.4、1.16.5、1.20.4、26.4 の配布用の JAR を作り、6 つとも本物のサーバーで MOD が動いた。初回は 5 から 9 分、2 回目は 4 から 8 秒、キャッシュは 1 版あたり 156 から 400 MB。
- 1.13.2 と 1.14.2 の準備は、日本語の Windows では `JAVA_TOOL_OPTIONS=-Dfile.encoding=UTF-8` が無いと失敗した。Forge のソースが、JDK 8 の既定の文字コードで読まれるため。
- 1.16.5 以前と 1.20.3 のサーバーには `win_args.txt` が無く、`java -jar` で起動する。
- JvmDowngrader 2.0.1 で、API、SPI、共通ランタイム、例の MOD の共通コードを Java 8 と 16 に下げた。両方で、単体テスト 18 件、`ServiceLoader` による backend の発見、`@Requires` の保持が通った。Java 8 に下げたものは、1.16.5 の本物のサーバーの中でも動いた。
- ModDevGradle 2.0 は、NeoForge 1.20.2 では依存の解決に失敗した。NeoForge が必要な情報（`neoforge-dependencies`）を公開していないため。1.20.3 と 1.20.5 の最新版にも同じ情報が無い。1.20.4 は準備できた。

## 1. ソースの共有

### 比べた方法

| 観点 | 範囲のフォルダ（採用） | 層を重ねる sourceSet | プリプロセッサ（Stonecutter など） |
| --- | --- | --- | --- |
| しくみ | 範囲に入るフォルダを全部足す。同じ名前のファイルは 1 つのターゲットに 1 つだけ | 共通の層に、新しい層のファイルを上書きで重ねる | 1 つのファイルに `//? if >=1.21 {` を書き、ビルドが不要な行を消す |
| IDE | 普通の Java。開いたターゲットのソースだけがソースルートになる | 同じ名前のクラスが 2 つ見える。どちらが効くかは順番を知らないと分からない | 選んでいる版以外の行はコメントなので、補完も名前の変更も効かない |
| 選び間違い | 重なりは javac の「重複するクラス」、抜けは「シンボルが無い」で必ず止まる | 古いファイルが黙って使われる。Gradle の `srcDir` には上書きの考えが無く、除外の処理を自分で書く | 条件の書き間違いは、その版をコンパイルするまで分からない |
| 不具合を直す | 範囲の違うファイルが複数あれば、それぞれ直す。フォルダの名前で、どの版の話かが分かる | 同じ | 1 か所で直る。ここだけは最も強い |
| 1.16.5 と 1.17 の間 | ファイルが分かれるだけ | 同じ | クラスの名前がすべて変わるので、`import` がすべて条件付きになる |
| 道具の制約 | 無い | 無い | 1 つの Gradle ビルドに全ターゲットを並べる形が前提。ForgeGradle と ModDevGradle の同居は未確認。依存が 1 つ増える（LGPL-3.0） |

**範囲のフォルダに決める。** 決め手は 2 つある。選び間違いがすべてコンパイルのエラーになることと、いまの `runtime/forge-1.19-shared` を広げただけで、新しい記法も道具も要らないこと。

弱点は、少しだけ違うファイルが並ぶことである。段階 3 の前の `ForgeTck` は 322 行のうち 2 行だけ、`NeoForgeStack` は 84 行のうち数行だけが違っていた。ファイルを分ける前に、違う行を小さなクラスに抜き出し、そのクラスだけを分ける。`Locations` や `TckVersion` がその役をしている。`ResourceLocation` が 1.21.11 で `Identifier` に変わったような型の改名は、型の名前を書かずに `var` で受ければ、分けるファイルが減る。

### フォルダ

```text
runtime/
├─ settings.gradle.kts            targets.toml を読み、ターゲットの道具とソースを選ぶ
├─ tools/                         道具ごとのビルドスクリプト。版の数だけは増えない
│  ├─ common.gradle.kts           いまの runtime.gradle.kts
│  ├─ server.gradle.kts           いまの forge-server.gradle.kts
│  ├─ moddev.gradle.kts           NeoForge
│  ├─ moddev-legacy.gradle.kts    NeoForge 1.20.1
│  └─ forgegradle.gradle.kts      Forge
├─ platform/
│  ├─ minecraft/                  Minecraft だけに触れるソース。両方のローダーで使う
│  │  ├─ 1.12.2/main/java/...
│  │  ├─ 1.17.1-1.20.1/main/java/.../PlatformWorld.java
│  │  ├─ 1.17.1-1.19.2/main/java/.../BlockDataPack.java
│  │  ├─ 1.19.3-1.20.1/main/java/.../BlockDataPack.java
│  │  └─ 1.20.5+/main/java/.../PlatformWorld.java
│  ├─ forge/                      net.minecraftforge に触れるソース。NeoForge 1.20.1 も使う
│  │  ├─ 1.17.1-1.20.1/{main,tck}/{java,resources}/...
│  │  └─ 1.19.3-1.19.4/main/java/.../CreativeTabs.java
│  └─ neoforge/                   net.neoforged に触れるソース
│     ├─ 1.20.4+/...
│     └─ 26.4+/...
└─ crossforge2-runtime-common/    いまのまま
```

- フォルダの名前は `1.19.3-1.20.1`（両端を含む）、`26.1+`（以降すべて）、`1.16.1`（その版だけ）の 3 通り。比べるのは Minecraft のバージョンで、数字ごとに比べる。
- 上の端は、壊れると分かったところで閉じる。分からない間は `+` のままにする。新しいバージョンには `+` のフォルダがそのまま当たるので、コンパイルが止まったファイルだけを直せばよい。
- ファイルが途中から変わったら、`26.1+` から `26.1-26.3` に `git mv` し、新しい方を `26.4+` に置く。
- クラスのパッケージは、全ターゲットで `net.reiga7953.crossforge2.runtime.platform` にそろえる。いまの `forge119`、`neoforge1211`、`neoforge262` は無くす。クラスの名前も、共有するものは `ForgeStack` ではなく `PlatformStack` のように、ローダーを含めない。
- **範囲は、名前の組をまたがない。** 1.13.2 と 1.14.2 の間（クラスの名前）と、1.16.1 と 1.16.2 の間（メンバーの名前）と、1.16.5 と 1.17.1 の間（クラスの名前）では、同じ処理でもソースが変わる。後者は `import` がすべて変わるので、`1.16.2-1.17.1` のようなフォルダは作れない。
- **1.14.2 から 1.16.1 は、1 つの MCP の名前（`snapshot-20200514-1.16`）で書く。** 1.14.3 までには Mojang の対応表が無く、1.16.1 は Mojang の名前では準備ができない（「1.16.5 より前の Forge の実装」）。間も同じ名前にすれば、組が 1 つで済む。`targets.toml` の `rules.mappings` が決める。
- `minecraft/` に置いてよいかは、`import` では決まらない。`Player#getPersistentData` のように、ローダーが Minecraft のクラスに足したメソッドがあるため。両方のローダーがある範囲では、両方でコンパイルして確かめる。
- `mods.toml` と `pack.mcmeta` は、版の数字だけが違う。1 つのひな形を置き、`targets.toml` の値を `expand` で埋める。

### ソースを選ぶ Gradle の書き方

道具のプラグインは `plugins` ブロックで条件付きにできない。`settings.gradle.kts` が `rootProject.buildFileName` でスクリプトを選ぶ。いまの Forge 1.19 と同じやり方である。

```kotlin
// runtime/settings.gradle.kts（要点だけ）
import org.tomlj.Toml

buildscript {
    repositories { mavenCentral() }
    dependencies { classpath("org.tomlj:tomlj:2.2.0") }
}

val target = providers.gradleProperty("target").get()
val (loader, minecraft) = target.split("-", limit = 2)
val table = Toml.parse(file("../gradle/targets.toml").toPath())

/** "1.19.3-1.20.1"、"26.1+"、"1.17.1" のどれか。両端を含む。 */
fun contains(range: String): Boolean {
    val from = range.removeSuffix("+").substringBefore("-")
    return compare(minecraft, from) >= 0 && (range.endsWith("+") || compare(minecraft, range.substringAfter("-")) <= 0)
}

/** 合う規則は、ちょうど 1 つでなければならない。 */
fun rule(name: String) = table.getTable("rules.$name")!!.toMap().filterKeys {
    val words = it.split(" ")
    (words.size == 1 || words[0] == loader) && contains(words.last())
}.values.single()

rootProject.name = "crossforge2-runtime-$target"
rootProject.buildFileName = "tools/${rule("toolchain")}.gradle.kts"
gradle.extra["target"] = target
gradle.extra["sources"] = listOf("minecraft", rule("platform")).flatMap { root ->
    file("platform/$root").listFiles().orEmpty().filter { contains(it.name) }
}
includeBuild("..")
```

```kotlin
// runtime/tools/common.gradle.kts（要点だけ）
layout.buildDirectory = file("build/${gradle.extra["target"]}")
for (folder in gradle.extra["sources"] as List<*>) {
    for (name in listOf("main", "tck")) {
        sourceSets[name].java.srcDir((folder as File).resolve("$name/java"))
        sourceSets[name].resources.srcDir(folder.resolve("$name/resources"))
    }
}
```

コマンドは `./gradlew -p runtime -Ptarget=forge-1.19.2 tck -Peula=true` になる。IDE では `runtime/` を開き、個人の `gradle.properties` か起動の設定で `target` を選ぶ。複数のターゲットを同時に動かすときは、`--project-cache-dir runtime/build/<ターゲット>/.gradle` を付けて、Gradle の作業フォルダを分ける。IntelliJ IDEA での読み込みは未確認。

### 試した結果

いまの 4 ターゲットの `main` を機械的に並べ替えた写しで、上のスクリプトがそのまま動くことを確かめた。4 つともコンパイルできた。続けて、ソースを何も足さずに、間のバージョンを選んでコンパイルした。

| ターゲット | 当てたフォルダ | 結果 |
| --- | --- | --- |
| `forge-1.19` | `1.17.1-1.19.2`、`1.17.1-1.20.1` | 通った |
| `forge-1.19.3` | `1.19.3-1.20.1`、`1.17.1-1.20.1` | 通った |
| `forge-1.20.1` | 同じ | 4 ファイルで止まった。原因は 3 つ。`Material` が無い、`CreativeModeTabEvent` が無い、`Entity.level` が private |
| `forge-1.18.2` | `1.17.1-1.19.2`、`1.17.1-1.20.1` | 2 ファイルで止まった。`RegisterEvent` が無く、`PackResources` の形が違う |
| `forge-1.17.1` | 同じ | 4 ファイルで止まった。上の 2 つに加えて、通信のパッケージが違う（JDK 17 でコンパイルした） |
| `neoforge-1.21` | `1.20.5-1.21.11`、`1.20.5+` | 通った |
| `neoforge-1.20.6` | 同じ | 4 ファイルで止まった |
| `neoforge-1.21.4` | 同じ | 4 ファイルで止まった |
| `neoforge-1.21.11` | 同じ | 7 ファイルで止まった。多くは `ResourceLocation` の改名 |
| `neoforge-26.1.2` | `26.1+`、`1.20.5+` | 通った |
| `neoforge-26.3` | 同じ | `BlockDataPack` だけで止まった |
| `neoforge-26.4.1` | 同じ | `BlockDataPack` と `CrossForgeBlock` で止まった |

NeoForge の backend は 14 ファイル、Forge は 13 ファイルある。範囲を広めに書いておけば、間のバージョンの多くは直さずに済み、壊れたところはファイルの単位で分かる。確かめたのはコンパイルだけで、動作は `tck` を通すまで分からない。

### `backend` の分け方

段階 3 の前の `ForgeBackend` と `NeoForgeBackend` は、登録、タブ、データパック、プレイヤーのデータを 1 つのクラスに持っていた。どれか 1 つの境目で全体を分けることになるので、段階 3 で次の単位に分けた。どれも SPI は変えていない。

| クラス | 分かれる境目 |
| --- | --- |
| `Registration`（登録の時期とイベント） | 1.12.2、1.13.2、1.19（`RegisterEvent`）、NeoForge |
| `CreativeTabs` | 1.19.3、1.20 |
| `BlockDataPack` | 1.13.2、1.17.1、1.19.3、1.20.5 など |
| `PlatformStack`（アイテムのデータと耐久） | 1.20.5（Data Component） |
| `PlatformNetwork` | 1.13.2、1.14.4、1.17.1、1.18、1.20.2、NeoForge 1.20.4 |
| `PlatformAttachment`、`PlatformAttachments` | NeoForge 1.20.3 から Data Attachment、ほかは Forge の永続データ |

26 章で足すブロックエンティティ、インベントリ、画面、エネルギー、液体、描画も、機能ごとに 1 クラス以上に分け、1 つの大きな backend に集めない。

## 2. ターゲットの定義

### いまの 7 か所

[adding-a-target.md](../adding-a-target.md) の手順では、カタログ、Capability Matrix、対応表、`TargetProfile`、ゴールデン、ランタイム、TCK を直す。このうち、版の数字と「前の版と同じ」という情報を書く作業は、すべてデータから導ける。

### `gradle/targets.toml`

```toml
# ターゲットの一覧。値はビルドに使うローダーの版。1 ターゲット 1 行
[targets]
"forge-1.12.2"    = { version = "14.23.5.2860" }
"forge-1.19.2"    = { version = "43.5.2" }
"neoforge-1.20.1" = { version = "47.1.106" }
"neoforge-26.2"   = { version = "26.2.0.95" }
"neoforge-26.4.1" = { version = "26.4.1.5-beta", beta = true }

# 規則。キーは「[ローダー] 範囲」。どのターゲットにも、ちょうど 1 つだけ合うこと
[rules.java]
"1.12.2-1.16.5"  = 8
"1.17.1"         = 16
"1.18-1.20.4"    = 17
"1.20.5-1.21.11" = 21
"26.1+"          = 25

[rules.toolchain]
"forge 1.12.2+"          = "forgegradle"
"neoforge 1.20.1"        = "moddev-legacy"
"neoforge 1.20.2-1.20.3" = "neogradle"
"neoforge 1.20.4"        = "moddev"
"neoforge 1.20.5"        = "neogradle"
"neoforge 1.20.6+"       = "moddev"

[rules.classes]               # どの組の共通クラスを入れるか
"1.12.2-1.16.5" = 8
"1.17.1"        = 16
"1.18+"         = 17

[rules.platform]              # runtime/platform のどちらのローダーのソースを使うか
"forge 1.12.2+"    = "forge"
"neoforge 1.20.1"  = "forge"
"neoforge 1.20.2+" = "neoforge"

[rules.reobf]
"1.12.2-1.20.4" = true        # ForgeGradle で作るターゲットだけが読む
"1.20.6+"       = false

[rules.metadata]
"forge 1.12.2"           = "mcmod"
"forge 1.13.2+"          = "mods"
"neoforge 1.20.1"        = "mods"
"neoforge 1.20.2-1.20.3" = "neoforge-mandatory-mods"   # neoforge-old-mods の必須の依存を mandatory で書き、pack.mcmeta も入れる
"neoforge 1.20.4"        = "neoforge-old-mods"   # 中身は neoforge-mods と同じで、名前が mods.toml
"neoforge 1.20.5+"       = "neoforge-mods"

[rules.recipe]                # フォルダ、結果のキー、素材の書き方の組み合わせ
"1.12.2"         = "forge-1.12"
"1.13.2-1.20.4"  = "recipes-item"         # recipes/、result.item
"1.20.5-1.20.6"  = "recipes-id"           # recipes/、result.id
"1.21-1.21.1"    = "recipe-id"            # recipe/、result.id
"1.21.2+"        = "recipe-id-string"     # recipe/、result.id、素材は "minecraft:stick"
```

ほかに `pack-format`（番号の組）、`item-definitions`（1.21.4 から `assets/<id>/items/`）、`model-render-type`（1.19 から 1.21.11 まで、草花のモデルに `render_type` を書く。[41 章](41-plants-and-projectiles.md)）、`flattened-blockstates`（1.12.2 だけ、モデルの参照の `block/` を省き、状態の無いブロックを `"normal"` と書く）、`lang`（1.12.2 だけ `.lang`）、`tag-folder`（1.20.6 まで `tags/items`、1.21 から `tags/item`）、`tag-namespace` を同じ形で書く。例の中のレシピの境目は、1.20.4、1.20.5、1.21.1、1.21.3 の実物のレシピで確かめた。

- **規則が 0 個か 2 個以上合ったらエラー。** 書き忘れと重なりを、テストと Gradle の両方で止める。
- **この表に分岐を書いても、「ターゲット名で分岐しない」は守られる。** ローダー名と範囲が現れるのはデータだけで、コードは規則の値（`"recipe-id"` など）だけを見る。
- **範囲の書き方は 1 つだけ。** フォルダの名前、`targets.toml`、Capability Matrix、対応表が同じ形を使う。

### 流し先

| 使う所 | 使い方 |
| --- | --- |
| ランタイムのビルド | `settings.gradle.kts` が直接読む |
| 生成器 | `TargetProfile.ALL` を手で並べるのをやめ、規則の値から `Generator` の組み合わせを作る。`targets.toml` は、いまのカタログと同じくリソースとして JAR に入れる |
| CLI | 使えるターゲットの一覧と、CF1001 の候補に使う。`crossforge.toml` のローダーの版は省けるようにし、省いたら `targets.toml` の版を使う |
| Capability Matrix と対応表 | 範囲の書き方を、ターゲットの一覧で展開する |
| 文書 | `writeMatrix` と同じ形で、対応ターゲットの一覧を作る。Capability Matrix は 71 列では読めないので、同じ状態が続く範囲をまとめて出す |
| 夜間の検証 | 変えたファイルのフォルダの範囲から、動かすターゲットを決める |

`gradle/libs.versions.toml` には、ツールとプラグインの版だけを残す。ターゲットの版と `java-<短い名前>` は `targets.toml` に移す。

API の `Target` には、ターゲットごとの定数をもう足さない。`Target.of("forge", "1.20.1")` がすでに使える。定数を足すたびに `api/api-<版>.txt` が変わり、「API を変えずにターゲットを足せる」という `Target` の目的に反するため。いまの 4 つの定数は残す。backend の `target()` は、ビルドが JAR に書いた値を読む。

範囲を調べる処理は、`settings.gradle.kts` と生成器の両方に 10 行ほど要る。Gradle の設定の段階では、同じリポジトリのツールをまだ使えないため、この重複は受け入れる。

### 対応表の書き方

```toml
# items.toml。書いていないターゲットは、"cf:" を "minecraft:" に替えた名前になる
"cf:stick"         = {}
"cf:short_grass"   = { "1.13.2-1.20.2" = { item = "minecraft:grass" }, "1.12.2" = { item = "minecraft:tallgrass", meta = 1 } }
"cf:dirt_path"     = { "1.13.2-1.16.5" = { item = "minecraft:grass_path" }, "1.12.2" = { unsupported = true } }
"cf:copper_ingot"  = { "1.12.2-1.16.5" = { unsupported = true } }
"cf:acacia_planks" = { "1.12.2" = { item = "minecraft:planks", meta = 4 } }

# groups.toml。既定は、タグの名前空間（forge か c）に中立ID のパスを付けた名前
"cf:bones"         = { "forge 1.13.2" = { unsupported = true } }
"cf:gravels"       = { "forge 1.13.2-1.20.6" = { tag = "forge:gravel" }, "neoforge 1.20.1-1.20.4" = { tag = "forge:gravel" } }

# api-2.0.toml。"*" は、ほかの行に合わないターゲットすべて
["modern.data-attachment"]
"*"                = { status = "emulated" }
"neoforge 1.20.3+" = { status = "native" }
```

（`cf:dirt_path` と 1.12.2 の値は形を示すための例で、実際の値は移すときに API 1 の表と実物で決める。）

- 636 のアイテムと 537 の音声は、ほとんどが `= {}` になる。71 列を手で保つ必要は無い。
- **総称のタグは、アイテムより違いが多い。** Forge 1.13.2 には、いまの表のタグのうち 25 が無い。Forge 1.21.1 から 1.21.11 には `c:` のタグが 21 無い（21 のすべてが `forge:` の名前で残っていて、中身も NeoForge の `c:` と同じ）。Forge 26.4.1 では、すべてが `c:` の名前である。柵のゲートとレコードだけ、26.x で増えたアイテムが 2 つずつ抜けている。NeoForge 1.20.5 では 9、1.20.6 では 5、1.21 では 3 が無い。
- **黙って通さない。** 既定の名前に頼るので、対応の間違いはビルドでは見つからない。いまと同じく、TCK が全行を実際のゲームのレジストリと照合する。ランタイムの `tck` は、この照合を通るまで合格にしない。
- Capability Matrix は、合う行が無ければ読み込みで止め、テストを落とす。71 列では、書き忘れに気付けないため。

## 3. 世代の区切り

### 境目と根拠

「消えたクラス」は、1 つ前のバージョンにあって無くなった `net.minecraft` の外側のクラスの数。1.14.4 から 1.21.11 は Mojang の対応表、26.1 からは配布 JAR で数えた。

| 境目 | 消えたクラス | 変わるもの |
| --- | --- | --- |
| 1.12.2 と 1.13.2 | — | ID の平坦化。レシピとタグがデータパックになる。`mcmod.info` から `mods.toml`。通信が `SimpleChannel` |
| 1.13.2 と 1.14.2 | — | MCP の名前が大きく変わる（`EntityPlayer` から `PlayerEntity`、`NBTTagCompound` から `CompoundNBT`）。`DeferredRegister` と `FluidAttributes` は 1.14.4 から。Mojang の対応表も 1.14.4 からある |
| 1.15.2 と 1.16.1 | 140 | ブロックの性質が `AbstractBlock` に移る。1.16.1 と 1.16.2 の間でも 153 消える |
| 1.16.5 と 1.17.1 | 名前はすべて変わる | Java 16。クラスの名前が Mojang の名前になる。通信のパッケージも、1.17.1 だけの `fmllegacy` を経て 1.18 で移る |
| 1.18.1 と 1.18.2 | 30 | `TagKey` |
| 1.18.2 と 1.19 | 110 | `RegistryEvent.Register` から `RegisterEvent`。`FluidType`、`BiomeModifier`。`Component.literal` |
| 1.19.2 と 1.19.3 | 70 | `BuiltInRegistries`、クリエイティブタブ、データパックの読み方 |
| 1.19.4 と 1.20 | 41 | `Material` が消える。`GuiGraphics`。タブのイベントの名前 |
| 1.20.1 と 1.20.2 | 40 | 通信の `CustomPacketPayload`、`RecipeHolder`。Forge の `SimpleChannel` のパッケージ。NeoForge のパッケージと実行時の名前 |
| 1.20.3 と 1.20.4 | 0 | Minecraft は同じ。NeoForge の通信が `SimpleChannel` から payload の登録に変わる |
| 1.20.4 と 1.20.5 | 60 | Java 21。Data Component、`StreamCodec`、`useItemOn`。Forge の実行時の名前。NeoForge のメタデータ |
| 1.21.1 と 1.21.2 | 89 | `Item.Properties.setId`、`InteractionResult`、レシピの素材の書き方。既存のメンバーが最も多く消える（5,599） |
| 1.21.3 から 1.21.11 | 70、92、16、56、373 | 1.21.4 の `items/`、1.21.5 の NBT の `Optional`、1.21.6 の `ValueInput`、1.21.9 の NeoForge の `ResourceHandler`、1.21.11 の `Identifier` |
| 1.21.11 と 26.1 | 139 | Java 25。難読化が無くなり、対応表も配られない。`GuiGraphics` が無くなる |
| 26.2 と 26.3 | 271 | `PackResources` のメソッド。NeoForge の `IItemHandler`、`IEnergyStorage`、`IFluidHandler` が消える |
| 26.3 と 26.4 | 73 | `RenderPipelines` が消える。NeoForge の `FluidType` と `RegisterMenuScreensEvent` が消える |

クラスが 1 つも消えず、消えたメンバーも 30 以下の隣どうしは、同じソースで済む見込みが高い。1.15 と 1.15.1、1.16.2 と 1.16.3、1.18 と 1.18.1、1.19.1 と 1.19.2、1.20 と 1.20.1、1.20.3 と 1.20.4、1.20.5 と 1.20.6、1.21 と 1.21.1、1.21.2 と 1.21.3、1.21.6 から 1.21.8、1.21.9 と 1.21.10、26.1 から 26.1.2、26.4 と 26.4.1 が当たる。1.16.3 から 1.16.5 もこれに近い（クラスは消えず、メンバーが 44）。1.16.2 と 1.16.3 は、鉱石だけが違った（1.16.3 で増えた `BiomeLoadingEvent` を使うため）。

### 世代と代表

| 世代 | 範囲 | ターゲットの数 | 代表 | 道具 |
| --- | --- | --- | --- | --- |
| A | 1.12.2 | 1 | `forge-1.12.2` | ForgeGradle 7 |
| B | 1.13.2 から 1.16.5 | 12 | `forge-1.16.5` | ForgeGradle 7 |
| C | 1.17.1 から 1.20.1 | 12 | `forge-1.19.2`、`forge-1.20.1` | Forge は ForgeGradle 7、NeoForge 1.20.1 は ModDevGradle の legacyforge |
| D | 1.20.2 から 1.20.4 | 6 | `neoforge-1.20.4` | Forge は ForgeGradle 7、NeoForge は ModDevGradle か NeoGradle |
| E | 1.20.5 から 1.21.1 | 7 | `forge-1.21.1`、`neoforge-1.21.1` | 同上 |
| F | 1.21.2 から 1.21.11 | 19 | `neoforge-1.21.11` | 同上 |
| G | 26.1 から 26.3 | 10 | `neoforge-26.2` | 同上 |
| H | 26.4 以降 | 4 | `forge-26.4.1`、`neoforge-26.4.1` | 同上 |

- **26.4 は別の世代にする。** 消えるクラスの数は 26.3 の方が多いが、液体、画面の登録、描画の入口が同時に替わる。どれも 26 章の機能の土台で、代表が 26.2 だけだと、この違いは夜間まで見つからない。26.3 で消える `IItemHandler` などは、置き換えの `ResourceHandler` が 1.21.9 からあり、26.4.1 の代表で確かめられるので、26.3 に代表は置かない。
- `forge-1.19.4` は代表から外し、間を埋めるターゲットにする。
- 機械を作る MOD には液体が要る。Forge 1.13.2、1.14.2、1.14.3 には液体を登録するしくみが無い。共通部が ID と量で持ち、CrossForge の MOD どうしでだけつながる `limited` にすると決めた（2026-12-24）。ターゲットからは外さない。

### 先に作る順

難しいものから作る。下げた共通コードと平坦化は、API の形を変えるかもしれない唯一の要素で、2.0.0 で API を固定する前に終えなければならない。

1. `forge-1.12.2`。backend は API 1 のものを元にできる。平坦化と、下げた共通コードを、最も条件の厳しい所で確かめる。API 1 は RetroFuturaGradle を使っていたので、MCP の名前の版の違いで直す所が出た（7 節の「forge-1.12.2 の実装」）。
2. `forge-1.16.5`。クラスが MCP、メンバーが Mojang の名前の世代。
3. `forge-1.21.1`。同じ Minecraft の 2 つのローダーでソースを共有できるかを、すでにある `neoforge-1.21.1` と比べて確かめる。
4. `forge-1.20.1` と `neoforge-1.20.1`。使われることが多い版で、2 つが同じソースで済む見込み。
5. `neoforge-1.20.4`、`neoforge-1.21.11`、`forge-26.4.1`、`neoforge-26.4.1`。これで代表がそろう。
6. 間を埋める。世代の中で、代表に近いものから足す。26.x、1.21.x、1.20.x、1.18 と 1.19、1.17.1、1.16 と 1.15、1.14 と 1.13.2 の順にする。1.13.2 は、名前もタグも代表の 1.16.5 から最も遠いので最後にする。

## 4. Java 17 より古いターゲットと「同じクラスファイル」

### 決定

**共通コードは Java 17 のまま書き、Java 17 より古いターゲットの分だけ JvmDowngrader で下げる。** 対象は API、SPI、共通ランタイム、TCK の共通部、MOD の共通コード。

| 比べた案 | 良い点 | 採らない理由 |
| --- | --- | --- |
| 全体を下げる（採用） | API の record も、MOD 作者の書き方もそのまま | — |
| CrossForge 自身と MOD を Java 8 で書く | 道具に頼らない。すべての JAR が 1 組のクラスで済む。直すのは 72 ファイルのうち 5 か所だけで、`--release 8` でコンパイルできることも確かめた | API の record 4 つを普通のクラスに戻し、以後の API と MOD でも record、switch 式、`List.of` を使えなくする。13 のターゲットのために、残りの 58 と 26 章の API を縛る |

試作で、下げた共通部が本物の 1.16.5 のサーバーの中でも動いたので、道具に頼る危険は受け入れられる。ただし、下の 3 つの決まりを必ず一緒に入れる。

### 原則の書き換え

いまの「同じクラスファイルがすべての JAR に入る」は、次のように変わる。

> 共通コードは 1 回だけコンパイルする。Java 17 以上のターゲットには、そのクラスファイルをそのまま入れる。Java 17 より古いターゲットには、そこから下げた組を入れる。組は Java 8 と Java 16 の 2 つで、同じ組を使う JAR では、共通コードはすべて同じバイト列になる。

| 組 | ターゲット | 数 |
| --- | --- | --- |
| 17（下げない） | 1.18 から | 57 |
| 16 | `forge-1.17.1` | 1 |
| 8 | 1.12.2 から 1.16.5 | 13 |

### 流れ

1. `--release 17` で共通コードをコンパイルする。いまと同じ。
2. CF1101 と Capability の検査を、下げる前のクラスに 1 回だけ行う。
3. `targets` に要る組だけを作る。JvmDowngrader で下げ、補助クラスへの参照を前提MODのパッケージに付け替える。
4. ターゲット別のコード（`@Mod` のクラスと backend）は、そのターゲットの JDK で、下げた組に対してコンパイルする。JDK 8 の javac は Java 17 のクラスを読めないため、下げる前の API では通らない。
5. 名前を変換したあと、いまと同じく、組のクラスを JAR に戻す。

### 補助クラスは前提MODだけに入れる

JvmDowngrader は、古い Java に無い標準ライブラリの代わりに、補助クラス（元のパッケージは `xyz.wagyourtail.jvmdg`）を使う。全体を `net.reiga7953.crossforge2.jvmdg` に移して前提MODの JAR に入れる。約 1.6 MB。MOD の JAR には入れず、参照だけを書く。

- **record の親を 1 つにするため。** 下げた record の親は、`java.lang.Record` の代わりの補助クラスになる。MOD ごとに補助クラスを持つと、前提MODの `Id` の親と、MOD から見た record の親が別のクラスになる。試作では、`List.of(id, pos)` を record として扱う所が `VerifyError` か `ClassCastException` になり、`instanceof Record` は黙って false になった。
- **MOD の作者に配布の条件を負わせないため。** 補助クラスは LGPL-2.1 である。MOD の JAR に入れると、ソースを公開しない作者にも、下げる前の JAR の提供などが要る。
- MOD どうしでパッケージが重なる心配も、MOD ごとの付け替えも無くなる。

代わりに、互換の決まりが 1 つ増える。**前提MODは、同じ API 世代の間、一度入れた補助クラスとそのメンバーを消さず、形も変えない。** 前の版でビルドした MOD が参照しているため。[17 章](17-compatibility-policy.md) に次を足す。

- `api/api-<版>.txt` と同じやり方で、補助クラスの public と protected の型とメンバーを組ごとに記録し、消えたらテストを落とす。増えるのはよい（増えたら記録に足す）。
- JvmDowngrader の版は、前提MODの版と一緒に決まる。MOD のビルドは、参照する前提MODと同じ版の道具を使う。版を上げて何かが消えたときは、消えた分を前の版から残すか、上げるのをやめる。
- 新しい前提MODで増えた補助クラスを使う MOD は、古い前提MODでは動かない。いまの依存の範囲（`[<ビルドした版>,3.0)`）が、これを起動のときに止める。
- 補助クラスは MOD 向けの API ではない。MOD の共通コードに直接書いたら CF1101 で止める。

前提MODの JAR に、LGPL-2.1 の全文、JvmDowngrader を使っていることの通知、そのソースの場所（使った版のもの）を入れる。パッケージを移すのはライブラリの改変に当たるとみて、移したことと日付、移す手順の場所も通知に書く。下げる前の前提MODも、ソースから同じ手順で作れるようにする。これは法的な助言ではない。

### 検査器への影響

| 検査 | 変更 |
| --- | --- |
| `CommonCode`（CF1101 と Capability） | 下げる前のクラスを調べる。補助クラスのパッケージ（`net.reiga7953.crossforge2.jvmdg`）を直接使ったコードも CF1101 で止める |
| `ArtifactCheck`（CF1502） | 比べる相手を、そのターゲットの組のフォルダにする。仕組みは変えない |
| **Java の API との照合（新しい）** | 下げた JAR のクラス、メソッド、フィールドへの参照を、その Java の API、JAR の中、前提MODと補助クラスの一覧のどれかから探す。無ければ、共通コードの行を示して止める |
| **record の成分（新しい）** | Java 8 の組を作るとき、`byte` か `short` の成分を持ち、`toString` を自分で書いていない record を止める |
| クラスファイルの版（新しい） | JAR の全クラスの版が、ターゲットの Java 以下かを調べる |

- **API の照合が要る理由。** 置き換えの無い API を使っても、道具は成功で終わる。試作では `Character.UnicodeBlock.ADLAM` は警告だけ、`IntBuffer.put(int, IntBuffer, int, int)` は何も出ず、どちらも Java 8 での実行時に落ちた。
- **照合に古い JDK は要らない。** JDK には、`--release` のための古い版の API の一覧（`lib/ct.sym`）が入っている。JDK 21 のものを読み、Java 8 の一覧に上の 2 つが無く、`IntBuffer.put(int[], int, int)` と `Record` の有無も正しいことを確かめた。ツールは JDK 21 で動くので、追加の取得は無い。一覧は、`lib/ct.sym` を直接ではなく、javac の公開の API（`--release` と `Elements`）で読む。Java 8 の一覧には `sun.misc` と `sun.reflect` が無いので、この 2 つだけは Java 9 の一覧から探す。
- **record の検査が要る理由。** JvmDowngrader 2.0.1 が作る `toString` は、`byte` と `short` で `NoSuchMethodError` になる。2.1.0 の開発版では直っている。正式版が出て直ったことを確かめたら、この検査を消す。問題のコードは MOD のクラスの中に作られるので、前提MODを替えても直らず、MOD の作り直しが要る。

新しい 3 つは、検査器の `DowngradeCheck` に作った。番号は、API との照合が CF1503、record が CF1102、クラスファイルの版が CF1504、API の一覧を読めないときが CF1505（[15 章](15-diagnostics.md)）。ルートのビルドも MOD のビルドも、下げるたびに使う。record の検査は、下げると成分の情報が消えるので、下げる前のクラスに行う。

### 残る違い

2.0.1 で Java 8 に下げると、次が Java 17 と変わる。ビルドでは止めず、[docs/guide](../guide/reference.md) に書く。2.1.0 の開発版では、`NaN` の比較、入れ子の名前、`List.of` と `Set.of` が直っていた。

- record の `equals` が、`double` と `float` を `==` で比べる。`NaN` どうしが等しくならず、`0.0` と `-0.0` が等しくなる。API では `Position` が当たる。
- record の `hashCode` の値と、入れ子の record の `toString` の名前が変わる。`HashMap` の並びに頼るコードは、もともと書いてはいけない。
- `List.of(null)` と `Set.of(1, 1)` が例外を出さない。

### 実装（段階 4）

| もの | 場所 |
| --- | --- |
| 下げて、補助クラスへの参照を移し、名前順と固定時刻で詰め、検査する道具 | `tooling/crossforge-downgrader` の `Downgrader`。JvmDowngrader を呼ぶのはここだけで、MOD のビルドでも同じものを使う |
| Gradle のタスクと variant | `gradle/downgrade.gradle.kts` |
| MOD の共通コードを下げるタスク | 生成器の `CommonBuild`（`.crossforge/common` のビルド） |
| 補助クラスと、ライセンスと通知 | `lib/crossforge2-jvmdg`。どちらも JAR の `META-INF/jvmdowngrader/` に入る |
| 補助クラスの記録 | `api/jvmdg-java8.txt`、`api/jvmdg-java16.txt`（[17 章](17-compatibility-policy.md)） |

- `api/`、`runtime/crossforge2-spi`、`runtime/crossforge2-runtime-common`、`testkit/crossforge2-tck` の各モジュールに `downgradeJava8` と `downgradeJava16` があり、`check` で動く。検査で 1 つでも見つかれば、行を示して止まり、下げた JAR を作らない。
- 下げた JAR は、`java8Elements` と `java16Elements` という variant にした。ターゲットのビルドは分類子を書かず、Java の版の属性（`org.gradle.jvm.version`）で選ぶ。Maven リポジトリでも、`includeBuild` でも同じように選べる。Java 8 の toolchain を使うビルドの `compileClasspath` は、何も書かなくても Java 8 の組になる。JAR に同梱する依存のように自分で作った configuration には、属性を書く。Java 17 以上では、今までどおり下げていない JAR が選ばれる。
- 補助クラスは、下げた variant だけの依存なので、前提MODに同梱する依存に自動で入る。
- 単体テストは、テストのクラスも同じ道具で下げて、`testJava8` と `testJava16` が本物の JDK 8 と 16 で動かす。JUnit 5 は Java 8 で動く。JUnit 6 は Java 17 が要るので、古い組がある間は上げない。
- 道具には JvmDowngrader の Gradle プラグインではなく、ライブラリを使った。プラグインが下げる補助クラスは毎回並びと時刻が変わり、パッケージを移す処理も別に要るため。
- 補助クラス自身には、API との照合を行わない。下げるときにだけ使うメソッドが、ゲームには無い ASM と JvmDowngrader のクラスを参照しているため。それを除くと、Java 8 に無いものを使うのは `J_L_I_ConstantBootstraps` の 3 か所だけだった。共通コードに `java.lang.invoke.ConstantBootstraps` を直接書かなければ当たらない。
- Java 16 には `java.lang.Record` があるので、Java 16 の組の record の親は補助クラスにならない。
- 下げる JVM には `-XX:ActiveProcessorCount=2` を渡す。JvmDowngrader 2.0.1 は、「プロセッサ数 - 1」本のスレッドから排他なしの `HashSet` に書き、まれに `ClassCastException` で落ちるため。スレッドの数を決める設定は無い。

#### MOD のビルド

- `crossforge.toml` に Java 17 より古いターゲットがあるときだけ、生成した共通コードのビルド（`.crossforge/common`）に `classesJava8`（か `classesJava16`）が入る。Java 17 で 1 度だけコンパイルした JAR を `Downgrader` で下げ、`build/classes/java8` に置く。古いターゲットが無ければ、生成物は今までと 1 文字も変わらない。
- 下げるのは CLI の中ではなく、生成した Gradle のビルドの中。下げた API と補助クラスを Gradle が Java の版の属性で選べ、IDE から `runClient` を動かしたときにも古い組が残らない。
- CLI は、共通コードの検査（CF1101 と Capability）のあとに下げるタスクを動かし、CF1102、CF1503、CF1504 が出たら、ターゲットのビルドに進まずに止める。できた JAR は、そのターゲットの組とバイト単位で比べ（CF1502）、全クラスの版も調べる（CF1504）。
- 道具（`crossforge-downgrader` と、それが使う検査器など）は、API と同じ Maven リポジトリに入れる。配布物でも `repo/` から使える。JvmDowngrader 自身は、MOD をビルドするときに Maven Central から取得する。

確かめたこと（2026-12-24、同じ PC）:

- 再現性。別のフォルダ（名前に空白を含む）、別の時刻で、キャッシュを使わずに作った下げた JAR と補助クラスの JAR が、すべて同じバイト列になった。別の PC と OS では確かめていない。
- 行番号。下げる前と後で、行番号の表の 3241 項目が、Java 8 と 16 のどちらでもすべて同じだった。例外の行も JDK 8、16、17、21 で一致した。
- 単体テスト。71 件が、JDK 8、16、17 ですべて通った。
- Java 17 以上の 4 ターゲットの前提MODと example-mod の JAR は、1 バイトも変わらない。

## 5. 検証

### 分け方

| いつ | 対象 | すること |
| --- | --- | --- |
| コミットごと | ゲームなし | 単体テスト。共通ランタイムの単体テストは、下げた組を JDK 8 と 16 でも動かす。71 すべてで生成器を動かし、エラーが無いことと、期待値（ゴールデン）と 1 文字ずつ同じことを確かめる |
| main に入れる前 | 代表の 11 | `publish`、例の MOD のビルド、`tck` |
| 夜間 | 変えた範囲のフォルダが当たるターゲット。共通部、対応表、`targets.toml` を変えた日は 71 すべて | コンパイルと `tck` |
| 通信か画面を変えたとき | 代表の 11 | `tckNetwork`。ウィンドウが開くので手元で動かす |
| リリース前 | 71 すべて | `tck` と `tckNetwork`、配布物のビルド |

- 代表だけで合格にして配布しない。コンパイルが通っても、挙動の違いは残る。1.21.1 の `hurtAndBreak` の例（[8 章](08-backend-spi.md)）が、それに当たる。
- 期待値は、いままでどおり全ターゲットで 1 組にする。世代ごとの期待値は作らない。例外は、API 1 の `forge-1.12.2` に Data Attachment が無いために違う `tckCompat` の分と、下の「検査の結果」に挙げたものだけ（`expected/<ターゲット>/`）。
- 1 時間分の tick を進める長い試験（`tckSoak`）は、`forge-1.12.2`、`neoforge-1.21.1`、`neoforge-26.2` だけで動かす。早送りするので、どれも 2 分かからない。`--soak` は `--targets` で選んだ全部で動かすので、分けて動かす。
- `tckCompat` は `forge-1.12.2` でも動く（実装した）。API 1 で作った 1.12.2 のワールドを、API 2 で開けることを確かめるため。

### 時間とディスクの見積もり

実績は、1 ターゲットの `tck` が 25 から 60 秒、`tckNetwork` が 26 から 40 秒、`publish` が 6 から 25 秒、ビルドのフォルダが 90 から 290 MB。初めて用意するときは、ForgeGradle 7 で 5 から 9 分と 156 から 400 MB、ModDevGradle で 2.5 から 5 分と 280 から 500 MB かかった（ほかの作業と同時に動かした値）。段階 5 で、まっさらな Gradle のキャッシュから `forge-1.19.2` を用意すると、キャッシュは約 900 MB になった。約 480 MB は、JDK 17 が見つからないときに ForgeGradle が自分で取得する JDK で、版を増やしても 1 つで済む。`tckNetwork` は、ほかに、Minecraft のもう 1 組の準備（約 5 分）とアセットの取得（5 から 10 分、2 つの版で 640 MB）が初回に要る。例の MOD のビルドは、1 ターゲット 10 から 20 秒と置いた（未確認）。

| 項目 | 代表の 11 | 71 すべて |
| --- | --- | --- |
| 2 回目からの `publish`、MOD、`tck` | 8 から 19 分 | 50 分から 2 時間 |
| `tckNetwork` を足す分 | 5 から 7 分 | 30 から 50 分 |
| 初回だけの準備 | 45 分から 1 時間 20 分 | 5 から 9 時間 |
| ビルドのフォルダ | 1 から 3 GB | 6 から 21 GB |
| Gradle のキャッシュ | 2 から 5 GB | 15 から 31 GB |

順番に 1 つずつ動かしたときの値である。サーバーのポートは 25599 で、`-PtckPort` で変えられる。ポートと `--project-cache-dir` を分ければ、違うターゲットを同時に動かせる。

サーバーの起動は、`win_args.txt` があればそれを、無ければ `java -jar` を使う。`server.gradle.kts` が、できたファイルを見て決める。1.13.2 と 1.14.2 のための `JAVA_TOOL_OPTIONS=-Dfile.encoding=UTF-8` は、`targets.toml` の `rules.java-tool-options` に書き、71 を回すコマンドが、範囲に合うターゲットの Gradle を起動するときだけ付ける。ほかの Forge にも付けると、サーバーの既定の文字コードまで変わり、文字コードの誤りをテストで見つけられなくなる。CLI の `build` も同じ規則を使う。MOD の作者には設定させない。

### 71 を回すコマンド

`targets.toml` を読んで、`publish`、MOD のビルド、`tck`、`tckNetwork` をターゲットごとに起動する。失敗しても続け、最後に、ターゲットと手順の表（結果、秒数、ログの場所）を出す。1 つでも失敗なら、0 以外で終わる。

```bash
./gradlew :crossforge-tck-runner:run --args="--eula"
./gradlew :crossforge-tck-runner:run --args="--eula --targets forge-1.19.2,1.20+ --mod mymod --jobs 2 --port 25601"
```

| オプション | すること |
| --- | --- |
| `--eula` | Minecraft EULA への同意。無ければ何も動かさない。`-Peula=true` は、これを書いたときだけ付く |
| `--targets` | 名前か範囲を `,` で区切る。空白を含む範囲は `'neoforge 1.21+'` のように囲む。既定は全部 |
| `--mod` | 手元の `mods/<ID>`（[16 章](16-testing.md) の「`-Pmod` のしくみ」）もビルドし、`tck` と `tckNetwork` をその MOD でも動かす。何度でも書ける |
| `--soak` | `tckSoak` も動かす。`--mod` があればその MOD を、無ければ検査用の MOD（Showyard）を動かす |
| `--compat` | `tckCompat` も動かす。値は、API 1 の配布物を展開したフォルダ |
| `--jobs`、`--port` | 同時に動かすターゲットの数（既定 1）と、1 列目のポート（既定 25599）。2 列目からは 1 ずつ足す。使用中なら、始める前に止まる。25565 は、ふだんのサーバーとぶつかるので、空いていても断る |
| `--clean` | 失敗の無かったターゲットの `runtime/build/<ターゲット>` を、`verify/` のほかは消す。次は用意からやり直すので、ディスクが狭いときだけ使う |

- 置き場所は `tooling/crossforge-tck-runner`。範囲の読み取り（`Targets`）と単体テストをそのまま使え、CLI の配布物に入らないため。Gradle のタスクの並びで書くと、失敗のあとを続けることと、同時に動かす数の指定を、別に作ることになる。
- 手順の中身は `runtime/` と CLI のもので、このコマンドは起動して結果を集めるだけ。MOD は `crossforge build --target <ターゲット>` で、そのターゲットの分だけを作る。
- 前の手順が失敗したら、その結果を使う手順は「省いた」になる。`--mod` の MOD と `tckCompat` は、`crossforge.toml` に無いターゲットでも省く。example-mod と、検査用の MOD（`testkit/test-mods` の `showyard` と、それを前提にする `annex`）は全ターゲットで動くはずのものなので、`crossforge.toml` に無ければ失敗にする。
- 同じ MOD のフォルダは、共通コードのビルドを分け合うので、違うターゲットとは同時にビルドしない。
- `--compat` が使う API 1 版の MOD（`testkit/test-mods/carryover-v1`）は、1 回の起動で 1 回だけビルドし、ほかのターゲットはその結果を使う。API 1 の CLI はターゲットを絞れず、始めに全ターゲットの JAR を消す。ターゲットごとにビルドすると、2 列で動かしたときに、もう 1 列の `tckCompat` が JAR を見失うことがあった（2027-01-01 に 1 回）。
- LWJGL は、DLL を `%TEMP%` の下の、版の名前だけで分けたフォルダに取り出す。Forge 26.3 と 26.4 が使う DLL は、版の名前が同じ（`3.4.3+4`）で、中身が違う。同時に動かすと、片方が使っている DLL をもう片方が書き替えようとして、起動の途中で落ちた（2026-12-30 に 4 回）。`tckNetwork` のクライアントは、ターゲットごとのフォルダに取り出す。
- 2 列で、`forge-1.19.2`、`neoforge-1.21.1`、`forge-1.20.1`、`neoforge-26.2` を動かした（2026-12-25、ほかの作業で CPU が 100% の PC）。全体で 27 分、`tck` が 229 から 325 秒、`tckNetwork` が 163 から 227 秒で、1 つずつ動かしたときの実績の数倍かかった。`neoforge-26.2` の `tckNetwork` が 3 分の制限で止まったので、サーバーとクライアントの制限時間を、すべて 10 分に延ばした。延ばしたあとは、同じ条件で `forge-1.19.2`、`forge-1.20.1`、`neoforge-26.2` を動かし、時間切れは無かった（16 分 45 秒）。
- ログ、観測結果の JSON、サーバーとクライアントのログ、クライアントの画面の写真は、手順ごとに `runtime/build/<ターゲット>/verify/` に残る。不合格の手順では、`debug.log` も残る。

### 検査の結果

ランタイムの検査は、71 ターゲットのすべてで `tck` と `tckNetwork` に合格した（2026-12-31 から 2027-01-01。検査用の MOD は [Showyard](45-showyard.md)）。`tckSoak` は `forge-1.12.2`、`neoforge-1.21.1`、`neoforge-26.2` で合格した。

そのあと `v2.0.0-beta.1` のタグで、前の検査の出力をすべて消してから、もう一度 71 ターゲットを通した（2027-01-01）。426 の手順のすべてが、動かし直しなしで合格し、新しい不具合は出なかった。2 列で、8 時間かかった。この回では `tckSoak` は動かしていない。

`2.0.0` でも、前の検査の出力をすべて消してから 71 ターゲットを通した（2027-01-01 から 2027-01-02）。API 1 にもある 3 つのターゲットでは、`tckSoak` と `tckCompat` も動かした。438 の手順のすべてが合格し、新しい不具合は出なかった。`neoforge-1.21.1` は、検査中に窓が最小化されて写真が 1 ピクセルになったので、動かし直して撮り直した。

- **期待値の一部は、ターゲットで違う**（`expected/<ターゲット>/`）。
  - `living.json`: `neoforge-1.21` と `1.21.2` は、NeoForge の不具合のためにダメージの量が違う。`forge-1.12.2` は、ブロックの名前が違う。
  - `equipment.json`: サーバーが MOD の翻訳を持たない `neoforge-1.20.2`、`1.20.3`、`forge-1.20.6` から `1.21.4` で、強い敵の名前が違う（[43 章](43-equipment-enchantments-loot.md)）。
  - `gear.json`: `forge-1.14.2` で 1 行違う（[38 章](38-gear.md)）。
  - `mobs.json`: 生き物を使えない `forge-1.15` だけ別。
- **この回で見つかり、直したもの。** 動かし直したのは、直した所が効くターゲットだけ。
  - `forge-1.20.6` の `tckNetwork` が 3 回とも不合格。Minecraft 1.20.5 と 1.20.6 で、`CrossItemStack.damage` がクリエイティブモードの道具も傷めていた。`neoforge-1.20.5` と `1.20.6` は、この回では直したあとにだけ動かした。
  - `forge-1.21.3` と `1.21.5` で、草花の背景が黒かった（[41 章](41-plants-and-projectiles.md)）。`tck` と `tckNetwork` は合格していて、写真を比べて見つけた。直したあと、Forge 1.20.6 から 1.21.5 の 6 つを動かし直した。
  - `forge-1.13.2` の `tckNetwork` が 1 回だけ、一時停止の画面が開いたまま止まった。原因はわかっていない。そのまま動かし直すと合格した。このあと、手順が進まずに止まったときの画面を `stuck.png` に残すようにした。
- **2026-12-30 までの検査で、途中で不合格になり、直すか、そのまま動かし直して合格したもの。**
  - 検査の手順の誤り。`forge-1.14.3` と `forge-1.21.8`（窓を最小化していると、説明が出なかった）、`neoforge-1.21.8`（弾がクライアントに見えないうちに消えた）、`forge-1.15.1`（続けて当てる間が短かった）、`forge-1.16.3`（起動し直したあと、装備の力が付く前の敵を読んだ）。どれも直した。
  - 同時に動かしたクライアントどうしのぶつかり。直した（「71 を回すコマンド」）。
  - Minecraft かパソコンの側と見ているもの。接続の途中で止まったもの（7 節の「1.20.1 の実装」）、サーバーが起動の途中で止まったもの（7 節の「forge-1.17.1 から forge-1.20 の実装」）、クライアントが起動の途中で落ちたもの（「危険と未確認のもの」）。
- **2027-01-01 に、`forge-1.12.2` の `tckNetwork` が 1 回だけ不合格になった。** 検査の手順の誤りで、直した。画面の写真を撮って止まったクライアントが、遅れた tick をまとめて進め、飛ぶ生き物が止まりきる前（あと 1 tick、0.04 ブロック）に場所を測っていた。クライアントの手順は、tick の数のほかに、時間でも待つようにした。
- **`forge-1.16.3` と `1.16.4` は、どの検査でも、検査用のフォルダの ModLauncher を 8.1.3 に替えて動かした。** もとの版は、8u321 からの Java 8 では起動しない（7 節の「1.16.5 より前の Forge の実装」）。2.0.0 までの検査では手で替えた。いまは、`gradle/targets.toml` の `rules.tck-modlauncher` を見て、サーバーとクライアントの両方で自動で替える（2027-01-02）。
- **画面の写真は、英語の表示だけ。** 1 ターゲット 63 枚（生き物を使えない `forge-1.15` は 51 枚）を、同じ場面どうしで比べた。小さくして色の差を計算し、差の大きいものと、15 ほどの場面を目で見た。草花の黒い背景のほかに、直す所は見つかっていない。`v2.0.0-beta.1` の回では、`forge-1.12.2`、`forge-1.15`、`neoforge-26.4.1` の全部の場面を目で見て、草花の背景が直っていることも確かめた。
  - 窓の大きさは、回によって 1280 × 960 か 854 × 480 になる。違う大きさの写真は差を計算できないので、同じ大きさのほかのターゲットと比べる。
  - 見た目の誤りは、エラーにも警告にもならないことがある。描画を変えたら、写真も比べる。
  - 検査中に窓を最小化すると、検査は通っても写真が 1 ピクセルになる（`forge-1.21.11` と `neoforge-1.21.1` で起き、撮り直した）。
- 検査中に起きた停止と切断は、「危険と未確認のもの」に置く。機械のレシピの速さの測定は、[26 章](26-machines-api.md) の「危ない点」の 4 に置く。

## 6. 同じ Minecraft に 2 つのローダーがあるとき

- **別のターゲットにする。** `forge-1.21.1` と `neoforge-1.21.1` は、ID も JAR も別にする。1 つの JAR に両方を入れると、片方に無いクラスを読まないための仕組みと、二重のメタデータが要る。取り違えたときも、ファイル名とローダーのエラーで分かる方がよい。
- **ソースは `platform/minecraft` で共有する。** いまの NeoForge 1.21.1 の 14 ファイルのうち 9 は、NeoForge の型を `import` していない。Forge 1.19 では 13 のうち 8。
- **機能の差は Capability Matrix で表す。** 同じ 1.21.1 でも、Data Attachment は NeoForge で `native`、Forge で `emulated` になる。対応表と同じく、キーに `neoforge 1.20.3+` のようにローダーを書く。
- **エネルギーとインベントリのつなぎ先は、ローダーごとに違う。** Forge は 26.4.1 まで `IItemHandler` と `LazyOptional`、NeoForge は 1.20.3 から `BlockCapability`、26.3 から `ResourceHandler` と `EnergyHandler` だけになる。この違いは `platform/forge` と `platform/neoforge` の中に閉じ込め、共通部には出さない。

**1.20.1 だけは特別に扱う。** NeoForge 1.20.1 は、パッケージが `net.minecraftforge`、実行時の名前も `m_…`、ローダーの MOD ID も `forge` で、Forge 1.20.1 と同じである。`rules.platform` で `forge` のソースをそのまま使う。道具だけは、NeoForge の側に合わせて ModDevGradle の legacyforge にする。それでも、ターゲットと JAR は分ける。

- ローダーの版の範囲が違う（Forge は 47.4.x、NeoForge は 47.1.x）。
- `ctx.target()` が、実際のローダーの名前を返せる。
- 前提MODの JAR の中身は、ターゲットの名前と、`CreativeTabs` の呼び出し 1 つ（Forge 47.4 が `ResourceKey` に足した `equals` を指す）だけが違う。Forge 用の JAR を NeoForge 1.20.1 に入れて動かすことは試していないので、両方で `tck` を通した JAR をそれぞれに出す。

## 7. 着手の順番

1 つの段階が 1 つ以上のブランチになり、それぞれを `main` に入れられる。どの段階でも、いまの 4 ターゲットの `tck` が通っていることを条件にする。

| 段階 | すること | 終わりの条件（4 ターゲットの `tck` に加えて） |
| --- | --- | --- |
| 1（済み） | `gradle/targets.toml` を作り、生成器の `TargetProfile` と CLI をそこから組み立てる | ゴールデンが 1 文字も変わらない |
| 2（済み） | 対応表と Capability Matrix を範囲の書き方に移す | 4 ターゲットに書き出す `.tsv` と `.properties` が、移す前と同じ |
| 3（済み） | ランタイムを 1 つのビルドと `platform/` にまとめる。パッケージをそろえ、`backend` を分ける。コマンドを書いた文書も直す | `tckNetwork` と `tckCompat` も通る。ソースの重複が減っている |
| 4（済み） | 共通コードを下げる組、補助クラスを入れた前提MODの共通部、検査器の 3 つの検査。まだどのターゲットも使わない | 4 ターゲットの JAR が、段階 3 と同じバイト列。下げた組が、JDK 8 と 16 の単体テストに通る。同じ入力から同じバイト列ができる |
| 5（済み） | ForgeGradle 7 の `tools/forgegradle.gradle.kts` と、生成器の同じ規則。Forge 1.19 の 2 つを移す | 2 つとも `tck` と `tckNetwork` が通る。通ったら、Forge の分の LegacyForge の規則を消す |
| 6（済み） | `forge-1.12.2` | `tckNetwork` も通る。API 1 で保存したワールドを開ける |
| 7（済み） | `forge-1.16.5` | `tckNetwork` も通る |
| 8（済み） | `forge-1.21.1` | `minecraft/` のソースを `neoforge-1.21.1` と共有している |
| 9（済み） | `forge-1.20.1` と `neoforge-1.20.1` | 2 つで Java のソースが同じ |
| 10（済み） | 残りの代表（`neoforge-1.20.4`、`neoforge-1.21.11`、`forge-26.4.1`、`neoforge-26.4.1`） | 代表の 11 がそろう |
| 11（済み） | 71 を回すコマンドと、残りの 58 ターゲット。同じソースで済む組ごとに 1 つのブランチ | 足したターゲットの `tck` と `tckNetwork` が通る |

- 26 章の API は、段階 3 のあとならいつ始めてもよい。段階 10 より前に入れるものは、できている代表のすべてで動かす。大きな API が段階 11 より先に固まるほど、同じ変更を多くのターゲットで繰り返さずに済む。
- 2.0.0 は、段階 10 のあとで出す。段階 11 のターゲットは、2.0.x と 2.x で増やしてよい。ターゲットを足しても API は変わらない。
- 26 章は、公開 API を固定する前に 1.12.2、1.19.2、1.21.1、26.2 の 4 つで通すと決めている。段階 6 でエネルギーと機械のレシピのほかがそろい、残りも 2026-12-25 にそろった。

### ForgeGradle 7 で Forge を足すとき

段階 5 の実装と試作で分かったこと。設定は `runtime/tools/forgegradle.gradle.kts` にある。

- **名前の組は、1.14.2 から 1.16.1 だけに書く**（`targets.toml` の `rules.mappings`）。ほかは、ForgeGradle が Forge の版に合うもの（1.13.2 までは MCP、1.16.2 からは Mojang）を選ぶ。
- **名前の変換が要らない版がある。** 1.20.6 からは、実行時の名前も Mojang の名前である。`rules.reobf` が false のターゲットでは Renamer を使わず、`jar` の出力をそのまま配る。`tckNetwork` のクライアントの Minecraft も、名前の組を指定しない。
- **`tckNetwork` のクライアントは、実行時の名前（`srg`）のままの Minecraft で動かす。** 配るのと同じ JAR を `mods` フォルダから読み込める。このために Minecraft をもう 1 組用意するので、`tckNetwork` を動かすときだけ設定に入れている。
- **アセットの置き場所を必ず変える。** Slime Launcher は、アセットをふだんの Minecraft のフォルダ（Windows は `%APPDATA%\.minecraft`、ほかは `user.home` の下）に書く。環境変数 `APPDATA` と `user.home` を、Gradle のキャッシュの `caches/crossforge` に向けている。ランタイムのビルドも MOD のビルドも同じ場所なので、取得は版ごとに 1 回で済む。
- **アセットは先に取得する。** 1 つずつ取得するので遅い。クライアントの制限時間に入らないように、`runTckNetworkAssetsForForge` に分けた。主クラスには `io.netty.util.Version` を使う。すべての版のクライアントにあり、版の一覧を表示して終わる。`org.lwjgl.Version` は LWJGL 3 にしか無く、1.12.2 では使えない。
- **依存ごとの設定は Kotlin のラムダで渡せない。** ForgeGradle 7.0.42 は `ClassCastException` で止まる。`groovy.lang.Closure` を渡し、その `owner` を `MinecraftDependency` として使う。
- **オフライン。** Minecraft の版の一覧が 1 時間より古いと、ForgeGradle は取り直そうとし、`--offline` でも、ネットワークが無くても止まる。`--offline` のときは Mavenizer に `--cache-only` を渡して避けている。`--offline` を付けずにネットワークが無い場合は避けられない。
- **サーバーの起動。** 1.16.5 以前は `win_args.txt` が無く、`java -jar forge-<版>.jar nogui` で起動する。引数のファイルの無い版は、そちらで起動する。1.21.1 の `win_args.txt` には主クラスが無く、`-jar forge-<版>-shim.jar` と書いてある。`server.gradle.kts` は 3 つの形を扱う。1.20.2 は主クラスを書いた形、1.20.4 からは `-jar` の形。1.20.3（49.0.2）は、インストーラーが引数のファイルを作らず、`forge-<版>-shim.jar` を `java -jar` で起動する。
- **クライアントの引数。** 1.16.5 は、認証サーバーに断られると `--server` を無視するので、`minecraft.api.{auth,account,session,services}.host` の 4 つを `http://127.0.0.1:9` に向ける。1.20 からは `--quickPlayMultiplayer 127.0.0.1:25599` を使う。どの版も知らない引数を無視するので、`--server` と両方をいつも渡す。26.4 のサーバーには `white-list=false` が要る。
- **1.12.2 のクライアント** は、ログに `LoaderException: IllegalArgumentException` を出すが、動作に影響は無い。

### forge-1.12.2 の実装

ソースは `runtime/platform/forge/1.12.2` だけにある。API 1 のランタイムを元にした。変えたところと、設計で決めていなかったこと。1.12.2（Forge 14.23.5.2860）のソースで確かめた。

| 項目 | 扱い |
| --- | --- |
| 名前 | ForgeGradle が選ぶ組（`snapshot_20171003-1.12`）は、API 1 の `stable_39` より古い。`getTranslationKey` は `getUnlocalizedName`、`getNamespace` は `getResourceDomain` のように違う |
| 登録 | 中身は `FMLPreInitializationEvent` で作り、`RegistryEvent.Register` で登録する。登録の間だけ、いまの MOD をその MOD に替える |
| 道具 | バニラのつるはしは石と金属、斧は木の材質を、指定に関係なく速く掘る。道具の指定が材質の見本と違うブロックには、同じ性質の別の材質を渡す（音符ブロックの音色だけがハープになる）。クワは何も掘れないので、`HOE` のブロックがあるときだけ、道具の種類と速さを足す |
| ブロックエンティティ | 登録名は 1 つだけなので、どの定義かは NBT の `type` で探す。`shouldRefresh` は、ブロックが替わったときだけ true にする |
| `/setblock`、`/fill`、`/clone`、ストラクチャー | 替える前に `IInventory#clear` を呼び、中身を消してから替える。`clear` のために、枠の数が 0 の `IInventory` にした。枠が 0 なので、ホッパーは `IItemHandler` を使う |
| 読み込まれていないチャンク | `ChunkEvent.Unload` で外す。チャンクは、Forge の設定（`dormantChunkCacheSize`）で残しておけるが、そのときも `TileEntity` は NBT から作り直される |
| 画面 | `openGui` と `IGuiHandler` で開く。運べるのは番号と座標だけなので、番号には、接続のときに両側でそろうブロックの番号を使う。クリックの戻り値が両側で同じだと、バニラは変わった枠を送らない。クライアントは枠の決まりを知らないので、`slotClick` で画面全体の中身を表す値を返し、食い違えばすべて送り直させる。閉じたときにカーソルに持っていたものは、バニラのように落とさず、現代版と同じく持ち物に戻す。離れたり壊れたりしたあとのクリックと、無い枠の番号は、バニラが止めないので `slotClick` で止める。観戦モードで `IInventory` を右クリックすると、バニラが空のチェストとして開くので、すぐに閉じる。オフハンドと入れ替えるキーは、この版の画面には無い |
| 画面が閉じたことの通知 | `Container#onContainerClosed` で `ScreenSession.closed` を呼ぶ。閉じる、切断、生き返る、ディメンションの移動、別の `openGui` は、すべてここを通る。`displayGui`（作業台など）と村人の取り引きは、前の画面を閉じずに `openContainer` を替えるので、tick の終わりに、まだ開いているかを調べて補う。死んで生き返るまでの間も、閉じたとみなす |
| エネルギー | `CapabilityEnergy.ENERGY` を、アイテムと同じく `hasCapability` と `getCapability` で渡す。口が無効になったことは、アイテムと同じく隣の変化で知らせる |
| 液体 | `CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY` を同じ形で渡す。空は `null`。液体の名前に名前空間が無いので、`water`、`lava` と、独自の液体の `<MOD ID>.<名前>` だけを ID に写し、ほかの MOD の液体は受け渡せないものにする。MOD は水の実体を差し替えられるので、実体ではなく名前で比べる。`IFluidTankProperties.canDrain` は、空の間は true と答える。共通部の口には、中身と関係なく取り出せる面かを聞く方法が無いため。実際の出し入れは、そのたびに面の扱いで決まる |
| 手のバケツ | バニラの大釜と同じ。持ちきれなければ落とし、クリエイティブモードでは何も変えない（1.17 からは、クリエイティブモードでも、持っていなければ 1 個もらう）。バニラの 3 つのバケツだけを扱うので、`UniversalBucket` は関係しない |
| 壊したときに残す中身 | `getDrops` で写す。プレイヤーが壊したときは、ブロックエンティティが消えたあとに `getDrops` が呼ばれるので、`harvestBlock` が受け取ったものを、その間だけ覚えておく。戻すのは `onBlockPlacedBy` |
| 見本の枠のアイテム | メタデータ値で種類を分けるアイテムがあるので、番号の下の 16 ビットに `Item.getIdFromItem`（最大 31999）、上の 15 ビットにメタデータ値を入れる |
| 画面の文字 | クライアントの `I18n.format` は `String.format` を使い、訳の中の「50% full」などで「Format error」と出る。現代版と同じ `%s` だけの書式を読む `TextComponentTranslation` を使い、書式の誤った訳は、訳のまま出す |
| 機械のレシピ | `FMLLoadCompleteEvent` で、全 MOD の JAR の `data/` を `CraftingHelper.findFiles` で読む。鉱石辞書への登録は postInit までに行われるので、それより早いと、ほかの MOD の素材が漏れる。ここで投げた例外は起動を止め、クライアントではエラーの画面に出る（`preInit` と同じ） |
| クラフトで傷む道具 | `Item` の `hasContainerItem` と `getContainerItem`。2 つを合わせる修理は `setNoRepair` で止める |
| ブロックを壊す | 道具が足りるかは、`ForgeHooks.canHarvestBlock` からプレイヤーを除いた判定で決める |
| 光線 | `TileEntitySpecialRenderer` はクラスごとに 1 つで、ブロックエンティティのクラスも 1 つなので、すべての種類で呼ばれ、光線が無ければすぐ戻る。光線を出す種類が 1 つも無ければ登録しない。描き方はバニラの雷（`RenderLightningBolt`）と同じで、照明の画像も外す |
| 総称 | 鉱石辞書の名前は大文字を含むので、`ore:` の名前と、大文字と小文字を区別せずに比べる。種類をまとめた登録（メタデータ値が 32767。`plankWood` など）は、クリエイティブの一覧にある種類の ID に開く |
| プレイヤーのデータ | Forge の永続データの `crossforge2:attachments` に置く。API 1 の `forge-1.12.2` に Data Attachment は無いので、引き継ぐ形も無い |
| API 1 と並べたとき | MOD の資源は、全 JAR をまとめた 1 つの場所から探される。同じパスの資源を 2 つの前提MODが持つと取り違えるので、Capability の表のフォルダを API 1 と分けた（[24 章](24-api-2.md)） |
| 適合性テスト | `setblock` と `data merge block` を 1.12.2 の書き方に直し、`item replace` は枠に直接入れる。石レンガとネザーレンガは、平坦化の前の名前と状態に直す。当たり判定は箱のまま返るので、並べて 1 つになる箱をまとめてから比べる。離れたチャンクは `ForgeChunkManager` で読み込む。一度読み込んだチャンクは、外すように言うまで残る。書いている途中のチャンクを読むと、バニラは無いものとして作り直し、中身が消えるので、書き終わるのを待ってから読む。MOD の登録の一覧（`registered`）は、この版に無いレジストリとタグの代わりに、同じ役目のもの（道具の指定、ブロックエンティティの `type`、画面の表）を現代版の名前で並べる。`tckSoak` は、tick の終わりに続けて `MinecraftServer#tick` を呼んで進める。検査する MOD への依存は `mcmod.info` に書く。平らなワールドの初期位置は、種から毎回違う場所（1,000 ブロック以上離れることもある）に決まり、そのまわりのチャンクだけがはじめから読み込まれていて、外れない。まわり 16 ブロックが読み込まれていない場所では、明るさも変わらない。そこで、ゲームが初期位置を決めるとき（`WorldEvent.CreateSpawnPosition`）に、どの検査でも原点にする。画面の上のマウスは、LWJGL 2 がウィンドウの知らせを受け取る関数に、位置とボタンを渡して動かす（Windows だけ）。爆発は 4 分の 1 しか落とさないので、必ず落とすように `HarvestDropsEvent` で変える |

`forge-1.13.2` とは 1 つも共有していない。平坦化、`mods.toml`、`SimpleChannel`、`TileEntityType` で、登録、状態、通信がすべて変わる。1.13.2 は、1.16.5 の側から範囲を広げた。

### forge-1.16.5 の実装

1.16.5 には NeoForge が無く、`minecraft/` に分けても共有する相手がいないので、ソースは `runtime/platform/forge/` だけにある。はじめは `1.16.5` の 1 つのフォルダに置き、古い版を足すときに範囲で分けた（次の節）。

Forge 1.19 と仕組みが違うところ。1.16.5（Forge 36.2.42）のソースで確かめ、`tck` で動かした。

| 項目 | 1.16.5 での扱い |
| --- | --- |
| 登録 | `RegistryEvent.Register`。ブロックが最初、アイテムが次で、ほかはそのあとに来る。別の MOD の名前で登録すると警告が出るので、登録する間だけ、いまの MOD をその MOD に替える |
| 道具と等級 | `mineable/*` と `needs_*_tool` のタグが無い。`harvestTool` と `harvestLevel` で表す。つるはしと斧は、材質（`Material`）が石、金属、木なら指定に関係なく速く掘れるので、ほかの道具を指定したブロックには、同じ性質の別の材質を渡す。このときだけ、音符ブロックの音色がハープになる |
| ドロップ | 前提MODがデータパックを足すイベント（`AddPackFindersEvent`）が無い。サーバーにそのブロックの loot table が無いときだけ、ブロックが同じ内容（自分自身を 1 個、爆発で減る）を使う。データパックや MOD の表があれば、そちらが勝つ。この既定の表では `LootTableLoadEvent` は起きない |
| ブロックエンティティ | 引数の無いコンストラクタで作られる。tick は `ITickableTileEntity` を実装したクラスに毎回来るので、要らないものは 1 回だけ処理して、あとは何もしない。チャンクが外れるときは `setRemoved` ではなく `onChunkUnloaded` が呼ばれる |
| 画面 | 開き方と登録は、`ContainerType` とバニラの `openMenu` で、1.19 と同じ形。描画は `MatrixStack` を受ける `render` |
| 画面の操作 | サーバーは、画面を開いたままでよいかも、枠の番号の範囲も調べずに `Container.clicked` を呼ぶ。ここで両方を調べる |
| 画面の同期 | クリックの返り値がクライアントの予想と同じなら、サーバーは変わった枠を送らない（`ignoreSlotUpdateHack`）。クライアントは枠の決まりを知らないので、予想の中身が違うことがある。操作が終わるたびに中身をすべて送る |
| カーソルのアイテム | メニューではなく `PlayerInventory` が持つ。閉じるとバニラは地面に落とすので、1.17 からと同じく持ち物に戻す。見本の枠も、ここから読む |
| 専用サーバーに無いメソッド | `Block.getName` はクライアントにしか無い。画面の題名は `getDescriptionId` の翻訳キーから作る |
| 起動エラー | 1.19 と同じ形で、読み込みのエラーとして Forge に渡る。専用サーバーでは、ログとクラッシュレポートに番号と対処が出ることを確かめた。クライアントの画面は見ていない |
| エネルギー | `CapabilityEnergy.ENERGY`。口の作り方と無効にする時期は、アイテムの口と同じ |
| 液体 | `CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY`。口の作り方と無効にする時期は、アイテムの口と同じ。手のバケツの入れ替えは `DrinkHelper.createFilledResult` で、1.17 からの `ItemUtils` と同じ処理。独自の液体は `StoredFluid` を `RegistryEvent.Register<Fluid>` で登録する。色と画像は `FluidAttributes` に書く |
| 中身の残るアイテム | `getDrops` で写す。このとき、ブロックはもう無い。`TileEntity` の `getBlockState` は、覚えていなければ空気を返すので、アイテムはブロックの側から渡す |
| クラフトで傷む道具 | `Item` の `hasContainerItem`、`getContainerItem`、`isRepairable` を上書きする |
| ブロックを壊す | 1.17 からと同じ。道具が足りるか（`requiresCorrectToolForDrops`）を、先に調べてから `Block.getDrops` を呼ぶ |
| 光線 | `ClientRegistry.bindTileEntityRenderer` で、光線を出す種類にだけ登録する。描く先は `RenderType.lightning()` |
| 採掘の道具 | タグではなく `getHarvestTool` にある。適合性テストは、1.17 からのタグの名前に直して並べる |
| 機械のレシピ | `ReloadListener` で集め、タグが替わったあとの `TagsUpdatedEvent` で渡す（[26 章](26-machines-api.md) の 6 節） |
| 対応表 | 違うのは 5 つ。`cf:dirt_path` は `minecraft:grass_path`、`cf:glass_blocks/cheap` は `forge:glass`。`cf:copper_ingot` と `cf:cobblestones/normal` は無い。`cf:ingots/copper` は、1.12.2 と同じく、ほかの MOD がタグに足したときだけ使える |
| 適合性テスト | `item replace` は 1.17 からなので、`TckWorld` の `putItem` を `replaceitem` で実現する。平らなワールドの地面は -60 ではなく 4（`TckWorld.ground`）。取り除いた実体は次の tick まで残るので、落とし物を数えるときに飛ばす。平らなワールドの初期位置は毎回違うので、`tckNetwork` では原点に決める |

### 1.16.5 より前の Forge の実装

`forge-1.13.2`、`forge-1.14.2` から `forge-1.14.4`、`forge-1.15` から `forge-1.15.2`、`forge-1.16.1` から `forge-1.16.4` の 11 個。`forge/1.16.5` のソースを、コンパイルが止まったファイルだけ範囲のフォルダに分けた。公開 API、SPI、共通ランタイム、検査の期待値は変えていない。

**名前の組は 3 つに分かれる。** 名前に触れるファイルは、この境目をまたげない。Forge の型だけに触れるファイル（`PlatformEnergyHandler`、`Locations` など）は、またいで `1.13.2-1.16.5` に置ける。

| 範囲 | クラスの名前 | メンバーの名前 |
| --- | --- | --- |
| 1.13.2 | 1.12.2 と同じ古い名前（`EntityPlayer`、`NBTTagCompound`） | MCP。ForgeGradle の既定の `snapshot-20180921-1.13` |
| 1.14.2 から 1.16.1 | 1.14 の名前（`PlayerEntity`、`CompoundNBT`） | MCP。`rules.mappings` の `snapshot-20200514-1.16` |
| 1.16.2 から 1.16.5 | 同じ | Mojang の名前。ForgeGradle の既定 |

- 1.16.1 の既定も Mojang の名前だが、Forge のソースがコンパイルできない（`Widget` の `getHeight()` が 2 つになるなど）。
- 実行時の名前（`func_…`）の番号は、版をまたいで同じである。そのため、1 つの MCP の対応表を 1.14.2 から 1.16.1 のすべてに使える。版ごとの既定を使うと、同じメソッドの名前が版で変わる。
- どの組でも、対応表に名前の無いものは `func_…` のまま書く。
- `tckNetwork` のクライアントは、実行時の名前の Forge で動かす。1.14.3 までは、その名前のソースがコンパイルできない（`GuiModList` の `import static` が読み替えられない）。コンパイル用の Forge の JAR を、Renamer で実行時の名前に変換して使う（`rules.rename-client`）。

仕組みが違うところ。

| 項目 | 版 | 扱い |
| --- | --- | --- |
| データパックを足す | 1.15.2 まで | `FMLServerAboutToStartEvent` が、最初の読み込みの前に起きる。1.16.1 からは後なので、読み込みに割り込む |
| 機械のレシピ | 1.15.2 まで | 読み直しの処理に直接足す（`addReloadListener`）。タグは、先に登録されたバニラの処理が反映を終えている。ここで投げた例外はログに出るだけなので、覚えておき、`FMLServerStartingEvent` で投げ直してサーバーを止める |
| 鉱石 | 1.16.2 | `BiomeLoadingEvent` が無く、バイオームは変えられない形になっているので、地物を足せない。でき上がったチャンクが初めて読み込まれるとき（`ChunkEvent.Load`）に書く。保存されていた完成済みのチャンクは、先に届く `ChunkDataEvent.Load` が同じ `Chunk` を渡すので、見分けて除く（作りかけのものは `ChunkPrimer` なので除かない）。イベントの中でワールドを通すと、このチャンクの完成を待って止まるので、チャンクの区画に直接書き、変更ありの印を付ける。リフレクションは使わない。ネザー、エンド、デバッグ用のワールド、地物を置かない設定の超平坦には、ほかの版と同じように書かない。地物より後に書くので、構造物に使われた石も鉱石になりうる（ほかの版との違い） |
| MOD の中のファイル | 1.16.1 まで | クラスの読み込み器（ModLauncher 6.1.1 まで）が `getResources` に答えず、`ServiceLoader` では backend が見つからない。見つからないときは `getResource` で探す（共通部の `Services`）。このときだけ、前提MODを 2 つ入れた誤りは見つけられない |
| 道具が要るか | 1.15.2 まで | 材質が決める。指定と違うブロックには、同じ性質の別の材質を渡す |
| ブロックの使用 | 1.14.4 まで | 返り値が真偽値なので、`CONSUME` は `SUCCESS` と、`FAIL` は `PASS` と同じになる（`item.use.consume` は `limited`） |
| 液体 | 1.14.3 まで | `FluidStack` が種類を持てない（コンストラクタが種類を `null` にする）。前提MODの Capability（`SharedTanks`）で、CrossForge の MOD どうしだけをつなぐ（`transfer.fluid` は `limited`） |
| チャンクが読み込まれているか | 1.14.3 まで | 1.14.2 と 1.14.3 には `getChunkNow` が無い。`chunkExists` は、読み込みの途中でも真になる |
| ブロックのドロップ | 1.13.2 | ブロックのルートテーブルがまだ無い。ブロックは、もともと自分のアイテムを落とす。中身を写すのは `getDrops` で、壊れたブロックエンティティは `harvestBlock` から受け取る |
| 画面 | 1.13.2 | `ContainerType` が無い。`NetworkHooks.openGui` で開き、画面の種類と題名をデータとして送る。クライアントは `ExtensionPoint.GUIFACTORY` で作る |
| 中身を消してから替えるコマンド | 1.13.2 | `/setblock` などは `IInventory` だけを空にする。ブロックエンティティは、枠が 0 個の `IInventory` にもなる（1.12.2 と同じ） |
| 道具の種類 | 1.16.1 まで | `Block.Properties` に指定があるのは 1.14.3 からなので、`getHarvestTool` と `getHarvestLevel` で答える |
| 強制読み込みのチャンクの生き物 | 1.14.2 | `forceload` などで読み込んだだけのチャンクでは、ブロックは動くが、生き物とアイテムは動かない（段が 32。1.14.3 から 31）。近くにプレイヤーが居れば動く。前提MODは変えず、適合性テストだけが、読み込ませるときに 31 の段にする |
| 起動の引数での接続 | 1.14.2 と 1.14.3 | `--server` を付けると、モデルを読み込む前につながり、ワールドを描くときに落ちる（MC-145102。Forge が 1.14.4 で直した）。適合性テストだけ、`rules.connect-at-launch` を偽にして、検査用の MOD が読み込みのあとにつなぐ（`TckConnect`） |
| 総称 | 1.14.3 まで | Forge のタグが少なく、`cf:strings` など 23 個が `unsupported` |

第 3 段の API（形、つながり、生き物とプレイヤー、ワールドのデータ、液体と骨粉、`showDust`）は、`forge/1.16.5` のものを次の境目で分けた（2026-12-26）。境目は、各版の Forge の JAR に対するコンパイルと、Minecraft のソースで確かめた。1.16.2 から 1.16.5 は同じソースで動く。1.14.2 から 1.16.1 は、違うところだけを `WorldHooks`、`Sight`、`LoaderHooks`、`UsableBlock` に出した。1.13.2 は 1 つのフォルダに書いた。

| 項目 | 版 | 扱い |
| --- | --- | --- |
| 光と隣の面をさえぎらない形 | 1.14.4 まで | `Block.Properties` の `notSolid` は 1.15 からなので、`isSolid` で答える。1.13.2 では、`isFullCube` と `getBlockFaceShape` も答える |
| 向きと位置のクラス | 1.15.2 まで | `Vec3d`。1.16.1 からは別のパッケージの `Vector3d`。使うのは `Sight` だけ |
| 視線が何にも当たらない | 1.13.2 | `rayTraceBlocks` が `null` を返す |
| 立った体の箱 | 1.13.2 | 姿勢ごとの大きさが無いので、1.12.2 と同じく幅 0.6、高さ 1.8 と書く。1.14.2 から 1.16.1 は `getSize(Pose.STANDING)` から箱を作る |
| 体が当たるか、置けるか | 1.14.4 と 1.15 の間 | メソッドの名前が違う（`WorldHooks`）。1.13.2 の `isCollisionBoxesEmpty` と `checkNoEntityCollision` も、同じことを調べる |
| 骨粉 | 1.14.4 まで | `IGrowable` が `World` を受け取る。1.15 からは `ServerWorld` |
| 蒸発するワールド | 1.15.2 まで | `Dimension.doesWaterVaporize`。1.16.1 からは `DimensionType` |
| ワールドのデータ | 1.13.2 | `WorldSavedDataStorage` に次元を渡す。無ければ `null` が返り、読み込みに失敗すると、記録されていないものが返る。どちらも登録し直す。1.14.2 からは、`DimensionSavedDataManager` の `getOrCreate` |
| クライアントに送る値 | 1.16.1 まで | `notifyBlockUpdate` で、変わったブロックとして記録する。同じ tick に何度呼んでも、ゲームが送るのは 1 回。`handleUpdateTag` がブロックの状態を受け取るのは 1.16.1 から |

第 4 段の API も、同じように `forge/1.16.5` のものを分けた（2026-12-26）。1.16.2 から 1.16.5 は同じソースで動く。

| 項目 | 版 | 扱い |
| --- | --- | --- |
| 独自の液体 | 1.14.3 まで | 登録しない（`registry.fluid` は `limited`）。ID と量だけを `SharedTanks` で運ぶ |
| 独自の液体 | 1.14.4 から 1.16.1 | `EmptyFluid` を継承し、`isEmpty`、`isSource`、量だけを変える。1.14.4 の `Fluid` には、クライアントだけの抽象メソッドがあり、直接継承すると書き分けが増えるため。液体の状態は、1.15.2 まで `IFluidState`、1.16.1 から `FluidState` |
| クラフトで傷む道具の修理 | 1.16.1 まで | `isDamageable()` で止める（[26 章](26-machines-api.md)の「クラフトとかまどのレシピ」） |
| プレイヤーの tick | 1.14.3 まで | `TickEvent` のパッケージが違う |
| 昼と夜があるか、道具が足りるか | 1.15.2 まで | `Dimension.isSurfaceWorld` と、材質の `isToolNotRequired`。1.16.1 からは `DimensionType` と `BlockState` に移った |
| 光線 | 1.14.4 まで | 1.12.2 と同じく `Tessellator` で描く。登録がブロックエンティティのクラスごとなので、光線を出す種類かを描画の側で見分ける |
| 光線の登録 | 1.15 | `bindTileEntityRenderer` に、描画そのものを渡す。1.15.1 からは、描画を作る関数を渡す |
| 読み直しの処理 | 1.14.2 | `ReloadListener` がクライアントにしか無いので、`IFutureReloadListener` を直接実装する |

サーバーで動くコードが、クライアントにしか無いクラスやメソッドを呼んでいないかは、コンパイルでは分からない。1.13.2 から 1.16.5 のそれぞれで、Forge の JAR の `@OnlyIn` と、前提MODのバイトコードの参照を突き合わせた。`ReloadListener` は、これで見つかった。

**新しい Java 8 では起動しない版がある。** ModLauncher 8.0.6 と 8.0.9 の `SecureJarHandler` は、JDK の内部のコンストラクタ（`ManifestEntryVerifier(Manifest)`）を呼ぶ。8u321 からの Java 8 では引数が 1 つ増えていて、`NoSuchMethodError` で止まる（[ModLauncher の報告](https://github.com/McModLauncher/modlauncher/issues/91)）。CrossForge のコードに届く前の、Forge 自身の不具合で、前提MODでは直せない。8u503 で、MOD が 1 つも無いサーバーでも起動しないことを確かめた。8u302 では、何も替えない 1.16.3 と 1.16.4 で `tck` と `tckNetwork` に合格した（2027-01-02）。公式のランチャーが入れる Java 8 は、Windows が 8u51、macOS が 8u74、Linux が 8u202 で、どれも当たらない（配布の一覧で確かめた。その Java では動かしていない）。1.16.3 と 1.16.4 の適合性テストは、検査用のゲームの ModLauncher だけを 8.1.3（1.16.5 のもの）に替えて動かす。

| Forge | ModLauncher | `SecureJarHandler` | Java 8u503 のサーバー |
| --- | --- | --- | --- |
| 1.13.2 | 2.1.5 | 無い | 起動する |
| 1.14.3 | 3.0.2 | 無い | 起動する |
| 1.14.4 | 4.1.0 | 無い | 起動する |
| 1.15.2 | 5.1.2 | 無い | 起動する |
| 1.16.1 | 6.1.1 | 無い | 起動する |
| 1.16.2 | 7.0.1 | 無い | 起動する |
| 1.16.3 | 8.0.6 | ある | 起動しない |
| 1.16.4 | 8.0.9 | ある | 起動しない |
| 1.16.5 | 8.1.3 | ある。直っている | 起動する |

**まれにログインに失敗する。** Forge の `FMLHandshakeHandler` は、返事を待つ番号の一覧（`sentMessages`）を、守りの無い `ArrayList` で持つ。サーバーのスレッドが `tickServer` で足し、通信のスレッドが `handleIndexedMessage` で `removeIf` する。重なると `ConcurrentModificationException` で接続が切れる。Forge 自身の不具合で、CrossForge のコードは通らないので、前提MODでは直さない。

- 検査で 1 回だけ起きた（1.16.3 の `tckNetwork`、PC が混んでいたとき）。スタックトレースは残らなかった。サーバーの `debug.log` では、1 番から 8 番までの返事には受け取りの記録が続き、9 番だけ、一覧から除く前の記録で終わっていた。同じ時刻に、サーバーのスレッドが 13 番を送っていた。
- 配布 JAR で同じ作りと確かめた版は、1.13.2、1.14.4、1.15.2、1.16.2、1.16.3、1.16.4、1.16.5、1.18.2、1.19、1.19.2、1.19.3、1.19.4、1.20.1（1.18.2 からは `HandshakeHandler`）。ほかの版は見ていない。
- 一覧は接続ごとに作られるので、つなぎ直せば最初からやり直しになる。

**1.15 と 1.15.1 は、`--server` を付けて起動すると落ちる。** 読み込み画面と接続画面が互いを描き続け、`StackOverflowError` になる。1.15.1 で起き、1.15 はソースが同じ形と確かめた。ゲーム自身の不具合で、Forge は 1.15.2 の `ResourceLoadProgressGui` で直した。画面からサーバーを選ぶときは通らない処理なので、前提MODでは直さず、検査用の MOD だけで避ける（`TckDirectConnect`）。

### forge-1.17.1 から forge-1.20 の実装

`forge-1.17.1`、`forge-1.18`、`forge-1.18.1`、`forge-1.18.2`、`forge-1.19`、`forge-1.19.1`、`forge-1.19.3`、`forge-1.20` を足した。境目は、ForgeGradle が作る 8 つの版のソースと、公式の対応表で確かめた。

| 変わるもの | 境目 | ソース |
| --- | --- | --- |
| 登録。`RegisterEvent` は 1.19 から。それまでは `RegistryEvent.Register` で、1.16.5 と同じく、名前を付ける間だけ持ち主の MOD に替える | 1.19 | `forge/1.17.1-1.18.2` と `forge/1.19+` の `Registration` |
| 通信のパッケージ。1.17.1 だけ `fmllegacy` | 1.18 | `forge/1.17.1` と `forge/1.18-1.20.1` の `PlatformNetwork` |
| 保存。1.17.1 は `save(CompoundTag)` が全体を返す。1.18 から `saveAdditional` | 1.18 | `minecraft/1.17.1` と `minecraft/1.18-1.20.4` の `SavedBlockEntity` |
| タグ。`TagKey` と `Holder` は 1.18.2 から | 1.18.2 | `minecraft/1.17.1-1.18.1` と `minecraft/1.18.2-1.19.2` の `ItemTags` |
| レシピを渡す時期。`TagsUpdatedEvent.UpdateCause` は 1.18.2 から。それまでは、`AddReloadListenerEvent` で受け取ったデータパックのタグと同じ実体かで見分ける（1.16.5 と同じ） | 1.18.2 | `forge/1.17.1-1.18.1` と `forge/1.18.2-1.21.5` の `RecipeCheck` |
| 鉱石。バイオームの変更の JSON は 1.19 から。それまでは `BiomeLoadingEvent` で足す。足すものの型が 3 通りある | 1.18、1.18.2、1.19 | `forge/1.17.1`、`forge/1.18-1.18.1`、`forge/1.18.2` の `OreBiomes` |
| データパック。`getResources` と `listResources` の条件は、1.18.2 まではファイル名だけを受け取る | 1.19 | `minecraft/1.17.1-1.18.2` の `BlockDataPack` と `RecipeReader` |
| 文字。`Component.translatable` は 1.19 から | 1.19 | `Texts`。適合性テストは `TckTexts` |
| ブロックエンティティの値をクライアントに送る形。1.17.1 は、番号の付いた内容を自分で受け取って読む。1.18 からは `load` に届く | 1.18 | `minecraft/1.17.1` の `SavedBlockEntity` と `minecraft/1.18+` の `SyncedBlockEntity` |
| アイテム欄の上に出る文字の送り方。1.18.2 までは会話と同じ内容、1.19 は種類の番号、1.19.1 からは真偽値。呼び出しは同じなので、分かれるのは適合性テストだけ | 1.19、1.19.1 | `minecraft/1.17.1-1.18.2`、`minecraft/1.19`、`minecraft/1.19.1+` の `TckOverlay` |
| 画面のクリック。サーバーが、開いたままでよいかを調べるのは 1.19.1 から、枠の番号の範囲を調べるのは 1.18.2 から。それまでは前提MODが調べる | 1.19.1 | `minecraft/1.17.1-1.19` と `minecraft/1.19.1+` の `CheckedMenu` |
| 口の種類。`ForgeCapabilities` は 1.19.2 から | 1.19.2 | `forge/1.17.1-1.19.1` と `forge/1.19.2+` の `Ports` |

- SLF4J は 1.18 からなので、`PlatformBackend` と `RecipeFiles` のログは Log4j で書く。
- 2 つの数字だけの版（1.18、1.19、1.20）では、`mods.toml` の Minecraft の範囲を `[1.18,1.18.1)` にする。これまでの作り方では `[1.18,1.19)` になり、1.18.1 と 1.18.2 でも起動しようとした。
- **Forge の足りないタグは、前提MODが足す（`forge/1.17.1-1.18` の `data/forge/tags`）。** Forge 1.17.1（37.1.1）と 1.18（38.0.17）は、1.17 で増えたアイテムを、まだ共通のタグに入れていない。そのままだと、MOD のレシピが原石や深層岩の鉱石や銅を受け取らない。1.18.1（39.1.2）と同じ中身を、`"replace": false` で足す。
  - 足すもの: `raw_materials/` の銅と金と鉄、`ingots/copper`、`ores/` の石炭、銅、ダイヤモンド、エメラルド、鉄、ラピスラズリ、レッドストーン（バニラの `minecraft:iron_ores` などを指す。金は初めから指している）、`cobblestone/normal`。アイテムとブロックの両方にあるものは、両方に置く。
  - 足さないもの: 親のタグ（`forge:ores`、`forge:ingots`、`forge:raw_materials`）、アメジスト、銅と原石のブロック、地面や密度で分けた鉱石のタグ。対応表に行が無い。
  - 対応表に残る違いは、`cf:glass_blocks/cheap` が `forge:glass` を指すことだけ。1.18.1 からは `forge:glass/silica`。
- 1.17.1 のワールドの底は 0 なので、適合性テストの平らなワールドの地面は -60 ではなく 4（`TckWorld.ground`）。
- ForgeGradle 7 では、1.18.2 までの LWJGL がコンパイルの依存に入らない。適合性テストのマウスの操作は、リフレクションで呼ぶ。
- 1.18.2 までの Forge の起動役（bootstraplauncher 0.1.17 と 1.0.0）は、モジュールの外に何も公開していない。ForgeGradle の Slime Launcher から主クラスを呼べず、開発環境のゲームが起動しないので、`--add-exports` を付ける（`rules.export-launcher`）。MOD 作者のビルドにも同じものを書き出す。
- 1.17.1 の FML は、`MOD_CLASSES` に渡した空のフォルダを壊れた MOD と数え、警告の画面で止まる（1.18.2 は数えない）。`tckNetwork` のクライアントでは、Forge の設定の `showLoadWarnings` を切る。
- 1.19 の Forge は、ゲーム内テストが有効なときだけ、コマンドの引数の種類を足す。ForgeGradle の開発環境では有効なので、本物のサーバーと番号がずれて、つないだ直後に切れる（1.19.1 で直った）。`tckNetwork` のクライアントでは切る。
- 1.16.1 から 1.18.2 の専用サーバーは、まれに、起動のときの読み込みが `Reloading ResourceManager` のまま終わらない。バニラの `SimpleReloadInstance` が、終わった受け手を普通の `HashSet` から取り除くのに、この範囲のサーバーは最初の読み込みで、その処理を複数のスレッドから同時に呼ぶ。取り除いた数が 1 つ失われると、全部が終わったと分からなくなる。
  - 1.18.1 の `SimpleReloadInstance` に何もしない受け手だけを並べると、前提MOD無しで起きた。受け手が 8 個では 1,152 回のうち 5 回、12 個では 20,000 回のうち 3 回。後半を 1 本のスレッドで行う 1.19 からの形では、合わせて 40,000 回で 0 回。境目の版は、各版のソースの `Main` で確かめた。`/reload` は、後半をサーバーのスレッドだけで行うので当たらない（1.18.1 と 1.18.2 のソース）。
  - `forge-1.18.1` の `tckNetwork` のサーバーが、2026-12-25 に 1 回、この形で止まった。スレッドダンプを取っていないので、同じ原因だったかは分かっていない。起動だけのくり返しは、1.18.1 と 1.18.2 で 10 回ずつ、どれも最後まで進んだ。
  - 2026-12-26 に、`forge-1.17.1` の MOD を入れた `tck` の 2 回目の起動でも止まり、スレッドダンプを取った。main は `Main.main` で読み込みの終わりを待ち、読み込みのスレッドはどれも休んでいて、前提MODと MOD は出てこない。上の説明と合うが、失われた数そのものは見ていない。
  - 2026-12-29 に、`forge-1.18.2` の MOD を入れた `tckNetwork` のサーバーも、レシピを読み終える前に、何も出さずに止まった。スレッドダンプは取っていない。1.18.2 は `Reloading ResourceManager` の行を出さないので、ログの最後はコマンドの `Ambiguity` の警告になる。次の 1 回は合格した。
  - 前提MODでは直さない。前提MODの受け手を無くしても、バニラの受け手だけで競合は残る。代わりに起動時の読み込みが 1 本のスレッドになる。止まったサーバーは、止めてもう一度起動する。

### forge-1.21.1 の実装

`neoforge-1.21.1` と同じ `minecraft/` のソースを使い、`forge/` に足したのは次の表のものと TCK だけ。1.21.1（Forge 52.1.22）で動かして確かめた。

| 項目 | 扱い |
| --- | --- |
| `forge/1.20.5+` の `Registration` | Data Component を登録する。イベントの受け取り方だけは、親の `RegistrationEvents`（`forge/1.20.5-1.21.5` と `forge/1.21.6+`）に置く。NeoForge と違い、ブロックエンティティの出し入れは登録せず、`forge/1.19.2+` の `CrossForgeBlockEntity` が Capability で返す |
| `forge/1.20-1.21.5` の `CreativeTabs` | `BuildCreativeModeTabContentsEvent`。受け取り方が 1.21.6 で変わるので、そこで閉じた。タブの対応は、NeoForge と共通の `minecraft/1.20+` の `TabKeys` に出した |
| `forge/1.20.6+` の `PlatformNetwork` | `ChannelBuilder` の `SimpleChannel`。運ぶのはバイト列 1 つで、内容の検査は `MessageTable` がする。クライアントから送るところは、チャンネルの型が版で違うので `ClientNetwork` の外に出した |
| `forge/1.20.6+` の `ModPacks` | MOD のデータパックの名前が、JAR のファイル名から `mod:<MOD ID>` に変わった。配布 JAR で、1.20.4 と 1.20.6 の間と確かめた。1.20.4 までは `forge/1.17.1-1.20.4` |
| `forge/1.21-1.21.1` の `PlatformRecipes` | 下の端は Minecraft の `SingleRecipeInput`（1.21 から）。上の端は `ForgeHooks.getBurnTime` で、1.21.3 の配布 JAR には無い。1.20.2 から 1.20.6 は `forge/1.20.2-1.20.6` |
| 保存 | `load` と `saveAdditional` の引数は Minecraft の版で決まる。ローダーのフォルダから `minecraft/` の `SavedBlockEntity`（`1.17.1-1.20.4` と `1.20.5-1.21.4`）に出し、Forge と NeoForge の `CrossForgeBlockEntity` が継承する |
| 耐久 | NeoForge が `hurtAndBreak` に足した `LivingEntity` を取る形を使わず、バニラの `ServerPlayer` を取る形にそろえた。サーバーのワールドにいるプレイヤーは `ServerPlayer` なので、結果は変わらない |
| プレイヤーのデータ | Data Attachment が無いので、1.19 と同じく Forge の永続データに置く（`emulated`） |
| 総称 | `c:` を使い、Forge に `c:` の名前が無い 21 だけを `forge:` で書く |
| 適合性テスト | Forge 1.21.1 には `FakePlayer` が無いので、通信のつながらない `ServerPlayer` を作る。ブロックが落としたものは、`BlockDropsEvent` の代わりに `EntityJoinLevelEvent` で数える |

### 1.20.1 の実装

`forge-1.20.1`（47.4.32）と `neoforge-1.20.1`（47.1.106）は、Java のソースがすべて同じ。違うのは、道具（ForgeGradle と、ModDevGradle の legacyforge）とサーバーのインストーラーの配布元だけ。

- 新しく書いたのは、Minecraft の違う行だけを抜き出した 2 組。画面のうしろを暗くする呼び出しは `ScreenBackground`（1.20.2 からはバニラの `render` がする）、作業台の枠のクラスは TCK の `TckGrid`（1.20 で `TransientCraftingContainer` に分かれた）。ほかは、1.19 のフォルダの上の端を 1.20.1 か 1.20.4 に広げた。
- エネルギーと機械のレシピは、1.19 のフォルダのままで動いた。足したソースは無い。
- `player.level` は 1.20 で直接読めなくなったので、`Levels.of` を通すようにした。
- 対応表の違いは 1.19 と同じで、範囲を `1.19.2-1.20.1` に広げた（1.20.4 を足したときに、総称だけ `1.19.2-1.20.4` にした）。2 つのローダーで、総称のタグの中身も同じ。
- 生成する MOD のビルドは、NeoForge 1.20.1 では `modRuntimeOnly` で前提MODの名前を開発時のものに戻す。前の LegacyForge のように、classifier `dev` の JAR を公開しなくてよい。
- **クライアントが、接続の途中で止まることがある。** `forge-1.20.1` の `tckNetwork` を 20 回動かして 5 回起きた。サーバーは握手を送り続け、30 秒で切る。
  - 止まったクライアントのヒープを調べると、通信路は `autoRead` が true なのに、selector が読み取りを待っていなかった（`interestOps` が 0）。届いたものを読まないまま待ち続ける。
  - `Connection` は、接続用のスレッドで `setAutoRead(false)` を、Netty のスレッドで `setAutoRead(true)` を呼ぶ。Netty 4.1.82 の `setAutoRead(false)` は、値を変えたあとで読み取りの取り消しを予約する。間に `setAutoRead(true)` が挟まると、取り消しだけが後に残る。
  - 同じ順で呼ぶだけの小さなプログラムでも、同じ形で止まる。Forge と NeoForge の 1.20.1 は `setAutoRead(true)` を後回しにするように変えていて、1.19.4 と違う。ただし、プログラムでは後回しにしない形でも止まったので、この変更だけが原因とは言えない。
  - CrossForge のせいではない。MOD を 1 つも入れない Forge 1.20.1 のサーバーとクライアントでも、20 回のうち 5 回、同じ状態（`autoRead` が true、`interestOps` が 0）で止まった（2026-12-25）。
  - NeoForge 1.20.1 も同じコードなので、起こりうる（起きたところは見ていない）。
  - 1.13.2 と 1.14.3 の Forge でも、接続の途中で止まることがある（2026-12-28 に 1 回ずつ、30 日に `forge-1.13.2` でもう 1 回）。30 日のログでは、サーバーは 14 件を送り終え、クライアントは 1 件も読まず、30 秒で切れた。1.13.2 の `NetworkManager` も、`setAutoRead(false)` と `setAutoRead(true)` を別のスレッドから呼ぶ。ヒープは調べていないので、同じ原因かは確かめていない。`TckReconnect` はこの 2 つには足していないので、起きたら動かし直す。
  - `tckNetwork` では、クライアントの検査の側（`forge/1.20-1.20.1` の `TckReconnect`）がつなぎ直す。接続中の画面のままで、つながった通信路の `autoRead` が true なのに `interestOps` に読み取りが無い状態が 10 秒続いたときだけ、切ってつなぎ直す。3 回まで。チャンネルの不一致や例外で切断されたときは、画面が替わり、通信路も閉じるので、つなぎ直さずに失敗する。
  - `interestOps` は公開されていないので、Netty の `AbstractNioChannel` と `ConnectScreen` のフィールドをリフレクションで読む。前提MODには入らない。Windows 以外で epoll の通信路が使われると見分けられず、つなぎ直さない。
  - つなぎ直した回数は、クライアントのログと `build/<ターゲット>/tck/client/reconnects.txt` に残る。合否には使わない。足したあと、`forge-1.20.1` で 10 回続けて通り、そのうち 2 回は 1 度つなぎ直していた。
- サーバーの作り方は同じ。インストーラーが `net.neoforged:forge` にあるので、配布元のグループだけを道具のスクリプトが渡す。

### neoforge-1.20.4 の実装

NeoForge 20.4.253 で動かして確かめた。道具は 1.21.1 と同じ ModDevGradle（`moddev`）で、実行時の名前も Mojang の名前なので、JAR の変換は要らない。

| 項目 | 扱い |
| --- | --- |
| メタデータ | `mods.toml` だが、依存の書き方は `neoforge.mods.toml` と同じ `type`（`mandatory` は使わない）。`pack.mcmeta` は無くても読まれる。Forge の `mods.toml` とは中身が違うので、`rules.metadata` に `neoforge-old-mods` を足した。設計では `mods` だった。ランタイムは `neoforge.mods.toml` の名前だけを変えて入れる |
| アイテムのデータ | Data Component が無いので NBT。`PlatformStack` を `minecraft/1.17.1-1.20.4` に移し、ローダーで違うレジストリの引き方だけを `ItemLookup` に出した |
| 登録 | `Registration` は 1.20.3 以降で共通。Data Component を登録するところだけを `DataKeys` に出した |
| 通信 | 1.20.4 だけの payload の形（`RegisterPayloadHandlerEvent` と `FriendlyByteBuf`）。届いたときは通信用のスレッドなので、メインスレッドに移す |
| 保存の型 | `DataCodecs` は保存の形（1.20.3 から）だけにし、通信の形（1.20.5 から）を `DataStreamCodecs` に分けた。保存の形は同じ |
| ブロックのデータパック | `Pack.Info` の引数が 1.20.1、NeoForge 1.20.3、NeoForge 1.20.4 で違うので、`BlockDataEntry` に出した。NeoForge 1.20.4 の `/reload` は、隠したパックを開き直さず、ブロックのタグとドロップが消える（`MinecraftServer.reloadResources`）。そのため、この版だけ隠さず、`/datapack list` に出る。NeoForge 1.21.1 と 26.2 では、必須のパックを足し直すので隠したままでよい。間の版は「1.20.2 から 1.21 の実装」の表 |
| エネルギー | `BlockCapability` で渡す `IEnergyStorage`。1.21.1 と同じソース（`1.20.3-1.21.8`）で動いた |
| 機械のレシピ | かまどのレシピは `RecipeHolder` に入り、`Container` で探す（`1.20.2-1.20.4` の `PlatformRecipes`）。読み直しの登録（`ReloadListeners`）と渡す時期（`RecipeCheck`）は 1.21.1 と同じ。MOD のデータパックの名前は `mod:<MOD ID>` で、`mod/` で始まる 1.20.6 からと違う（`1.20.4` の `ModPacks`） |
| 総称 | `forge:` のタグ。1.20.1 と同じ組が NeoForge 1.20.4 と Forge 1.20.4 の JAR にあることを確かめ、対応表の範囲を `1.19.2-1.20.4` に広げた |
| 適合性テスト | ドロップのイベントが無いので `EntityJoinLevelEvent` で数える。偽のプレイヤーの接続は、通信の段階を通信路の属性に持つので、プレイの段階を先に入れる |

範囲の下の端は、1.20.2（20.2.93）と 1.20.3（20.3.8-beta）のソースで決めた。

- 燃料の時間は `CommonHooks.getBurnTime` で聞く。1.20.4 では非推奨だが、1.20.3 まではアイテムのスタックに直接聞くと、バニラの燃料に -1 が返るため（`CommonHooks` のソース）。

### 1.20.2 から 1.21 の実装

1.20.1 と 1.21.1 のあいだの 10 ターゲットを足した（2026-12-25）。動かした版は `gradle/targets.toml` にある。公開 API、SPI、共通ランタイムは変えていない。

境目は、配布 JAR とソースで確かめた。

| 境目 | 違い | 分けたところ |
| --- | --- | --- |
| Minecraft 1.20.3 | NBT のファイルの読み書き（`NbtIo` の引数）と `/tick sprint`。どちらも適合性テストだけが使う | TCK の `TckServer` |
| Minecraft 1.20.5 | Data Component。レシピの結果が `id`。Java 21 | `PlatformStack`（1.20.5+）、`rules.recipe` の `recipes-id` |
| Minecraft 1.21 | `hurtAndBreak` の引数。データパックのフォルダの名前（`tags/items` が `tags/item`、`recipes` が `recipe`）。バニラのタグ `minecraft:music_discs` が無くなる | `ToolWear`、`DataFolders`、対応表 |
| Forge 1.20.4 | `TickEvent.ServerTickEvent` の `Post`。`phase` は 1.21.1 まで残るので、`phase` を使う形にそろえた | TCK の `PlatformTck`（1.20.2-1.21.5） |
| Forge 1.20.6 | 実行時の名前が Mojang の名前。通信が `ChannelBuilder` の新しい形。MOD のデータパックの名前。クラフトで傷む道具どうしの修理を止める設定が無くなる（レシピの差し替えは、フォルダが `recipes/` で、`matches` の引数が `CraftingContainer`） | `PlatformNetwork`、`ModPacks`、`RepairRecipe`（`forge/1.20.6`） |
| Forge 1.20.6 のクライアント | 接続の途中で届いたタグでは `TagsUpdatedEvent` が出ず、`/reload` まで燃料の一覧が空になる。1.20.4 までは、参加したときにも出る。NeoForge は、1.20.3 までは出て、1.20.4 からは一覧がデータマップになった | `ClientFuels`（`forge/1.20.2-1.21.1`） |
| Forge 1.21.1 | 総称のタグが `c:`。1.21（51.0.33）の JAR には `forge:` しか無い | `rules.tag-namespace`、対応表 |
| NeoForge 1.20.3 | Data Attachment と `BlockCapability`。1.20.2 は、古い Capability で口を出し、プレイヤーのデータも Capability に置く。保存の形（`{value: 値}`）は同じ。1.20.3 には消すメソッドが無いので、`PlayerAttachment.remove` は既定値を書き込む。読む値は消したのと同じだが、ワールドに既定値が残り、MOD があとで既定値を変えても前の値が読める。そのため Capability の表では `emulated` | `neoforge/1.20.2` の 8 つ |
| NeoForge 1.20.4 | payload の登録、`RegisterMenuScreensEvent`、`getExistingData`。`Pack.Info` の引数と、MOD のデータパックの名前（JAR のファイル名から `mod:<MOD ID>`）。`mods.toml` の必須の依存が `mandatory` から `type` になる（FML 1.0.16 と 2.0.17）。1.20.3 までは、`pack.mcmeta` の無い JAR のデータを読まない | `neoforge/1.20.2-1.20.3` と `neoforge/1.20.3` |
| NeoForge 1.20.5 | サーバーとプレイヤーの tick のイベント（`PlayerTicks`）。Data Attachment を新しいプレイヤーに移す `copyAttachmentsFrom` の向きが逆で、復活したときも、エンドから戻ったときも消える（20.5.21-beta と 20.6.144 のソース）。NeoForge の誤りの埋め合わせとして、1.20.5 だけ、前提MODが、ほかの MOD の Attachment も含めてコピーし直す（`AttachmentCopy`）。総称のタグが `c:`。メタデータの名前 | 対応表、`rules.metadata` |
| NeoForge 1.20.6 | ドロップのイベント（`BlockDropsEvent`）。MOD のデータパックの名前（`mod/<MOD ID>`） | TCK の `TckEvents`、`ModPacks` |
| NeoForge 1.21 だけ | 無敵の時間に前より大きいダメージを受けると、差ではなく全部が減る（21.0.167 の不具合。`LivingEntity.hurt` が差を `actuallyHurt` に渡しても、減らす量は元の量のままの `DamageContainer` から取る。1.21.1 では 21.1.134 の #2027 で直った）。1.21.2 と同じで、前提MODでは直さず、`entity.living` を `limited` にした | 期待値の `expected/neoforge-1.21/living.json` |

ブロックのデータパックを `/datapack list` から隠せるかは、`MinecraftServer.reloadResources` のソースで見た。値は `ModPacks.HIDDEN` にある。

| NeoForge | `/reload` が開き直すパック | 隠すか |
| --- | --- | --- |
| 1.20.2、1.20.3 | 選んだパックの一覧に、隠したパックも入る | 隠す |
| 1.20.4、1.20.5 | 一覧から隠したパックを除く。必須でも足し直さない | 隠さない |
| 1.20.6 から | 一覧からは除くが、必須のパックを足し直す | 隠す |

**NeoGradle。** NeoForge 1.20.2、1.20.3、1.20.5 は、ModDevGradle が使う情報を公開していないので、NeoGradle 7.1.39 で作る（`runtime/tools/neogradle.gradle.kts`、生成器の `NeoGradle`）。

- toolchain は Java 21。17 では、NeoGradle の道具（`neoFormTransformSource`）が動かない。クラスは `options.release` でターゲットの Java に合わせ、ゲームも `rules.java` の Java で動かす。
- Minecraft の準備の結果をプロジェクトの間で使い回さない。初回のビルドが、ランタイムでも MOD でも 1 つにつき 8 から 20 分かかった。2 回目からは速い。
- NeoForged の Maven に、`net.minecraftforge` の成果物（`unsafe`）もある。リポジトリの取得元をグループで絞ると見つからない。
- すべての実行の設定に、ソースセットが 1 つ以上要る。適合性テストは JAR を `mods` から読ませたいので、空のソースセットを渡す。

**Forge 1.21 の開発環境。** 51.0.33 が使う `accesstransformers 8.2.0` と `modlauncher 10.2.1` は、jopt-simple 6.0-alpha-3 を求める。ゲームの 5.0.4 とモジュールの名前が違うので、そのままでは起動が `Module jopt.simple not found` で止まる。ランタイムと、生成する MOD のビルドの両方で、この 2 つの依存から jopt-simple を外し、ゲームの版を使う（`rules.game-jopt-simple`）。配布されたゲームには関係しない。

**Forge 1.20.6 と 1.21 は、Data Component の型の番号をサーバーに合わせない。** 50.2.17 と 51.0.33 の `GameData` は、このレジストリを包まない（52.1.22 の 1.21.1 からは包み、番号を合わせる）。Forge は MOD を並列に構築するので、登録された順のままでは番号がサーバーとクライアントでずれ、アイテムのデータを読めずに切断される。そのため `forge/1.20.5+` の `Registration` は、全 MOD のキーを ID の順に並べてから登録する。片方にだけ CrossForge 製の MOD があるときは、並べても番号がずれうる。Forge は MOD の一覧の違いでは接続を断らず（1.20.6 の `ForgePacketHandler`）、照合するチャンネルは前提MODの 1 本だけなので、この違いは接続時に見つからない。この 2 つの版では、サーバーとクライアントで、同じ CrossForge の MOD を入れる。

**Forge 1.21 のサーバーが終わらないことがある。** 保存まで済んでも、プロセスが残る（MOD を入れた `tck` で 10 回のうち 4 回）。設定ファイルの監視（Night Config 3.7.3 の `FileWatcher`）が、ファイルの変更を見つけたときにデーモンでないスレッドを作り、Forge 51.0.33 はそれを止めないため（`jstack` と両方のクラスファイルで確認）。Forge 52 は止める。CrossForge とは関係なく起きるので、ランタイムでは何もしない。適合性テストだけ、サーバーが止まったときに監視を止める。

**Forge 1.20.3 のサーバー。** 49.0.2 のインストーラーは、引数のファイル（`win_args.txt`）を作らない。`forge-1.20.3-49.0.2-shim.jar` を `java -jar` で起動する。

NeoForge の起動の画面は、メモリの表示が用意される前に描くと落ちることがある（1.20.2 と 1.20.4 で 1 回ずつ。`RenderElement.memoryInfo` の `NullPointerException`）。ローダーの問題なので、`tckNetwork` のクライアントでは `fml.toml` で切る。遊ぶときのクライアントは変えていない。

### neoforge-1.21.11 の実装

21.11.48 で確かめた。1.21.9 から 26.2 までの NeoForge のフォルダと、1.21.6 からの保存のフォルダがそのまま当たり、`main` に足したのは下の 3 つだけ。

| 変えたところ | 根拠 |
| --- | --- |
| 画面を描く `CrossForgeScreen` に `1.21.9-1.21.11` を足した | `mouseClicked` は 1.21.9 で `MouseButtonEvent` を取り、説明を出す `GuiGraphics.renderTooltip` は 1.21.6 で `setTooltipForNextFrame` に替わる（公式の対応表）。背景を描く時期は 1.21.6 で `render` の前に移るが、`renderBg` が呼ばれることは変わらない |
| 機械のレシピの `PlatformRecipes` に `neoforge/1.21.11` を足した | 1.21.2 でレシピを `recipeAccess()` から探し、燃料の一覧をサーバーが持つようになる。1.21.11 で `Identifier`、26.1 で `assemble` の引数が 1 つになる |
| 持ち主ごとのデータの `WorldDataFile` を `26.1+` から `1.21.6+` に広げ、ファイルの名前だけを `WorldDataName`（`1.21.5-1.21.11` と `26.1+`）に分けた | `SavedDataType` は 1.21.5 から。名前は 1.21.11 まで文字列で、26.1 から `Identifier`（公式の対応表と配布 JAR）。1.21.5 は `SavedTag` の形が違うので、`WorldDataFile` が空いている |
| TCK の `TckVersion` を `neoforge/26.1+` から `minecraft/1.21.11+` に移し、レシピの結果の作り方だけを `TckRecipe`（`1.21-1.21.11` と `26.1+`）に分けた | `Identifier` は 1.21.11 から、レジストリを渡さない `assemble` は 26.1 から |
| TCK の `TckClick` に `1.21.5-1.21.11` を足した | クリックの通信は 1.21.5 で `HashedStack` を送る形になり、`ClickType` は 26.1 で `ContainerInput` に変わる |
| TCK の `TckClientVersion` に `1.21.9-1.21.11` を足した | `Screenshot.grab` は 1.21.6 で縮小の倍率を取るようになる。`Window.getWindow` は 1.21.9 で `handle` に、クリックは `MouseButtonEvent` に替わる |

間の版（1.21.2 から 1.21.10）と Forge 1.21.3 から 1.21.11 は、下の「1.21.2 から 1.21.11 の実装」で足した。

### 1.21.2 から 1.21.11 の実装

NeoForge 1.21.2 から 1.21.10 の 9 つと、Forge 1.21.3 から 1.21.11 の 9 つを足した。両端の `neoforge-1.21.1`、`forge-1.21.1`、`neoforge-1.21.11`、26.x のソースの範囲を広げ、違う行だけを小さなクラスに抜き出した。公開 API、SPI、共通ランタイムは変えていない。NeoForge 1.21.2、1.21.6、1.21.7、1.21.9 には正式版が無いので、最後の beta を使う。

境目は、公式の対応表、NeoForge と Forge の JAR、ForgeGradle が作る Forge のソースで調べた。

| 境目 | 変わるもの | 分けたクラス |
| --- | --- | --- |
| 1.21.2 | レシピは `recipeAccess()` から探し、燃料の一覧（`FuelValues`）はサーバーが持つ。`neighborChanged` が `Orientation` を取る | `PlatformRecipes`、`FuelTime`、`CrossForgeEntityBlock` の `1.21.2-1.21.4` |
| NeoForge 1.21.2 だけ | 無敵の時間に前より大きいダメージを受けると、差ではなく全部が減る（21.2.1-beta の不具合。21.3 で直った）。前提MODでは直さず、`entity.living` を `limited` にした | 期待値の `expected/neoforge-1.21.2/living.json` |
| Forge 1.21.3 | `ForgeHooks.getBurnTime` が消え、`FuelValues.burnDuration` がレシピの種類を取る | `FuelTime` と `ClientFuels` の `forge/1.21.3-26.2` |
| Forge 1.21.3 | **サーバーがデータパックを読んでも `TagsUpdatedEvent` が出ない**（Forge のソースで、出す行がコメントになっている）。コンパイルは通り、機械のレシピが 1 つも読まれない形で現れる | `RecipeDelivery`。1.21.3 からは `ServerAboutToStartEvent` と、相手を決めずに出る `OnDatapackSyncEvent` で渡す |
| 1.21.4 | `MetadataSectionType` | `BlockDataResources` の `1.21.4-1.21.10` |
| 1.21.5 | `CompoundTag` の `get…` が `Optional` を返し、`getAllKeys` が `keySet` になる。`onRemove` が `affectNeighborsAfterRemoval` と `preRemoveSideEffects` に分かれる。クリックの通信が `HashedStack` になる | `TagValues`。`SavedBlockEntity` は `preRemoveSideEffects` を `@Override` を付けずに持ち、1.21.4 までのものと共有する |
| 1.21.6 | 保存が `ValueInput` と `ValueOutput` になる。`renderTooltip` が `setTooltipForNextFrame` に、`ServerPlayer.serverLevel` が `level` になる。`Screenshot.grab` が倍率を取る | `ScreenTooltips`、TCK の `TckSaves` と `TckClientVersion` |
| Forge 1.21.6 | EventBus 7。イベントごとの `BUS` で受け取る | `CreativeTabs`、`RegistrationEvents`、`ClientScreens`、`PlatformTck` |
| Forge 1.21.9 | `AddPackFindersEvent` と `BuildCreativeModeTabContentsEvent` が、`getBus(modBus)` から `BUS` に替わる | `ModBusEvents` |
| 1.21.9 | `MouseButtonEvent`、`Window.handle` | 1.21.11 と 26.x のものがそのまま当たる |
| NeoForge 1.21.10 | `Transaction.openRoot()` が増える | 分けない。1.21.9 からある `Transaction.open(null)` にそろえた。中身は同じ |
| Forge 1.21.9 から 1.21.11 | リソースパックの番号（69、75）が、新しい書き方が要る 65 と、データパックで要る 82 の間にある。この番号を `min_format` に書くと、データパックとして読むときだけ「`supported_formats` が要る」というエラーが記録に出る（動作は変わらない）。書くと、今度はリソースパックとして断られる。下を 64 にして `pack_format` と `supported_formats` も書くと、どちらでも通る | `pack.mcmeta` の `1.21.9-1.21.11` と、生成器の `ForgeMod` |
| Forge 1.21.9 だけ | 設定ファイルの監視を止める呼び出しが、サーバーの終了処理ではなく `showGui` に入っている（59.0.5 のクラスで確かめた）。設定ファイルが 1 度でも変わると、サーバーを止めてもプロセスが終わらない。CrossForge を入れないサーバーでも監視は止まらない。1.21.8 と 1.21.11 では正しい | TCK の `ConfigWatchers`。前提MODでは直さない |
| 1.21.11 | `ResourceLocation` が `Identifier` に、`ResourceKey.location` が `identifier` になる | `Locations`、TCK の `TckVersion` |

総称のタグは、Forge 1.21.3 から 1.21.11 でも 1.21.1 と同じ 21 が `forge:` の名前だけにある。`c:` に替わるのは 26.1.2 である。

つながり、生き物、独自の液体、クラフトで傷む道具、光線（26 章と 28 章の第 3 段と第 4 段）も足した。境目は次のとおり。

| 境目 | 変わるもの | 分けたクラス |
| --- | --- | --- |
| Forge 1.21.3 から 1.21.11 | `SimpleCraftingRecipeSerializer` が `CustomRecipe.Serializer` になり、`getSerializer` の型が決まる | `RepairRecipe` |
| 1.21.5 | `SavedData` が `SavedDataType` で開かれる。NBT を直接読み書きするのは 1.21.5 まで | `WorldDataFile` を `1.21.5+` に広げ、読み書きを `WorldDataTag` に分けた |
| 1.21.5 | `BlockEntityRenderer.render` がカメラの位置を取る。`shouldRenderOffScreen` の引数は 1.21.6 で無くなる | `BeamRenderer` の `1.21.5-1.21.8`。後者は両方の形を `@Override` を付けずに持つ |
| Forge 1.21.6 | `RegisterRenderers.getBus(modBus)` で受け取る。`PlayerTickEvent` の `player` は、1.21.9 でメソッドになる | `ClientBeams` の `1.21.6-1.21.11`、`PlayerTicks` の `1.21.6-1.21.8` |
| Forge 26.1 | `RegisterRenderers.getBus(modBus)` が無くなり、`RegisterRenderers.BUS` だけになる。1.21.9 から 1.21.11 には両方ある。配布 JAR で確かめた | `ClientBeams` の `26.1-26.3` |
| 1.21.9 | `submit` に分かれる。`RenderType.lightning()` が `RenderTypes` に移るのは 1.21.11 | `BeamRenderer` の `1.21.9-1.21.10` |
| 1.21.11 | `ResourceLocation` が `Identifier` になる | NeoForge の `ClientFluids` の `1.21.2-1.21.10` |

### neoforge-26.4.1 の実装

26.4.1.5-beta で確かめた。26.4.1 の NeoForge は beta だけである。境目は、Minecraft は 26.2、26.3、26.4、26.4.1 の配布 JAR、NeoForge は各版の配布 JAR で確かめた。

| 変えたところ | 根拠 |
| --- | --- |
| データパックの `BlockDataPack` と `BlockDataResources` に `26.3+` を足した | 26.3 で `AbstractPackResources` が消え、`Pack.ResourcesSupplier` が `openMetadata` と `openResources` になる |
| ブロックの音の `BlockSounds` に `26.4+` を足した | 26.4 で `SoundType` が消え、`BlockSoundSets` のキーになる |
| 枠を作るところを `MenuSlot`（`1.17.1-26.3` と `26.4+`）に分け、`CrossForgeMenu` と `StorageSlot` を `1.17.1+` に広げた | 26.4 で `Slot` のコンストラクターに区分（`Slot.Section`）が付く。区分は読み上げと Tab キーで移る順に使われるので、ブロックの枠は `CONTAINER`、プレイヤーの枠は `HOTBAR` か `INVENTORY` にした |
| `CrossForgeScreen` に `26.4+` を足した | 26.4 で `extractBackground` と `extractLabels` からマウスの位置が無くなり、`GuiGraphicsExtractor` から読む。`extractTooltip` も無くなり、枠の説明は枠の部品が出すので、自分の説明は `extractRenderState` で出す |
| 画面の種類を登録する `ClientScreens` に `neoforge/26.4+` を足した | 26.4 で画面の種類がクライアントのレジストリになり、`RegisterMenuScreensEvent` が消える。`RegisterEvent` で、メニューの種類と同じ ID を付けて登録する。クライアントのレジストリのイベントは、共通のものがすべて済んだあとに来る。同じ値は 2 度登録できないので、画面を作る部品は種類ごとに `ScreenFactory` を作る（`CrossForgeScreen::new` は毎回同じオブジェクトになり、クライアントが起動で止まった） |
| 鉱石の地物の `OreFeature` と、登録するものを選ぶ `FeatureEntry` に `26.3+` を足した | 26.3 で `Feature` がインターフェースになり、`ConfiguredFeature` が無くなる。登録するのは種類（コーデック。`worldgen/feature_type`）で、地物の JSON は `worldgen/configured_feature/` から `worldgen/feature/` に移る。`placed_feature` とバイオームの変更は同じ |
| 草花と弾が使う `PushReactions` を `1.17.1-26.2` と `26.3+` に分けた | 26.3 で `PushReaction` の `DESTROY` が `POPPED`、`IGNORE` が `IGNORE_ENTITY` になる（[41 章](41-plants-and-projectiles.md)） |
| 燃料の `FuelTime` に `26.3+` を足し、`PlatformRecipes` を `neoforge/26.1+` に広げた | 26.3 で `FuelValues` が消え、アイテムの `cooking_fuel` がかまどの種類などで変わる式を持つ。`LootContext` を渡して計算するので、ワールドに置いていないかまどを作って、かまど自身のメソッドに答えさせる |
| 画面で使う燃料の時間（`ClientFuels`）を `neoforge/1.21.2-26.2` と `minecraft/26.3+` に分けた | 26.2 までは、クライアントも接続したときに燃料の一覧（`FuelValues`）を作る。26.3 からは、燃料かどうかはアイテムと一緒に届くが、時間の式（`context_int_provider`）はサーバーのデータパックにあって届かない。そこで、バニラの初めの値で答える。データパックが時間を変えたサーバーでは、画面の値だけがサーバーと違う。バニラに無い式の燃料は 1 と答える |
| 生成器が、かまどのレシピに `cookingtime` を必ず書く | 26.3 から省略できない。200 はどの版でも既定値なので、全ターゲットで同じように書く |
| TCK の、カーソルを動かすところを `TckPointer`（`1.19-26.2` と `26.3+`）に分けた | 26.3 で GLFW が SDL に替わり、`MouseHandler.onMove` が公開になる。画面の位置を返す `getGuiLeft` は 26.3 で無くなるので、フィールドを読む |
| 画面と TCK で、左ボタンを `InputConstants.MOUSE_BUTTON_LEFT` と比べる | 26.3 の SDL で、左ボタンの番号が 0 から 1 に変わった。定数の名前は 26.1 から同じ。0 と比べると、画面のボタンと見本の枠を押せない |
| TCK のクリックで、先にカーソルを動かし、最後の入力をマウスにする | 26.4 から、枠はクリックの位置ではなくカーソルの位置で選ばれ、最後の入力がマウスのときだけ選ばれる |
| クライアントに送る内容を作る `SentBlockEntity`（`1.21.6-26.3` と `26.4+`）を、`SavedBlockEntity` から分けた | `getUpdateTag` の引数の型が 26.4 で `HolderGetter.Provider` に替わる |
| プレイヤーの速さを送る印の `Motion` に `26.3+` を足した | 26.3 で `hurtMarked` が `syncVelocity` に替わる |
| 骨粉を `BlockRules` から `Bonemeal`（`1.17.1-1.20.1`、`1.20.2-26.2`、`26.3+`）に分けた | 26.3 で `BonemealableBlock` のメソッドが、使ったもの（`BonemealSource`）を取る。骨粉のアイテムと同じ `INTERACTION` を渡す |
| ブロックを置く音を `PlacementSound`（`1.17.1-26.3` と `26.4+`）に分けた | 26.4 で `SoundType` が `BlockSoundSet` に替わり、置く音が無いこともある |
| 液体の源を、種類ではなく `FluidState.isSource` で見分ける。水と溶岩だけのブロックは、ブロックで見分ける | 26.4 で `FLOWING_WATER` と `FLOWING_LAVA`、`Fluid.isSame` が消え、流れている水も `WATER` になる。どの版でも同じソースで済む |
| Forge の通信の処理を、`MainQueue`（`forge/1.20.6-1.21.8` と `forge/1.21.9+`）が並べる。クライアントに届いたものは `ClientQueue`（`forge/1.21.9+`） | 1.21.9 から、バニラのパケットは専用の列（`PacketProcessor`）で待つ（1.21.8 と 1.21.9 の対応表で確かめた）。Forge の `enqueueWork` は別の列なので、枠のクリックのすぐあとに押したボタンが、クリックより先に処理されることがあった。クライアントでも、画面を開く通知より先に、続けて送ったメッセージが処理されうる。処理を 1 つのパケットに包み、同じ列に入れる。26.4 からのサーバーは、Forge に渡す前にこの列で待たせるので（配布 JAR で確かめた）、メインスレッドで届いたらその場で処理する。MOD の `Networking` も同じ所を通る。NeoForge は自分で同じことをしている |
| `SavedTag.Reader` が、レジストリの参照ではなく変換の規則（`DynamicOps`）を持つ | `ValueInput.lookup()` の型が 26.4 で `HolderGetter.Provider` に替わる。どちらの型にも `createSerializationContext` がある |

間の版は「26.1 から 26.4 の実装」で足した。

### forge-26.4.1 の実装

26.4.1-68.0.2 で確かめた。Minecraft に触れる部分は、NeoForge 26.4.1 と同じ `minecraft/` のソースがそのまま当たる。Forge の境目は、配布 JAR とソースの JAR で確かめた。

| 項目 | 扱い |
| --- | --- |
| 名前 | 1.20.6 からは、実行時の名前も Mojang の名前なので、名前を変換しない（`rules.reobf`）。`tasks.jar` の JAR をそのまま配る |
| イベント | 1.21.6 で、イベントの型ごとに受け取り口（`BUS` か `getBus(BusGroup)`）が分かれ、`IEventBus` が無くなった。受け取り方だけを `forge/1.21.6+` の `CrossForgeMod`、`RegistrationEvents`、`CreativeTabs` に置き、登録の中身の `Registration` は `forge/1.20.5+` にした |
| 画面の種類 | 26.4 から、NeoForge と同じく `RegisterEvent` でクライアントのレジストリに登録する（`forge/26.4+` の `ClientScreens`） |
| 通信 | `ChannelBuilder` で作る `SimpleChannel` 1 本。NeoForge と違い、payload の型は Forge が持つ。26.4.1 の Minecraft は、パケットの処理で例外が出ると接続を切る。NeoForge は MOD の例外を記録して続けるが、Forge はそのまま投げるので、`PlatformNetwork` で受けて記録する |
| プレイヤーのデータ | Forge 1.19 と同じく永続データ（`ForgeData`）の `crossforge2:attachments` に置く。1.21.5 で NBT の読み方が変わったので、読み書きだけを `forge/1.21.5+` の `PlatformAttachment` に分けた。保存の形は同じ |
| アイテム、エネルギー、液体の出し入れ | 26.4.1 でも `IItemHandler`、`IEnergyStorage`、`IFluidHandler` と `LazyOptional`。1.19.2 のソースがそのまま当たる。`FluidStack` のデータも、NeoForge と違い NBT のまま（`hasTag`） |
| 機械のレシピ | `forge/26.1+` の `PlatformRecipes`。NeoForge のものとは、サーバーを探すクラスの場所だけが違う。燃料は `minecraft/26.3+` の `FuelTime` を使い、Forge の `FurnaceFuelBurnTimeEvent` も効く |
| 素材の候補 | タグの混じる候補は `{ "type": "forge:compound", "children": [...] }`（`rules.recipe` の `recipe-id-string-forge`）。NeoForge とは、型を書くキーと名前が違う |
| ブロックエンティティの保存 | 1.21.6 からの保存と、替わるときのドロップは `minecraft/1.21.6+` の `SavedBlockEntity` にまとめ、NeoForge 1.21.9 以降と共有する |
| `pack.mcmeta` | リソースパックの番号が 64 を超えると（1.21.9 から）、`pack_format` だけのものは受け付けず、`min_format` と `max_format` が要る。1 つのファイルをリソースパックとデータパックの両方として読むので、下をリソースパック、上をデータパックの番号にした |
| レシピの結果の検査 | NeoForge 26.1 以降と同じく、サーバーが始まるときに調べる |
| TCK のサーバー | インストーラーの引数のファイルは、主クラスを書かずに `-jar` で起動用の JAR を指定している |

Forge 1.21.6 から 1.21.11 は、上の「1.21.2 から 1.21.11 の実装」で足した。26.1 から 26.4 は、次の節で足した。

### 26.1 から 26.4 の実装

Forge の 26.1（62.0.9）、26.1.1（63.0.2）、26.1.2（64.1.8）、26.2（65.1.10）、26.3（66.1.13）、26.4（67.0.8）と、NeoForge の 26.1（26.1.0.19-beta）、26.1.1（26.1.1.15-beta）、26.1.2（26.1.2.130）、26.3（26.3.0.119）、26.4（26.4.0.34-beta）を足した（2026-12-25）。どれも `tck` と `tckNetwork`に合格した。境目は、Minecraft の配布 JAR と、Forge の各版の userdev（パッチ）とソースの JAR で確かめた。足したものは次のとおり。Forge の `ClientScreens`、`FuelTime`、`ClientFuels`、`ClientBeams` は、1.21.3 から 1.21.11 と同じソースなので、範囲を 1 つにまとめた（`forge/1.21.6-26.3` と `forge/1.21.3-26.2`）。

| 足したもの | 根拠 |
| --- | --- |
| TCK の `TckClientVersion` に `minecraft/26.1-26.1.2` | 26.2 で `Minecraft.screen` が `Gui.screen()` に、`getMainRenderTarget` が `GameRenderer.mainRenderTarget` に替わる |
| `pack-format` の行 | 各版のクライアントの JAR の `version.json`。26.1 から 26.1.2 は 84 と 101、26.2 は 88 と 107、26.3 は 97 と 121、26.4 と 26.4.1 は 104 と 129 |

- **Forge のサーバーは、26.1 でも `TagsUpdatedEvent` を出さない。** 6 つの版のパッチのどれでも、`onTagsUpdated` を呼ぶのは `ClientPacketListener` だけで、26.1 から 26.2 の `RecipeManager` では呼び出しがコメントになっている。だから 26.4.1 の `CrossForgeMod`（`ServerAboutToStartEvent` と `OnDatapackSyncEvent`）を、そのまま `forge/1.21.6+` で使う。1.21.3 から 1.21.11 も同じである（「1.21.2 から 1.21.11 の実装」）。
- **Forge 26.1 から 26.4 のバンドルは、枠の中では 1 個のスタックしか受け取らない。** Forge の `BundleItem` の変更が、バンドルではなく重ねるアイテムの個数を調べている（`other.getCount() != 1`）。空の手でも取り出せない。26.4.1（68.0.2）では起きない。こちらの枠の問題ではないので、TCK は、どの版でも通る 1 個で調べる。
- **素材の候補の `forge:compound`** は、26.1 から 26.4.1 のソースに同じ形である。1.21.3 から 1.21.11 は確かめていない。

### ターゲットの足し方（段階 3 のあと）

1. `targets.toml` に 1 行足す。
2. `compileJava` を動かし、止まったファイルだけ、範囲を分けて直す。
3. `tck` を動かし、対応表の違いと挙動の違いを直す。
4. `tckNetwork` を動かす。

## 既存の決定と「守ること」で変えるもの

実装の段階で、それぞれの文書を直す。

| いまの決まり | 変え方 | 理由 |
| --- | --- | --- |
| 24 章: API 2 は 1.12.2 を扱わない | 扱う。`forge-1.12.2` を API 2 のターゲットに足す | ユーザーの決定 |
| 17 章: 現代側は「指定した 1 系列」と「最新系列」の 2 本まで | やめる | ユーザーの決定 |
| 17 章: 平坦化より前のターゲットには新しい API を足さない | やめる。API 2 の 71 ターゲットはすべて Active とする。API 1 の `forge-1.12.2` は Maintenance のまま | 工業系の MOD には新しい API が要るため |
| 10 章と 16 章: 同じクラスファイルをすべての JAR に入れる | 同じ組を使う JAR の間で同じにする。Java 17 で書くことと record は変えない | この章の 4 |
| 17 章: 互換を約束するのは API | 前提MODに入れた補助クラスも、同じ API 世代の間は消さない | 前の版でビルドした MOD が参照するため |
| 24 章: Forge 1.19 は ModDevGradle の LegacyForge でビルドする | ForgeGradle 7 に移した（段階 5） | Forge の道具を 1 つにするため |
| CLAUDE.md: 依存とプラグインの版は `libs.versions.toml` だけを変える | ローダーの版と JDK は `targets.toml`、ほかは今までどおり | 1 か所にまとめるため |
| CLAUDE.md: 保存の形を変えない | 変えない。`forge-1.12.2` のアイテムのデータは、API 1 と同じ `crossforge` の下に保存する（Forge 1.13.2 から 1.20.4 は、いまの Forge 1.19 と同じ `crossforge2`） | API 1 の 1.12.2 のワールドを開けるようにするため |
| 13 章: 表に無い組み合わせは `unsupported` とみなす | テストを落とす | 71 では書き忘れに気付けないため |
| 10 章: ターゲットごとに独立した Gradle ビルド | MOD の生成物では変えない。ランタイムは、ビルドスクリプトを共有し、ターゲットごとに別に起動する。1 つの起動には 1 つのターゲットしか入れないので、プラグインは同居しない | 71 のフォルダを保たないため |
| 24 章: `forge-1.12.2` を書いた `crossforge.toml` は CF1001 で止める | やめた | ターゲットに戻るため |

次のものは変えない。Minecraft に依存しない共通部、ターゲット名で分岐しないこと、core に機能モジュールを知らせないこと、約束した API を変えないこと、API 1 との名前の分離と LTS、相手から届いた内容の検査を共通部に置くこと、Mixin と ASM を使わないこと。

24 章の「1.12.2 のためにあった形」のうち、API の形は API 2 のままにする。1.12.2 で表せないものは Capability で表す。`UseResult.CONSUME` は `limited`、保存していない値の既定値と Data Attachment は `emulated` に戻る。10 区分のタブは、1.19.2 と同じように近いタブに寄せる。対応表の `meta` と鉱石辞書は、1.12.2 の行にだけ戻す。

## 危険と未確認のもの

| 項目 | 状態 |
| --- | --- |
| ForgeGradle 7 | `forge-1.19.2` と `forge-1.19.4` は `tck` と `tckNetwork` まで通した。試作では、1.12.2、1.16.5、1.20.1、26.4 のクライアントも、本物のサーバーに入れた。1.20.1 のクライアントは、20 回のうち 5 回、接続の途中で止まった（下の行）。Windows 以外は未確認 |
| 下げた共通コード | Java 8 の組は、`forge-1.12.2` と `forge-1.16.5` の本物のサーバーとクライアントで `tck` と `tckNetwork` まで通した。Java 16 の組は、`forge-1.17.1` の本物のサーバーとクライアントで `tck` と `tckNetwork` まで通した |
| JvmDowngrader 2.1.0 の正式版 | 時期は不明。出るまでは検査器で止める |
| NeoForge 1.20.2、1.20.3、1.20.5 の道具 | ModDevGradle は 1.20.2 で失敗した。NeoGradle 7.1.39 で、3 つともランタイムと MOD のビルド、`tck`、`tckNetwork` まで通した（7 節の「1.20.2 から 1.21 の実装」） |
| ModDevGradle の説明には「NeoForge 21.0 より新しいものだけに対応」とある | 1.20.4 で、ランタイムと MOD のビルド、`tck`、`tckNetwork` まで通した |
| 1.20.1 のクライアントが接続の途中で止まる | 原因は Minecraft と Netty の間の競合で、MOD を入れない Forge でも起きる（7 節の「1.20.1 の実装」）。`tckNetwork` は、この症状のときだけ自動でつなぎ直す。遊ぶときのクライアントは直していないので、止まったらつなぎ直してもらう |
| `forge-1.19` と `forge-1.19.2` の `tck` が、`Saving worlds` のまま終わらなかった（1 回ずつ） | 原因は、検査の早送りの時計と見ている（止まった 2 回のスレッドの状態は取っていない）。1.18.2 から 1.20.2 のサーバーは、止まるときに時計の 1 ミリ秒の間だけチャンクの仕事を進めるので、1000 倍の時計では終わらないことがある。止まり始めたら実際の速さに戻すように直した。わざと仕事を残して止める手順を `forge-1.19.2` で試すと、早送りでは 5 回とも止まらず、ふつうの時計では 12 回とも、直したあとの早送りでは 6 回とも終わった。前提MODには関わらない |
| `forge-1.14.2` の `tckNetwork` で、ログインの途中に切断された | 原因はわかっていない。2026-12-26 に 1 回起きた。サーバーはログインのやり取りを送ったが、クライアントのログには受け取った記録が無い。同じソースでの次の 1 回は合格し、再発していない |
| `forge-1.20.6` の検査用のクライアントが、起動中に固まった | 原因はわかっていない。2026-12-26 に `tckNetwork` で 1 回起きた。そのあとの `tckNetwork` は 3 回とも合格し、再発していない |
| `forge-1.15.2`、`forge-1.16.1`（2 回ずつ）、`forge-1.16.3`（1 回）の検査用のクライアントが、起動の途中で `GL_FRAMEBUFFER_INCOMPLETE_ATTACHMENT` で落ちた | 2026-12-28 から 30 に起きた。MOD を読み込む前の、画面の準備で落ちる。原因はわかっていない。窓が最小化されていて、大きさが 0 だったことを疑っている。1.16.5 までの Minecraft は 0 をそのまま使い、1.17 からは 1 に直す（`Window` の中身で確かめた）。ただし、`forge-1.15.2` で起動の直後にわざと最小化しても、落ちなかった（1 回）。どれも、次の 1 回は合格した |
| `neoforge-26.4.1` の写真で、1 回だけ、絵が崩れた | 原因はわかっていない。同じ手順をもう 1 度動かすと、崩れなかった。ほかのターゲットの写真では見つかっていない |
| NeoForge 1.20.1 の道具 | ModDevGradle の legacyforge（`neoForgeVersion`）で、ランタイムと MOD のビルド、`tck`、`tckNetwork` まで通した。`tckNetwork` のクライアントは開発環境で、名前を変換していない JAR を読み込む。配る JAR を本物のクライアントに入れることは未確認 |
| 1.12.2 のブロックの状態は 16 通りまで | 26 章で扱う。範囲のフォルダや道具では解決しない |
| 描画 | 1.17.1、1.20、1.21.5、26.1、26.4 と、ほかの部分より多く境目がある。描画のソースが最も多く分かれる見込み |
| MOD の配布物 | MOD 1 つで JAR が 71 になる。`crossforge.toml` の `[targets]` に範囲で書く形は、必要になったら足す |

## 調べた方法

- 境目の表の Minecraft の部分は、Mojang が配る対応表（1.14.4 から 1.21.11 の `client_mappings`）と、26.1、26.1.2、26.2、26.3、26.4、26.4.1 の配布 JAR を比べた。外側のクラスの名前と、メンバーの名前と型を数えた。1.14.2 と 1.14.3 には対応表が無い。
- 1.12.2 から 1.17.1 の MCP の名前は、MCPConfig の `joined.tsrg` で調べた。
- ローダーの部分は、71 すべての配布 JAR にクラスとファイルがあるかを調べた。あるかどうかだけで、動作は確かめていない。
- アイテムは配布 JAR のモデルの一覧、音声は `sounds.json`、タグはローダーの JAR のデータと比べた。レジストリそのものとは照合していない。
- ソースの構成は、リポジトリの写しの `main` のコンパイルだけで試した。TCK、JAR の変換、起動は試していない。
- 下げる道具と ForgeGradle 7 は、別の試作の報告による。サーバーは、Forge のインストーラーで作った本物を使った。
