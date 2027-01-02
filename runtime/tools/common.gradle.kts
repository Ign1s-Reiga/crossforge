// ターゲット別ランタイムに共通する設定。targets.toml とソースのフォルダは、settings.gradle.kts が読んで gradle.extra に入れる。
// 道具ごとのスクリプト（moddev.gradle.kts など）は、これを apply し、Minecraft を用意するプラグインの設定と、ゲームを起動する runTck... の
// タスク（runTckFirstRun、runTckAfterRestart、runTckNetworkServer、runTckNetworkClient）だけを自分で書く。
// 相対パスは、このフォルダではなく runtime/platform/ から数える。

import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.time.Duration
import java.util.Properties

apply(plugin = "java-library")

val target = gradle.extra["target"] as String
val loaderVersion = gradle.extra["loaderVersion"] as String
@Suppress("UNCHECKED_CAST")
val rule = gradle.extra["rule"] as (String) -> Any

layout.buildDirectory = file("../build/$target")

extensions.configure<JavaPluginExtension> {
    toolchain.languageVersion = JavaLanguageVersion.of(rule("java").toString())
}

group = "net.reiga7953"
version = Properties().apply { file("../../gradle.properties").inputStream().use(::load) }.getProperty("crossforgeVersion")

/** -Pmod=<MOD ID> で、ランタイムの代わりに mods/ の MOD を検査する。手順は、TCK の JAR に足した <MOD ID>-tck が持つ。 */
val testedMod = providers.gradleProperty("mod").orNull

val sourceSets = the<SourceSetContainer>()
val main = sourceSets["main"]
val tck = sourceSets.create("tck")

// 範囲がターゲットに合うフォルダを、すべて足す。同じクラスが 2 つあるか 1 つも無ければ、コンパイルが止まる
for (folder in gradle.extra["sources"] as List<*>) {
    for (sourceSet in listOf(main, tck)) {
        sourceSet.java.srcDir((folder as File).resolve("${sourceSet.name}/java"))
        sourceSet.resources.srcDir(folder.resolve("${sourceSet.name}/resources"))
    }
}

/** JAR に同梱する依存。プラグインが足す属性に左右されないよう、欲しい形を明示する。Java 17 より古いターゲットには、下げた組が入る。 */
fun bundledConfiguration(name: String) = configurations.create(name) {
    attributes {
        attribute(Usage.USAGE_ATTRIBUTE, objects.named(Usage.JAVA_RUNTIME))
        attribute(LibraryElements.LIBRARY_ELEMENTS_ATTRIBUTE, objects.named(LibraryElements.JAR))
        attribute(TargetJvmVersion.TARGET_JVM_VERSION_ATTRIBUTE, rule("java").toString().toInt())
    }
}

val bundled = bundledConfiguration("bundled")
val tckBundled = bundledConfiguration("tckBundled").apply { isTransitive = false }

dependencies {
    "compileOnly"("net.reiga7953:crossforge2-runtime-common")
    bundled("net.reiga7953:crossforge2-runtime-common")
    tckBundled("net.reiga7953:crossforge2-tck")
    testedMod?.let { tckBundled("net.reiga7953:$it-tck") }
}

tck.compileClasspath += main.output + main.compileClasspath + tckBundled

tasks.withType<JavaCompile>().configureEach {
    options.encoding = "UTF-8"
}

/** 最後の数字だけが違う版をすべて含む範囲。1.19.2 なら [1.19.2,1.19.3)。1.19 なら、full に 1.19.0 を渡すと [1.19,1.19.1)。 */
fun versionRange(from: String, full: String = from) = "[$from,${full.substringBeforeLast(".")}.${full.substringAfterLast(".").toInt() + 1})"

/** 修正版が別のターゲットなら true。26.1 は、26.1.1 を受け入れないように、26.1.0 とみなす。 */
val patched = gradle.extra["patched"] as Boolean

/** mcmod.info や mods.toml などのひな形に埋める値。major は、ローダーの版の 1 つ目の数字。 */
val templateValues = buildMap<String, Any> {
    put("version", version.toString())
    put("target", target)
    // TCK の MOD は、検査する MOD のあとに読み込ませる
    put("testedMod", testedMod ?: "examplemod")
    put("major", loaderVersion.split(".")[0].toInt())
    put("minor", loaderVersion.split(".")[1].toInt())
    // NeoForge の版は、Minecraft の版に番号を続けたもの。1.21.1 は 21.1.268、26.2 は 26.2.0.95、26.4.1 は 26.4.1.5
    put("loaderRange", versionRange(loaderVersion.substringBeforeLast(".").let { if (patched) it else it.replace(Regex("""^(\d+\.\d+)\.0$"""), "$1") }))
    // 生成する MOD の mods.toml と同じ
    put("minecraftRange", target.substringAfter("-").let { versionRange(it, if (patched) "$it.0" else it) })
    if (rule("metadata") in listOf("mcmod", "mods", "neoforge-mandatory-mods")) put("resourceFormat", rule("pack-format.resource"))
    if (rule("metadata") == "mods") put("dataFormat", rule("pack-format.data"))
}

