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
module("api", "crossforge2-content")
module("api", "crossforge2-networking")
module("api", "crossforge2-modern")

// backend が実装する契約。Java 21、Minecraft 依存なし
module("spi", "crossforge2-spi")

// 全 backend 共通のランタイム実装。Java 21、Minecraft 依存なし
module("runtime", "crossforge2-runtime-common")

// ビルド時だけ動くツール
module("tooling", "crossforge-project")
module("tooling", "crossforge-cli")
module("tooling", "crossforge-generators")
module("tooling", "crossforge-verifier")
module("tooling", "crossforge-capability-db")
module("tooling", "crossforge-content-db")
module("tooling", "crossforge-xref")

// 適合性テスト。テストMOD（examples/example-mod）は CLI でビルドするので、ここには含めない
module("testkit", "crossforge2-tck")

// runtime/ のターゲット別ランタイム（crossforge2-runtime-neoforge-26.2 など）は
// それぞれ独立した Gradle ビルドにするため、ここには含めない（設計書 10 章）。
