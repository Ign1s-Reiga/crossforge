plugins {
    alias(libs.plugins.moddevgradle.legacyforge)
    `maven-publish`
}

extra["target"] = "forge-1.19.2"
extra["optionalTckResults"] = listOf("modern.json")
extra["forgeVersion"] = libs.versions.forge1192.get()
apply(from = "../runtime.gradle.kts")

java {
    toolchain.languageVersion = libs.versions.java.forge1192.map(JavaLanguageVersion::of)
}

legacyForge {
    version = libs.versions.forge1192.get()
    runs {
        // 通信の適合性テストのクライアントは、開発環境で、名前を変換していない JAR を読み込む。サーバーは forge-server.gradle.kts
        create("tckNetworkClient") {
            client()
            gameDirectory = layout.buildDirectory.dir("tck/client")
            loadedMods = setOf()
            programArguments.addAll("--username", "TckPlayer", "--server", "127.0.0.1", "--port", "25599")
        }
    }
}

// reobfuscate は、変換した JAR をソースセットの ApiElements と RuntimeElements に足す。TCK の JAR はどこにも公開しないので、空の入れ物を用意する
for (name in listOf("tckApiElements", "tckRuntimeElements")) {
    configurations.create(name) {
        isCanBeConsumed = true
        isCanBeResolved = false
    }
}
val reobfTckJar = obfuscation.reobfuscate(tasks.named<Jar>("tckJar"), sourceSets["tck"])
tasks.named<Sync>("prepareTck") {
    into("mods") { from(tasks.named("reobfJar"), reobfTckJar) }
}
// 1.19 の FML の開発環境は、ModDevGradle が渡す空の MOD_CLASSES を空のパスとして読み、起動の途中で止まる。
// ランタイムと TCK の JAR を MOD_CLASSES で渡す（mods フォルダには、runtime.gradle.kts が置く例の MOD だけがある）
tasks.withType<net.neoforged.moddevgradle.internal.RunGameTask>().matching { it.name == "runTckNetworkClient" }.configureEach {
    val runtimeJar = tasks.jar.flatMap { it.archiveFile }
    val tckJar = tasks.named<Jar>("tckJar").flatMap { it.archiveFile }
    dependsOn(tasks.jar, "tckJar")
    environmentProperty.put("MOD_CLASSES", runtimeJar.zip(tckJar) { runtime, tck ->
        "crossforge2%%${runtime.asFile}${File.pathSeparator}crossforge2_tck%%${tck.asFile}"
    })
}
apply(from = "../forge-server.gradle.kts")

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
