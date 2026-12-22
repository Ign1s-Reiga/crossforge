plugins {
    alias(libs.plugins.moddevgradle)
    `maven-publish`
}

extra["target"] = "neoforge-26.2"
extra["optionalTckResults"] = listOf("modern.json")
apply(from = "../runtime.gradle.kts")

java {
    toolchain.languageVersion = libs.versions.java.neoforge262.map(JavaLanguageVersion::of)
}

neoForge {
    version = libs.versions.neoforge262.get()
    runs {
        // 開発中のクラスは載せず、利用者と同じように mods フォルダの JAR だけを読み込ませる
        for (name in listOf("tckFirstRun", "tckAfterRestart", "tckNetworkServer")) {
            create(name) {
                server()
                gameDirectory = layout.buildDirectory.dir("tck/server")
                loadedMods = setOf()
                systemProperty("crossforge.strict", (name == "tckAfterRestart").toString())
            }
        }
        // tckCompat。1 回目は API 1 の前提MODと並べて保存し、2 回目は API 2 だけで読む
        for ((name, mode) in listOf("tckCompatSave" to "save", "tckCompatLoad" to "load")) {
            create(name) {
                server()
                gameDirectory = layout.buildDirectory.dir("tck/compat")
                loadedMods = setOf()
                systemProperty("crossforge.tck.compat", mode)
            }
        }
        create("tckNetworkClient") {
            client()
            gameDirectory = layout.buildDirectory.dir("tck/client")
            loadedMods = setOf()
            programArguments.addAll("--username", "TckPlayer", "--quickPlayMultiplayer", "127.0.0.1:25599")
        }
    }
}

// 開発時の名前がそのまま実行時の名前なので、JAR の変換は要らない
for (name in listOf("prepareTck", "prepareTckClient", "prepareTckCompatSave", "prepareTckCompatLoad")) {
    tasks.named<Sync>(name) {
        into("mods") { from(tasks.jar, tasks.named("tckJar")) }
    }
}

publishing {
    publications {
        create<MavenPublication>("maven") {
            artifact(tasks.jar)
        }
    }
}
