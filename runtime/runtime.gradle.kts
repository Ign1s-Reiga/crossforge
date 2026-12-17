// ターゲット別ランタイムに共通する設定。各ビルドは extra["target"] を決めてから apply する。
// 新しいターゲットは、Minecraft を用意するプラグインの設定と、サーバーを起動する runTckFirstRun / runTckAfterRestart だけを自分で書く。

import java.util.Properties

apply(plugin = "java-library")

val target = extra["target"] as String

group = "net.reiga7953"
version = Properties().apply { file("../../gradle.properties").inputStream().use(::load) }.getProperty("crossforgeVersion")

val sourceSets = the<SourceSetContainer>()
val main = sourceSets["main"]
val tck = sourceSets.create("tck")

/** JAR に同梱する依存。プラグインが足す属性に左右されないよう、欲しい形を明示する。 */
fun bundledConfiguration(name: String) = configurations.create(name) {
    attributes {
        attribute(Usage.USAGE_ATTRIBUTE, objects.named(Usage.JAVA_RUNTIME))
        attribute(LibraryElements.LIBRARY_ELEMENTS_ATTRIBUTE, objects.named(LibraryElements.JAR))
    }
}

val bundled = bundledConfiguration("bundled")
val tckBundled = bundledConfiguration("tckBundled").apply { isTransitive = false }

dependencies {
    "compileOnly"("net.reiga7953:crossforge-runtime-common")
    bundled("net.reiga7953:crossforge-runtime-common")
    tckBundled("net.reiga7953:crossforge-tck")
}

tck.compileClasspath += main.output + main.compileClasspath + tckBundled

tasks.withType<JavaCompile>().configureEach {
    options.encoding = "UTF-8"
}

listOf(main, tck).forEach { sourceSet ->
    tasks.named<ProcessResources>(sourceSet.processResourcesTaskName) {
        val values = mapOf("version" to project.version.toString())
        inputs.properties(values)
        filesMatching(listOf("META-INF/neoforge.mods.toml", "mcmod.info")) { expand(values) }
    }
}

tasks.withType<Jar>().configureEach {
    isPreserveFileTimestamps = false
    isReproducibleFileOrder = true
    from("../../LICENSE") { into("META-INF") }
}

// 利用者が入れるファイルを 1 つにするため、API、SPI、共通ランタイムを同梱する（設計書 12 章）
tasks.named<Jar>("jar") {
    from(bundled.elements.map { files -> files.map { zipTree(it) } }) { exclude("META-INF/MANIFEST.MF", "META-INF/LICENSE") }
}

tasks.register<Jar>("tckJar") {
    archiveBaseName = "crossforge-tck-$target"
    destinationDirectory = layout.buildDirectory.dir("tck")
    from(tck.output)
    from(tckBundled.elements.map { files -> files.map { zipTree(it) } }) { exclude("META-INF/MANIFEST.MF", "META-INF/LICENSE") }
}

extensions.configure<PublishingExtension> {
    repositories {
        maven {
            name = "local"
            url = uri("../../build/maven")
        }
    }
}

// ---- 適合性テスト。dedicated server を 2 回起動し、観測結果を testkit/crossforge-tck/expected と比べる

val tckServer = layout.buildDirectory.dir("tck/server")
val exampleMod = file("../../examples/example-mod/build/crossforge/examplemod-1.0-$target.jar")

val prepareTck = tasks.register<Sync>("prepareTck") {
    description = "適合性テスト用のサーバーのフォルダを作り直す"
    into(tckServer)
    into("mods") { from(exampleMod) }
    // 前回のワールドが残っていると、1 回目の起動が再起動後の確認になってしまう
    outputs.upToDateWhen { false }
    val eula = providers.gradleProperty("eula")
    doFirst {
        if (eula.orNull != "true") {
            throw GradleException("サーバーを起動するには Minecraft EULA (https://aka.ms/MinecraftEULA) への同意が必要です。同意する場合は -Peula=true を付けてください")
        }
        if (!exampleMod.exists()) {
            throw GradleException("$exampleMod がありません。先に crossforge build でテストMODをビルドしてください")
        }
    }
    doLast {
        val server = tckServer.get().asFile
        server.resolve("eula.txt").writeText("eula=true\n")
        server.resolve("server.properties").writeText(
            "server-ip=127.0.0.1\nserver-port=25599\nonline-mode=false\nlevel-type=flat\nspawn-protection=0\nmax-tick-time=-1\n")
    }
}

tasks.register("tck") {
    group = "verification"
    description = "適合性テストを実行する。-Peula=true が必要"
    dependsOn("runTckAfterRestart")
    val expected = file("../../testkit/crossforge-tck/expected")
    val results = tckServer.map { it.dir("tck-results") }
    doLast {
        for (name in listOf("first-run.json", "after-restart.json")) {
            val actual = results.get().file(name).asFile
            if (!actual.exists()) {
                throw GradleException("$name が出力されていません。サーバーのログを確認してください: ${tckServer.get()}/logs")
            }
            if (actual.readText() != expected.resolve(name).readText()) {
                throw GradleException("$name が期待値と一致しません。\n--- 観測結果\n${actual.readText()}--- 期待値\n${expected.resolve(name).readText()}")
            }
        }
        println("適合性テストに合格しました: $target")
    }
}

// それぞれのビルドで定義するサーバーの起動タスクに、順序を付ける
tasks.matching { it.name == "runTckFirstRun" }.configureEach {
    dependsOn(prepareTck)
    outputs.upToDateWhen { false }
}
tasks.matching { it.name == "runTckAfterRestart" }.configureEach {
    dependsOn("runTckFirstRun")
    outputs.upToDateWhen { false }
}
