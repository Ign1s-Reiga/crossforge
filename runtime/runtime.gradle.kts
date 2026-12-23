// ターゲット別ランタイムに共通する設定。各ビルドは extra["target"] を決めてから apply する。
// 新しいターゲットは、Minecraft を用意するプラグインの設定と、ゲームを起動する runTck... のタスク（runTckFirstRun、runTckAfterRestart、
// runTckNetworkServer、runTckNetworkClient）だけを自分で書く。

import java.time.Duration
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
    "compileOnly"("net.reiga7953:crossforge2-runtime-common")
    bundled("net.reiga7953:crossforge2-runtime-common")
    tckBundled("net.reiga7953:crossforge2-tck")
}

tck.compileClasspath += main.output + main.compileClasspath + tckBundled

tasks.withType<JavaCompile>().configureEach {
    options.encoding = "UTF-8"
}

listOf(main, tck).forEach { sourceSet ->
    tasks.named<ProcessResources>(sourceSet.processResourcesTaskName) {
        val values = mapOf("version" to project.version.toString())
        inputs.properties(values)
        filesMatching(listOf("META-INF/neoforge.mods.toml", "META-INF/mods.toml")) { expand(values) }
        // 依存の表の名前が modId と違うと、ローダーはエラーも出さずに、その versionRange を無視する
        doLast {
            for (toml in destinationDir.resolve("META-INF").listFiles { file -> file.name.endsWith("mods.toml") }!!) {
                val text = toml.readText()
                val modId = Regex("""\[\[mods]]\s+modId = "(\w+)"""").find(text)!!.groupValues[1]
                Regex("""\[\[dependencies\.(\w+)]]""").findAll(text).map { it.groupValues[1] }.firstOrNull { it != modId }?.let {
                    throw GradleException("${toml.name} の [[dependencies.$it]] が、この MOD の ID の $modId と違います。[[dependencies.$modId]] に直してください")
                }
            }
        }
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
    archiveBaseName = "crossforge2-tck-$target"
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

// ---- 適合性テスト。dedicated server を 2 回起動し、観測結果を testkit/crossforge2-tck/expected と比べる

val tckServer = layout.buildDirectory.dir("tck/server")
val exampleMod = file("../../examples/example-mod/build/crossforge/examplemod-1.0-$target.jar")

val prepareTck = tasks.register<Sync>("prepareTck") {
    description = "適合性テスト用のサーバーのフォルダを作り直す"
    into(tckServer)
    into("mods") { from(exampleMod) }
    // 前回のワールドが残っていると、1 回目の起動が再起動後の確認になってしまう
    outputs.upToDateWhen { false }
    val eula = providers.gradleProperty("eula")
    doFirst { requireServerInputs(eula.orNull, exampleMod) }
    doLast { writeServerFiles(tckServer.get().asFile) }
}

/** サーバーを起動してよいことと、入れる MOD があることを確かめる。 */
fun requireServerInputs(eula: String?, vararg jars: File) {
    if (eula != "true") {
        throw GradleException("サーバーを起動するには Minecraft EULA (https://aka.ms/MinecraftEULA) への同意が必要です。同意する場合は -Peula=true を付けてください")
    }
    for (jar in jars) {
        if (!jar.exists()) {
            throw GradleException("$jar がありません。先に crossforge build で、その MOD をビルドしてください")
        }
    }
}

fun writeServerFiles(server: File) {
    server.resolve("eula.txt").writeText("eula=true\n")
    server.resolve("server.properties").writeText(
        "server-ip=127.0.0.1\nserver-port=25599\nonline-mode=false\nlevel-type=flat\nspawn-protection=0\nmax-tick-time=-1\n")
}

tasks.register("tck") {
    group = "verification"
    description = "適合性テストを実行する。-Peula=true が必要"
    dependsOn("runTckAfterRestart")
    // 一部のターゲットだけが提供する機能の結果は、提供するビルドが extra で指定する。ここの extra はタスクのものなので、project から読む
    val optional = (if (project.extra.has("optionalTckResults")) project.extra["optionalTckResults"] else listOf<String>()) as List<*>
    doLast { compareTckResults(tckServer, "first-run.json", "after-restart.json", *optional.map { it.toString() }.toTypedArray()) }
}

/** 観測結果を、全ターゲット共通の期待値と 1 文字ずつ比べる。 */
fun compareTckResults(server: Provider<Directory>, vararg names: String) {
    for (name in names) {
        val actual = server.get().file("tck-results/$name").asFile
        val expected = file("../../testkit/crossforge2-tck/expected/$name")
        if (!actual.exists()) {
            throw GradleException("$name が出力されていません。サーバーのログを確認してください: ${server.get()}/logs")
        }
        if (actual.readText() != expected.readText()) {
            throw GradleException("$name が期待値と一致しません。\n--- 観測結果\n${actual.readText()}--- 期待値\n${expected.readText()}")
        }
    }
    println("適合性テストに合格しました: $target")
}

// ---- API 1 との混在と、API 1 で保存したデータの引き継ぎ（設計書 24 章）。同じワールドでサーバーを 2 回起動する。
// -Papi1 に、v1.1.x のタグで作った API 1 の配布物を展開したフォルダを渡す。検査用の MOD は、先に両方の CLI でビルドしておく

val tckCompat = layout.buildDirectory.dir("tck/compat")
fun carryover(version: String) = file("../../testkit/crossforge2-tck/compat/carryover-$version/build/crossforge/carryover-1.0-$target.jar")
val api1Runtime = providers.gradleProperty("api1").map { file(it).resolve("runtime/crossforge-runtime-$target-1.1.0.jar") }

tasks.register<Sync>("prepareTckCompatSave") {
    description = "API 1 と API 2 の前提MODを並べ、API 1 版の検査用 MOD を入れたサーバーのフォルダを作り直す"
    into(tckCompat)
    into("mods") { from(exampleMod, carryover("v1"), api1Runtime.orElse(file("missing-api1"))) }
    outputs.upToDateWhen { false }
    val eula = providers.gradleProperty("eula")
    val api1 = api1Runtime.orNull
    doFirst {
        if (api1 == null) {
            throw GradleException("-Papi1 に、v1.1.x のタグで作った API 1 の配布物を展開したフォルダを指定してください")
        }
        requireServerInputs(eula.orNull, exampleMod, carryover("v1"), carryover("v2"), api1)
    }
    doLast { writeServerFiles(tckCompat.get().asFile) }
}

tasks.register<Sync>("prepareTckCompatLoad") {
    description = "前提MODを API 2 だけにし、検査用の MOD を API 2 版に替える。ワールドは残す"
    into(tckCompat)
    into("mods") { from(exampleMod, carryover("v2")) }
    preserve {
        include("**")
        exclude("mods/**")
    }
    outputs.upToDateWhen { false }
}

tasks.register("tckCompat") {
    group = "verification"
    description = "API 1 との混在と、API 1 で保存したデータの引き継ぎを確かめる。-Peula=true と -Papi1 が必要"
    dependsOn("runTckCompatLoad")
    doLast { compareTckResults(tckCompat, "compat-save.json", "compat-load.json") }
}

tasks.matching { it.name == "runTckCompatSave" }.configureEach {
    dependsOn("prepareTckCompatSave")
    outputs.upToDateWhen { false }
}
tasks.matching { it.name == "prepareTckCompatLoad" }.configureEach {
    dependsOn("runTckCompatSave")
}
tasks.matching { it.name == "runTckCompatLoad" }.configureEach {
    dependsOn("prepareTckCompatLoad")
    outputs.upToDateWhen { false }
}

// ---- 通信の適合性テスト。サーバーが動いている間に、別の Gradle で起動したクライアントを接続させる。画面が要る

val tckClient = layout.buildDirectory.dir("tck/client")

tasks.register<Sync>("prepareTckClient") {
    description = "通信の適合性テスト用のクライアントのフォルダを作り直す"
    into(tckClient)
    into("mods") { from(exampleMod) }
    outputs.upToDateWhen { false }
    doLast {
        // 音を鳴らさず、初回の案内や、窓が裏に回ったときの一時停止で止まらないようにする
        tckClient.get().asFile.resolve("options.txt").writeText(listOf("soundCategory_master:0.0", "pauseOnLostFocus:false",
            "onboardAccessibility:false", "skipMultiplayerWarning:true", "tutorialStep:none", "fullscreen:false").joinToString("\n", postfix = "\n"))
    }
}

tasks.register("tckNetwork") {
    group = "verification"
    description = "実際のクライアントを接続して、通信の適合性テストを実行する。-Peula=true が必要。ウィンドウが開く"
    dependsOn("runTckNetworkServer")
    doLast { compareTckResults(tckServer, "network.json") }
}

tasks.matching { it.name == "runTckNetworkServer" }.configureEach {
    this as JavaExec
    dependsOn(prepareTck)
    outputs.upToDateWhen { false }
    timeout = Duration.ofMinutes(3)
    systemProperty("crossforge.tck.network", true)
    val command = listOf(File(System.getProperty("java.home"), "bin/java").path, "-cp", file("../../gradle/wrapper/gradle-wrapper.jar").path,
        "org.gradle.wrapper.GradleWrapperMain", "-p", projectDir.path, "runTckNetworkClient", "--console=plain")
    val log = layout.buildDirectory.file("tck/client.log")
    doFirst {
        ProcessBuilder(command).redirectErrorStream(true).redirectOutput(log.get().asFile).start()
        println("クライアントを起動します。ログ: ${log.get()}")
    }
}
tasks.matching { it.name == "runTckNetworkClient" }.configureEach {
    this as JavaExec
    dependsOn("prepareTckClient")
    // サーバーが先に失敗しても、クライアントを残さない
    timeout = Duration.ofMinutes(3)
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
