// 道具の規則が neogradle のターゲット（NeoForge 1.20.2、1.20.3、1.20.5）。ModDevGradle が使うファイルが配布されていない版だけに使う。
import java.time.Duration

plugins {
    java
    alias(libs.plugins.neogradle)
    `maven-publish`
}

apply(from = "../tools/common.gradle.kts")

// NeoGradle の道具は Java 21 で動く。クラスファイルと、起動するゲームは、ターゲットの Java に合わせる
@Suppress("UNCHECKED_CAST")
val gameJava = (gradle.extra["rule"] as (String) -> Any)("java").toString().toInt()
java.toolchain.languageVersion = JavaLanguageVersion.of(21)
tasks.withType<JavaCompile>().configureEach { options.release = gameJava }

val neoForge = "net.neoforged:neoforge:${gradle.extra["loaderVersion"]}"
dependencies { implementation(neoForge) }

// 開発中のクラスは載せず、利用者と同じように mods フォルダの JAR だけを読み込ませる。NeoGradle は、ソースセットが 1 つも無いと止まるので、空のものを渡す
subsystems.conventions.sourceSets.shouldMainSourceSetBeAutomaticallyAddedToRuns = false
val game = sourceSets.create("tckGame")
dependencies { game.implementationConfigurationName(neoForge) }

runs {
    // NeoGradle が自分で作る client なども同じ
    configureEach { modSource(game) }
    for (name in listOf("tckFirstRun", "tckAfterRestart", "tckNetworkServer")) {
        register(name) {
            run("server")
            workingDirectory(layout.buildDirectory.dir("tck/server").get())
            systemProperties.put("crossforge.strict", (name == "tckAfterRestart").toString())
        }
    }
    register("tckNetworkClient") {
        run("client")
        workingDirectory(layout.buildDirectory.dir("tck/client").get())
        arguments.addAll("--username", "TckPlayer", "--quickPlayMultiplayer", "127.0.0.1:${providers.gradleProperty("tckPort").get()}")
    }
}

tasks.withType<JavaExec>().matching { it.name.startsWith("runTck") }.configureEach {
    javaLauncher = javaToolchains.launcherFor { languageVersion = JavaLanguageVersion.of(gameJava) }
    // 手順が進まなくなっても、サーバーを残さない
    timeout = Duration.ofMinutes(10)
}

for (name in listOf("prepareTck", "prepareTckClient")) {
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
