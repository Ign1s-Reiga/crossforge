import net.minecraftforge.gradle.MinecraftDependency

// 道具の規則が forgegradle のターゲット（Forge）。ForgeGradle で開発環境を用意する。
// 1.20.4 までは、配る JAR の名前を、Renamer で実行時の名前（SRG）に変換する（rules.reobf）。1.20.6 からは、実行時の名前も Mojang の名前。
plugins {
    java
    alias(libs.plugins.forgegradle)
    alias(libs.plugins.forge.renamer)
    `maven-publish`
}

apply(from = "../tools/common.gradle.kts")
extra["forgeGroup"] = "net.minecraftforge"
apply(from = "../tools/server.gradle.kts")

val target = gradle.extra["target"] as String
val minecraftVersion = target.substringAfter("-")
val forgeModule = "net.minecraftforge:forge:$minecraftVersion-${gradle.extra["loaderVersion"]}"

repositories {
    // サーバーのインストーラーは、Mavenizer が作る Forge には入っていない
    minecraft.mavenizer(this).content { notForConfigurations("forgeInstaller") }
    maven(fg.forgeMaven)
    maven(fg.minecraftLibsMaven)
    mavenCentral()
}

// Mavenizer は、Minecraft の版の一覧が 1 時間より古いと取り直すので、--offline だけでは止まる
if (gradle.startParameter.isOffline) minecraft.mavenizerArguments.add("--cache-only")

// コンパイルに使う Forge。名前の組は、rules.mappings が空なら Forge の版ごとの既定（1.17 からは Mojang の名前）。
// 1 つ目の引数は作業ファイルの名前。.gradle/mavenizer は全ターゲットで 1 つなので、同時に動かしても重ならないようにする
@Suppress("UNCHECKED_CAST")
val rule = gradle.extra["rule"] as (String) -> Any
val names = rule("mappings") as String
if (names.isNotEmpty()) minecraft.mappings(names.substringBefore(':'), names.substringAfter(':'))
val forge = minecraft.dependency(target, forgeModule)
dependencies {
    implementation(forge)
    if (rule("game-jopt-simple") as Boolean) components {
        for (module in listOf("accesstransformers", "modlauncher")) {
            withModule("net.minecraftforge:$module") { allVariants { withDependencies { removeAll { it.name == "jopt-simple" } } } }
        }
    }
}

val reobf = rule("reobf") as Boolean
val tckJar = tasks.named<Jar>("tckJar")
var modJar = tasks.jar.flatMap { it.archiveFile }
var tckModJar = tckJar.flatMap { it.archiveFile }
if (reobf) {
    renamer.mappings(forge.toSrg)
    // 名前を変換する前の JAR はこのビルドの中だけで使う。変換したものを、classifier の無い、配る JAR にする。
    // 引数は、逆コンパイラーのためのファイル（fernflower_abstract_parameter_names.txt）を JAR に足さないようにする
    tasks.withType<Jar>().configureEach { archiveClassifier = "dev" }
    modJar = renamer.classes("reobfJar", tasks.jar) {
        archiveClassifier = ""
        additionalArgs.add("--disable-abstract-param")
    }.flatMap { it.output }
    tckModJar = renamer.classes("reobfTckJar", tckJar) {
        archiveClassifier = ""
        additionalArgs.add("--disable-abstract-param")
        libraries.setFrom(sourceSets["tck"].compileClasspath)
    }.flatMap { it.output }
}
for (name in listOf("prepareTck", "prepareTckClient", "prepareTckCompatSave", "prepareTckCompatLoad")) {
    tasks.named<Sync>(name) {
        into("mods") { from(modJar, tckModJar) }
    }
}

publishing {
    publications {
        create<MavenPublication>("maven") {
            artifact(modJar)
        }
    }
}

// ---- 適合性テストのゲームの ModLauncher を、いまの Java 8 で動く版に替える（rules.tck-modlauncher）

val modLauncher = rule("tck-modlauncher") as String
if (modLauncher.isNotEmpty()) {
    val fixed = configurations.create("tckModLauncher") { isTransitive = false }
    dependencies { fixed("cpw.mods:modlauncher:$modLauncher") }
    val replaceModLauncher = tasks.register("replaceTckModLauncher") {
        dependsOn("installForgeServer")
        inputs.files(fixed)
        val folder = layout.buildDirectory.dir("tck/server/libraries/cpw/mods/modlauncher")
        // サーバーの JAR が、版の入ったファイルの名前で読み込むので、名前は変えずに中身だけを替える
        doLast { folder.get().asFile.walk().filter { it.extension == "jar" }.toList().forEach { inputs.files.singleFile.copyTo(it, overwrite = true) } }
    }
    for (name in listOf("runTckFirstRun", "runTckAfterRestart", "runTckNetworkServer")) {
        tasks.named(name) { dependsOn(replaceModLauncher) }
    }
    configurations.matching { it.name == "tckNetworkRuntimeClasspath" }.configureEach { resolutionStrategy.force("cpw.mods:modlauncher:$modLauncher") }
}

