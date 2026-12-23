plugins {
    alias(libs.plugins.moddevgradle.legacyforge)
    `maven-publish`
}

extra["target"] = "forge-1.19.2"
apply(from = "../runtime.gradle.kts")

java {
    toolchain.languageVersion = libs.versions.java.forge1192.map(JavaLanguageVersion::of)
}

legacyForge {
    version = libs.versions.forge1192.get()
}

// 1.19 の Forge は、実行時の名前（SRG）が開発時の名前と違う。配布するのは名前を変換した JAR。
// 生成した MOD のビルドが開発環境でゲームを動かすときのために、開発時の名前の JAR も classifier dev で出す
publishing {
    publications {
        create<MavenPublication>("maven") {
            artifact(tasks.named("reobfJar"))
            artifact(tasks.jar) { classifier = "dev" }
        }
    }
}
