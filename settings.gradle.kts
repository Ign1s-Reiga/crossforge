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

// モジュールはフォルダで分類するが、Gradle 上のプロジェクト名は平坦にする（:crossforge-core など）
fun module(dir: String, name: String) {
    include(name)
    project(":$name").projectDir = file("$dir/$name")
}

// MOD が依存する API。Java 8、Minecraft 依存なし
module("api", "crossforge-core")
module("api", "crossforge-item-data")
module("api", "crossforge-events")
module("api", "crossforge-registry")
module("api", "crossforge-content")

// backend が実装する契約。Java 8、Minecraft 依存なし
module("spi", "crossforge-spi")

// 両 backend 共通のランタイム実装。Java 8、Minecraft 依存なし
module("runtime", "crossforge-runtime-common")

// ビルド時だけ動くツール
module("tooling", "crossforge-project")
module("tooling", "crossforge-cli")
module("tooling", "crossforge-generators")
module("tooling", "crossforge-verifier")
module("tooling", "crossforge-capability-db")
module("tooling", "crossforge-content-db")

// 適合性テストとテストMOD
module("testkit", "crossforge-tck")

// 暫定: API の形が崩れていないかを確かめるため、テストMODの共通コードをこのビルドでコンパイルする。
// CLI が動くようになったら examples/example-mod は ./crossforge build でビルドする。
include("example-mod-common")
project(":example-mod-common").projectDir = file("examples/example-mod")

// runtime/crossforge-runtime-forge-1.12.2 と runtime/crossforge-runtime-neoforge-26.2 は
// それぞれ独立した Gradle ビルドにするため、ここには含めない（設計書 10 章）。