// ---- 通信の適合性テストのクライアント。実行時の名前の Forge を使うので、配布するのと同じ JAR を mods フォルダから読み込める。
// 依存に書くだけで、もう 1 組の Minecraft が用意され、初回に数分かかる。tckNetwork を動かすときだけ書く

if (gradle.startParameter.taskNames.any { "tckNetwork" in it || "TckNetwork" in it }) {
    val renameClient = rule("rename-client") as Boolean
    val connectAtLaunch = rule("connect-at-launch") as Boolean
    fun MinecraftDependency.configureClient() {
        if (reobf && !renameClient) mappings("srg", minecraftVersion)
        runs {
            register("client") {
                val tckPort = providers.gradleProperty("tckPort").get()
                if (connectAtLaunch) {
                    // 接続先の書き方は 1.20 で変わった。どの版も知らない引数を無視するので、両方を渡す
                    args("--username", "TckPlayer", "--server", "127.0.0.1", "--port", tckPort, "--quickPlayMultiplayer", "127.0.0.1:$tckPort")
                } else {
                    args("--username", "TckPlayer")
                    systemProperty("crossforge.tckPort", tckPort)
                }
                // このソースセットは空。渡されたフォルダが 1 つも無いと、1.19 の FML は起動の途中で止まる
                environment("MOD_CLASSES", layout.buildDirectory.dir("tck/client/mods").get().asFile.path)
                // 1.16.4 と 1.16.5 は、認証サーバーに断られると --server を無視する。つながらない先に向けると、認証の要らない実装に替わる
                for (host in listOf("auth", "account", "session", "services")) systemProperty("minecraft.api.$host.host", "http://127.0.0.1:9")
                // 1.19 の Forge は、ゲーム内テストが有効なときだけ、コマンドの引数の種類を 2 つ足す。本物のサーバーと番号がずれて、つながらない
                systemProperty("forge.enableGameTest", "false")
            }
            // Slime Launcher は、主クラスを動かす前にアセットをそろえる。どの版にもある、版を表示するだけの主クラスを渡して、取得だけをさせる
            register("assets") {
                mainClass = "io.netty.util.Version"
            }
            configureEach {
                workingDir = layout.buildDirectory.dir("tck/client")
                // Slime Launcher は、アセットをふだんの Minecraft のフォルダ（Windows は APPDATA、ほかは user.home の下）に書く。生成した MOD のビルドと同じ、Gradle のキャッシュに向ける
                val home = gradle.gradleUserHomeDir.resolve("caches/crossforge").path
                environment("APPDATA", home)
                systemProperty("user.home", home)
                // 起動役のモジュールが何も公開していない版では、Slime Launcher から主クラスを呼べない
                if ((gradle.extra["rule"] as (String) -> Any)("export-launcher") as Boolean) {
                    jvmArgs("--add-exports", "cpw.mods.bootstraplauncher/cpw.mods.bootstraplauncher=ALL-UNNAMED")
                }
            }
        }
    }

    // 設定は Closure の owner でしか受け取れない。Kotlin のラムダ（Action）で渡すと、ForgeGradle 7.0.42 は ClassCastException で止まる
    val clientForge = minecraft.dependency("$target-client", forgeModule, object : groovy.lang.Closure<Unit>(this) {
        @Suppress("unused")
        fun doCall(ignored: Any?) = (owner as MinecraftDependency).configureClient()
    })
    val clientSources = sourceSets.create("tckNetwork")
    dependencies { clientSources.implementationConfigurationName(clientForge) }
    if (renameClient) {
        val classpath = clientSources.runtimeClasspath
        // 名前の組を指定した版では、版のあとに組の名前が付く（forge-1.14.2-26.0.63-snapshot-20200514-1.16.jar）
        val forgeJar = (forgeModule.split(':').drop(1) + names.split(':')).filter { it.isNotEmpty() }.joinToString("-", postfix = ".jar")
        val renamed = renamer.classes("renameTckClientForge") {
            input.fileProvider(classpath.elements.map { files -> files.map { it.asFile }.single { it.name == forgeJar } })
            output = layout.buildDirectory.file("tck-client-forge/$forgeJar")
            // Forge の accesstransformer.cfg は、はじめから実行時の名前で書いてある
            accessTransformers = false
            additionalArgs.add("--disable-abstract-param")
        }
        clientSources.runtimeClasspath = classpath.filter { it.name != forgeJar } + files(renamed.flatMap { it.output })
    }

    // 1.17.1 の FML は、上の MOD_CLASSES のフォルダを壊れた MOD と数え、警告の画面で止まってサーバーにつながない。警告はログにだけ出させる
    tasks.named("prepareTckClient") {
        doLast {
            layout.buildDirectory.file("tck/client/config/forge-client.toml").get().asFile.apply { parentFile.mkdirs() }
                .writeText("[client]\nshowLoadWarnings = false\n")
        }
    }

    // アセットの初回の取得は長くかかる。クライアントの制限時間に入らないように、サーバーを起動する前に済ませる
    tasks.named("runTckNetworkServer") { dependsOn("runTckNetworkAssetsForForge") }
}
