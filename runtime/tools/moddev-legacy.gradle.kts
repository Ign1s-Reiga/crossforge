// 道具の規則が moddev-legacy のターゲット（NeoForge 1.20.1）。ModDevGradle の legacyforge で開発環境を用意し、配る JAR の名前を SRG に変換する。
plugins {
    alias(libs.plugins.moddevgradle.legacyforge)
    `maven-publish`
}

apply(from = "../tools/common.gradle.kts")
extra["forgeGroup"] = "net.neoforged"
apply(from = "../tools/server.gradle.kts")

legacyForge {
    enable {
        neoForgeVersion = "${(gradle.extra["target"] as String).substringAfter("-")}-${gradle.extra["loaderVersion"]}"
    }
    runs {
        // 通信の適合性テストのクライアントは、開発環境で、名前を変換していない JAR を読み込む。サーバーは server.gradle.kts
        create("tckNetworkClient") {
            client()
            gameDirectory = layout.buildDirectory.dir("tck/client")
            loadedMods = setOf()
            programArguments.addAll("--username", "TckPlayer", "--quickPlayMultiplayer", "127.0.0.1:${providers.gradleProperty("tckPort").get()}")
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
// FML は、ModDevGradle が渡す空の MOD_CLASSES を空のパスとして読み、起動の途中で止まる。
// ランタイムと TCK の JAR を MOD_CLASSES で渡す（mods フォルダには、common.gradle.kts が置く例の MOD だけがある）
tasks.withType<net.neoforged.moddevgradle.internal.RunGameTask>().matching { it.name == "runTckNetworkClient" }.configureEach {
    val runtimeJar = tasks.jar.flatMap { it.archiveFile }
    val tckJar = tasks.named<Jar>("tckJar").flatMap { it.archiveFile }
    dependsOn(tasks.jar, "tckJar")
    environmentProperty.put("MOD_CLASSES", runtimeJar.zip(tckJar) { runtime, tck ->
        "crossforge2%%${runtime.asFile}${File.pathSeparator}crossforge2_tck%%${tck.asFile}"
    })
}

publishing {
    publications {
        create<MavenPublication>("maven") {
            artifact(tasks.named("reobfJar"))
        }
    }
}