listOf(main, tck).forEach { sourceSet ->
    tasks.named<ProcessResources>(sourceSet.processResourcesTaskName) {
        val values = templateValues
        inputs.properties(values)
        filesMatching(listOf("META-INF/neoforge.mods.toml", "META-INF/mods.toml", "mcmod.info", "version.properties", "pack.mcmeta", "META-INF/crossforge2-target.txt")) { expand(values) }
        if (rule("metadata") in listOf("neoforge-old-mods", "neoforge-mandatory-mods")) rename("neoforge.mods.toml", "mods.toml")
        if (rule("metadata") == "neoforge-mandatory-mods") filesMatching("META-INF/neoforge.mods.toml") { filter { it.replace("type = \"required\"", "mandatory = true") } }
        // 依存の表の名前が modId と違うと、ローダーはエラーも出さずに、その versionRange を無視する
        doLast {
            for (toml in destinationDir.resolve("META-INF").listFiles { file -> file.name.endsWith("mods.toml") }.orEmpty()) {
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
    from(bundled.elements.map { files -> files.map { zipTree(it) } }) {
        exclude("META-INF/MANIFEST.MF", "META-INF/LICENSE")
        // 共通ランタイムには、名前の対応表と Capability の表が全ターゲット分ある。読むのは自分の分だけ
        exclude { it.path.matches(Regex("crossforge2/[a-z]+/.+\\.properties")) && it.name != "$target.properties" }
    }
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
val machinesMod = file("../../testkit/test-mods/showyard/build/crossforge/showyard-1.0-$target.jar")
/** Showyard を前提にする MOD。-Pmod の検査には入れない。 */
val annexMod = file("../../testkit/test-mods/annex/build/crossforge/showyardannex-1.0-$target.jar")
/** 検査する MOD のフォルダ。ランタイムを検査するときは null。 */
val testedProject = testedMod?.let { file("../../mods/$it") }
/** その MOD を crossforge build で作った JAR。 */
fun modJar(folder: File): File {
    fun value(name: String) = Regex("""(?m)^$name = "(.+)"""").find(folder.resolve("crossforge.toml").readText())!!.groupValues[1]
    return folder.resolve("build/crossforge/${value("id")}-${value("version")}-$target.jar")
}
val testedMods = testedProject?.let {
    // machinesMod は、手順が使う MOD だけに入れる。自分のレシピも持つので、同じタグのレシピがぶつかる
    val needsMachines = it.resolve("$testedMod-tck/gradle.properties").let { file -> file.exists() && "tck.machines=true" in file.readLines() }
    // -PwithoutDependencies=true なら、前提の MOD を入れない。ローダーが、起動の前に止めることを確かめる
    @Suppress("UNCHECKED_CAST")
    val dependencies = if (providers.gradleProperty("withoutDependencies").orNull == "true") listOf() else gradle.extra["testedDependencies"] as List<File>
    (listOf(it) + dependencies).map(::modJar) + if (needsMachines) listOf(machinesMod) else listOf()
} ?: listOf(exampleMod, machinesMod, annexMod)
val expectedResults = testedProject?.resolve("$testedMod-tck/expected") ?: file("../../testkit/crossforge2-tck/expected")

/** tck のあとに付けて動かすと、同じワールドを、検査用の MOD を外して 1 回だけ開く。 */
val removedMods = providers.gradleProperty("tckRemoved").orNull == "true"

val prepareTck = tasks.register<Sync>("prepareTck") {
    description = "適合性テスト用のサーバーのフォルダを作り直す"
    into(tckServer)
    into("mods") { from(if (removedMods) listOf(exampleMod) else testedMods) }
    if (removedMods) {
        preserve {
            include("**")
            exclude("mods/**")
        }
    }
    // 前回のワールドが残っていると、1 回目の起動が再起動後の確認になってしまう
    outputs.upToDateWhen { false }
    val eula = providers.gradleProperty("eula")
    doFirst { requireServerInputs(eula.orNull, *testedMods.toTypedArray()) }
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
    // white-list は、26.4 で既定が true に変わった
    server.resolve("server.properties").writeText(
        "server-ip=127.0.0.1\nserver-port=${providers.gradleProperty("tckPort").get()}\nonline-mode=false\nlevel-type=${if (soaking && testedMod == null) "default" else "flat"}\nlevel-seed=7953\nspawn-protection=0\nmax-tick-time=-1\nwhite-list=false\n" +
            // 平らな世界にはスライムが湧き、プレイヤーを押したり、右クリックを遮ったりする
            "spawn-monsters=false\n" +
            // 1.21.2 からは、誰もいないまま 1200 tick たつと、サーバーが止まって手順が進まなくなる
            "pause-when-empty-seconds=0\n")
}

tasks.register("tck") {
    group = "verification"
    description = "適合性テストを実行する。-Peula=true が必要"
    dependsOn("runTckAfterRestart")
    val names = if (removedMods) listOf("removed.json") else listOf("first-run.json", "after-restart.json") + if (testedMod == null) listOf("modern.json", "machines.json", "machines-after-restart.json",
        "fluids.json", "fluids-after-restart.json", "living.json", "living-after-restart.json", "nature.json", "nature-after-restart.json",
        "mobs.json", "mobs-after-restart.json", "gear.json", "gear-after-restart.json",
        "plants.json", "plants-after-restart.json", "projectiles.json", "projectiles-after-restart.json",
        "equipment.json", "equipment-after-restart.json", "loot.json", "enchantments.json", "enchantments-after-restart.json") else listOf()
    doLast { compareTckResults(tckServer, *names.toTypedArray()) }
}

// Showyard か、-Pmod の MOD を長く動かす。1 時間分の tick を、待たずに続けて進める。Showyard の世界だけは普通の地形で、鉱石と草花の生成も見る
val soaking = gradle.startParameter.taskNames.any { it.endsWith("tckSoak") }
tasks.register("tckSoak") {
    group = "verification"
    description = "Showyard か、-Pmod の MOD を 72,000 tick 動かす。-Peula=true が必要"
    dependsOn("runTckFirstRun")
    doLast { compareTckResults(tckServer, "soak.json") }
}

/** 観測結果を、期待値と 1 文字ずつ比べる。期待値は全ターゲット共通で、Capability で説明できる差があるものだけ、ターゲットの名前のフォルダにある。 */
fun compareTckResults(server: Provider<Directory>, vararg names: String) {
    for (name in names) {
        val actual = server.get().file("tck-results/$name").asFile
        val expected = listOf("$target/$name", name).map(expectedResults::resolve).first(File::exists)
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
fun carryover(version: String) = file("../../testkit/test-mods/carryover-$version/build/crossforge/carryover-1.0-$target.jar")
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
    into("mods") { from(testedMods) }
    outputs.upToDateWhen { false }
    doLast {
        // 音を鳴らさず、初回の案内や、窓が裏に回ったときの一時停止で止まらないようにする。
        // 画面の大きさは、108 枠の画面が収まり、右上のお知らせと重ならないもの
        tckClient.get().asFile.resolve("options.txt").writeText(listOf("soundCategory_master:0.0", "pauseOnLostFocus:false",
            "onboardAccessibility:false", "skipMultiplayerWarning:true", "tutorialStep:none", "fullscreen:false", "guiScale:2").joinToString("\n", postfix = "\n"))
        // ローダーの起動画面は使わない。NeoForge の 1.20.1 から 1.20.4 は、CPU が混んでいると、使用量の文字ができる前に描いて落ちる
        tckClient.get().file("config/fml.toml").asFile.apply { parentFile.mkdirs() }.writeText("earlyWindowControl = false\n")
    }
}

tasks.register("tckNetwork") {
    group = "verification"
    description = "実際のクライアントを接続して、通信の適合性テストを実行する。-Peula=true が必要。ウィンドウが開く"
    dependsOn("runTckNetworkServer")
    doLast {
        compareTckResults(tckServer, "network.json", *(if (testedMod == null) arrayOf("network-fluids.json", "living-network.json", "nature-network.json", "mobs-network.json", "gear-network.json", "projectiles-network.json", "equipment-network.json") else arrayOf()))
        // 見た目が欠けていても、ゲームは模様を替えて動き続ける
        val problems = tckClient.get().file("logs/latest.log").asFile.readLines().filter {
            ("/WARN]" in it || "/ERROR]" in it) && (testedMod?.let { id -> listOf(id) } ?: listOf("examplemod", "showyard")).any { id -> "$id:" in it }
        }
        if (problems.isNotEmpty()) {
            throw GradleException("クライアントが、検査用の MOD の見た目を読めませんでした。\n" + problems.joinToString("\n"))
        }
    }
}

var clientGradle: Process? = null
tasks.register("stopTckNetworkClient") {
    description = "サーバーが失敗したら、クライアントの Gradle を止める。残ると、次の検査のファイルを書き替えたり、次のサーバーにつないだりする"
    onlyIf("サーバーが失敗した") { tasks.getByName("runTckNetworkServer").state.failure != null }
    doLast { clientGradle?.destroy() }
}

tasks.matching { it.name == "runTckNetworkServer" }.configureEach {
    this as JavaExec
    finalizedBy("stopTckNetworkClient")
    dependsOn(prepareTck)
    // tck と一緒に指定したら、その続きのワールドを使う
    mustRunAfter("runTckAfterRestart")
    outputs.upToDateWhen { false }
    timeout = Duration.ofMinutes(10)
    systemProperty("crossforge.tck.network", true)
    // 別のターゲットを同時に動かしているときは、Gradle の作業フォルダも分けてある。クライアントにも同じものを使わせる
    val cacheDir = gradle.startParameter.projectCacheDir?.let { listOf("--project-cache-dir", it.path) }.orEmpty()
    val command = listOf(File(System.getProperty("java.home"), "bin/java").path, "-cp", file("../../gradle/wrapper/gradle-wrapper.jar").path,
        "org.gradle.wrapper.GradleWrapperMain", "-p", rootDir.path, "-Ptarget=$target", "-PtckPort=${providers.gradleProperty("tckPort").get()}", "runTckNetworkClient", "--console=plain") +
            testedMod?.let { listOf("-Pmod=$it") }.orEmpty() + cacheDir
    val log = layout.buildDirectory.file("tck/client.log")
    doFirst {
        // tck の続きで動かすと、前のサーバーのログが残っている。クライアントがそれを読んで、準備が済む前につながないようにする
        tckServer.get().file("logs/latest.log").asFile.takeIf(File::exists)?.let {
            Files.move(it.toPath(), it.resolveSibling("before-network.log").toPath(), StandardCopyOption.REPLACE_EXISTING)
        }
        clientGradle = ProcessBuilder(command).redirectErrorStream(true).redirectOutput(log.get().asFile).start()
        println("クライアントを起動します。ログ: ${log.get()}")
    }
}
// ForgeGradle は、名前のあとに ForForge を付ける。Gradle は、名前の前の部分だけでもタスクを見つける
tasks.matching { it.name.startsWith("runTckNetworkClient") }.configureEach {
    this as JavaExec
    dependsOn("prepareTckClient")
    // 止め損ねても、クライアントを残さない。違うターゲットを同時に動かすと、起動だけで 1 分以上かかる
    timeout = Duration.ofMinutes(10)
    // LWJGL は、版の名前だけで分けた共通のフォルダに DLL を取り出す。26.3 と 26.4 は、同じ版の名前で中身が違う。同時に動かすと、使用中の DLL を書き替えようとして止まる
    systemProperty("org.lwjgl.system.SharedLibraryExtractPath", temporaryDir.path)
    // サーバーは準備が終わる前から接続を受け付け、すぐに切断する。クライアントはつなぎ直さないので、先に準備を待つ
    val serverLog = tckServer.map { it.file("logs/latest.log").asFile }
    doFirst {
        while (!serverLog.get().exists() || "Done (" !in serverLog.get().readText()) Thread.sleep(500)
    }
}

// 道具ごとのスクリプトで定義するサーバーの起動タスクに、順序を付ける
tasks.matching { it.name == "runTckFirstRun" }.configureEach {
    this as JavaExec
    enabled = !removedMods
    dependsOn(prepareTck)
    if (soaking) {
        systemProperty("crossforge.tck.soak", 72000)
        timeout = Duration.ofMinutes(30)
    }
    outputs.upToDateWhen { false }
}
tasks.matching { it.name == "runTckAfterRestart" }.configureEach {
    this as JavaExec
    dependsOn("runTckFirstRun")
    if (removedMods) {
        systemProperty("crossforge.tck.removed", true)
        // 1.12.2 の Forge は、登録したものが減ったワールドを開くとき、返事を待って止まる
        systemProperty("fml.queryResult", "confirm")
    }
    outputs.upToDateWhen { false }
}
