plugins {
    alias(libs.plugins.moddevgradle)
    `maven-publish`
}

extra["target"] = "neoforge-1.21.1"
apply(from = "../runtime.gradle.kts")

java {
    toolchain.languageVersion = libs.versions.java.neoforge1211.map(JavaLanguageVersion::of)
}

// 1.20.5 以降の NeoForge は、開発時の名前がそのまま実行時の名前なので、JAR の変換は要らない
neoForge {
    version = libs.versions.neoforge1211.get()
}

publishing {
    publications {
        create<MavenPublication>("maven") {
            artifact(tasks.jar)
        }
    }
}
