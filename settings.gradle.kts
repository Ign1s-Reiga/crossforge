plugins {
    // 足りない JDK を toolchain 経由で取得する。settings ではバージョンカタログを参照できないため、版を直接書く
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}

dependencyResolutionManagement {
    repositories {
        mavenCentral()
    }
}

rootProject.name = "crossforge"

// モジュールはフォルダで分類するが、Gradle 上のプロジェクト名は平坦にする（:crossforge2-core など）
fun module(dir: String, name: String) {
    include(name)
    project(":$name").projectDir = file("$dir/$name")
}

// MOD が依存する API。Java 21、Minecraft 依存なし
module("api", "crossforge2-core")
module("api", "crossforge2-item-data")
module("api", "crossforge2-events")
module("api", "crossforge2-registry")
module("api", "crossforge2-fluids")
module("api", "crossforge2-block-entity")
module("api", "crossforge2-structures")
module("api", "crossforge2-screens")
module("api", "crossforge2-entities")
module("api", "crossforge2-mobs")
module("api", "crossforge2-gear")
module("api", "crossforge2-projectiles")
module("api", "crossforge2-equipment")
module("api", "crossforge2-enchantments")
module("api", "crossforge2-loot")
module("api", "crossforge2-recipes")
module("api", "crossforge2-content")
module("api", "crossforge2-networking")
module("api", "crossforge2-modern")
module("api", "crossforge2-world-data")
module("api", "crossforge2-values")

// backend が実装する契約。Java 21、Minecraft 依存なし
module("spi", "crossforge2-spi")

// 全 backend 共通のランタイム実装。Java 21、Minecraft 依存なし
module("runtime", "crossforge2-runtime-common")

// 前提MODに入れる、外のライブラリ
module("lib", "crossforge2-jvmdg")

// ビルド時だけ動くツール
module("tooling", "crossforge-project")
module("tooling", "crossforge-cli")
module("tooling", "crossforge-generators")
module("tooling", "crossforge-verifier")
module("tooling", "crossforge-downgrader")
module("tooling", "crossforge-capability-db")
module("tooling", "crossforge-content-db")
module("tooling", "crossforge-xref")
module("tooling", "crossforge-verify")

// 適合性テスト。テストMOD（examples/example-mod）は CLI でビルドするので、ここには含めない
module("testkit", "crossforge2-tck")

// mods/ は、この PC だけで使う検査用の MOD を置くフォルダ（リポジトリには入れない）。あれば、その検査の手順を足す。MOD 自身は CLI でビルドするので、ここには含めない
file("mods").listFiles()?.filter { it.resolve("${it.name}-tck").isDirectory }?.forEach { module("mods/${it.name}", "${it.name}-tck") }

// ターゲット別ランタイム（crossforge2-runtime-neoforge-26.2 など）は、runtime/ の別の Gradle ビルドで作る。
// 1 回の起動で 1 ターゲットだけを選ぶので、ここには含めない（設計書 25 章）。
