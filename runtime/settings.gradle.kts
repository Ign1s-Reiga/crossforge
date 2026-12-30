// ターゲット別ランタイムのビルド（設計書 25 章）。1 回の起動で作るのは、-Ptarget=forge-1.19.2 のように選んだ 1 つだけ。
// 道具のスクリプト（tools/）とソースのフォルダ（platform/）を、gradle/targets.toml とフォルダの名前の範囲で選ぶ。

import java.util.Arrays
import org.tomlj.Toml

pluginManagement {
    repositories {
        gradlePluginPortal()
        // NeoGradle は、ここにだけある
        maven("https://maven.neoforged.net/releases")
    }
}

buildscript {
    repositories { mavenCentral() }
    // settings ではバージョンカタログを参照できない。版は gradle/libs.versions.toml の tomlj と同じにする
    dependencies { classpath("org.tomlj:tomlj:2.2.0") }
}

plugins {
    // 版は gradle/libs.versions.toml の foojay と同じにする
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}

dependencyResolutionManagement {
    versionCatalogs {
        create("libs") {
            from(files("../gradle/libs.versions.toml"))
        }
    }
}

val table = Toml.parse(file("../gradle/targets.toml").toPath()).also { if (it.hasErrors()) throw GradleException("targets.toml を読み込めません: ${it.errors()}") }
val ids = table.getTable("targets")!!.keySet()
val target = providers.gradleProperty("target").orNull
if (target !in ids) {
    throw GradleException("-Ptarget に、作るターゲットを指定してください: ${ids.joinToString()}（指定された値: $target）")
}
val (loader, minecraft) = target!!.split("-", limit = 2)

// ---- 範囲の読み方。ツールのクラスはまだ使えないので、crossforge-project の Targets と同じものを書いている。変えるときは両方を直す

val key = Regex("""(?:([a-z]+) )?(\d+(?:\.\d+)*)(?:(\+)|-(\d+(?:\.\d+)*))?""")

/** 数字ごとに比べる。1.19 は 1.19.1 より前。 */
fun compare(a: String, b: String): Int {
    fun numbers(version: String) = version.split(".").map(String::toInt).toIntArray()
    return Arrays.compare(numbers(a), numbers(b))
}

/** "1.18-1.20.4"（両端を含む）、"26.1+"、"1.17.1" のどれか。前に "forge " のようにローダーが付くこともある。 */
fun contains(range: String): Boolean {
    val (only, from, open, to) = key.matchEntire(range)?.destructured
        ?: throw GradleException("範囲の書き方が違います: \"$range\"。例: \"1.18-1.20.4\"、\"26.1+\"、\"1.17.1\"")
    if (to.isNotEmpty() && compare(from, to) >= 0) {
        throw GradleException("範囲の両端が逆です: \"$range\"")
    }
    return (only.isEmpty() || only == loader) && compare(minecraft, from) >= 0 && (open.isNotEmpty() || compare(minecraft, to.ifEmpty { from }) <= 0)
}

/** 合う規則は、ちょうど 1 つでなければならない。 */
fun rule(name: String): Any {
    val matched = table.getTable("rules.$name")!!.toMap().filterKeys(::contains)
    return matched.values.singleOrNull() ?: throw GradleException("targets.toml の rules.$name で $target に合う規則が、ちょうど 1 つではありません: ${matched.keys}")
}

// ---- 選んだものを tools/ のスクリプトに渡す

rootProject.name = "crossforge2-runtime"

// ルートのプロジェクトではなく、ターゲットの名前の付いたプロジェクトにする。Gradle はタスクの前回の出力をプロジェクトの名前で覚えるので、
// 全ターゲットが同じ名前だと、別のターゲットを挟んだあとに、消したクラスが build/<ターゲット> と JAR に残る
include("crossforge2-runtime-$target")
project(":crossforge2-runtime-$target").apply {
    projectDir = file("platform")
    buildFileName = "../tools/${rule("toolchain")}.gradle.kts"
}

gradle.extra["target"] = target
gradle.extra["loaderVersion"] = table.getTable("targets")!!.getTable(listOf(target))!!.getString("version")!!
gradle.extra["rule"] = ::rule
// 修正版（26.1 に対する 26.1.1）が別のターゲットなら、前提MODは修正版を受け入れない
gradle.extra["patched"] = ids.any { it.substringAfter("-").startsWith("$minecraft.") }
gradle.extra["sources"] = listOf("minecraft", rule("platform")).flatMap { root ->
    file("platform/$root").listFiles { file -> file.isDirectory }!!.filter { contains(it.name) }
}

// -Pmod の MOD が前提にする MOD のフォルダ。検査では、その JAR も一緒に入れる
// shortcut: 前提の MOD がさらに前提にするものは見ない。そういう MOD を作ったら、たどるようにする
gradle.extra["testedDependencies"] = providers.gradleProperty("mod").orNull?.let { file("../mods/$it") }?.let { mod ->
    Toml.parse(mod.resolve("crossforge.toml").toPath()).getTable("dependencies")?.let { all -> all.keySet().map { mod.resolve(all.getTable(it)!!.getString("project")!!) } }
}.orEmpty()

// API、SPI、共通ランタイムはルートのビルドのソースをそのまま使う
includeBuild("..")
