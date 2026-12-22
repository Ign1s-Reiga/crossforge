plugins {
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}

dependencyResolutionManagement {
    versionCatalogs {
        create("libs") {
            from(files("../../gradle/libs.versions.toml"))
        }
    }
}

rootProject.name = "crossforge2-runtime-neoforge-26.2"

// API、SPI、共通ランタイムはルートのビルドのソースをそのまま使う
includeBuild("../..")
