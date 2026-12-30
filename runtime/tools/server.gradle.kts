// Forge のターゲットの、適合性テスト用のサーバー。開発環境ではなく、Forge のインストーラーで作った本物のサーバーを
// build/<ターゲット>/tck/server に置き、配るのと同じ、名前を SRG に変換した JAR を読み込ませる。common.gradle.kts のあとで apply する。
// 道具ごとのスクリプトは、先に、インストーラーの配布元のグループを extra の forgeGroup に入れる。

import java.time.Duration

val forgeGroup = extra["forgeGroup"] as String
val forgeVersion = "${(gradle.extra["target"] as String).substringAfter("-")}-${gradle.extra["loaderVersion"]}"
val tckServer = layout.buildDirectory.dir("tck/server")
val tckCompat = layout.buildDirectory.dir("tck/compat")
val launcher = extensions.getByType<JavaToolchainService>().launcherFor(the<JavaPluginExtension>().toolchain)

val installer = configurations.create("forgeInstaller") { isTransitive = false }
dependencies { installer("$forgeGroup:forge:$forgeVersion:installer") }

// インストーラーが書いたものは、prepareTck が作り直すたびに消さない。ワールドと MOD だけを作り直す
tasks.named<Sync>("prepareTck") {
    preserve { include("libraries/**", "run.bat", "run.sh", "user_jvm_args.txt", "*.jar") }
}

val argsFile = tckServer.map {
    it.file("libraries/${forgeGroup.replace('.', '/')}/forge/$forgeVersion/" + if (System.getProperty("os.name").startsWith("Windows")) "win_args.txt" else "unix_args.txt")
}

/** 1.16.5 以前と 1.20.3 は引数のファイルが無く、この JAR を java -jar で起動する。1.20.3 は、名前の終わりに -shim が付く。 */
val serverJar = tckServer.map { folder ->
    listOf(folder.file("forge-$forgeVersion-shim.jar"), folder.file("forge-$forgeVersion.jar")).let { jars -> jars.firstOrNull { it.asFile.exists() } ?: jars.last() }
}

val installServer = tasks.register<JavaExec>("installForgeServer") {
    description = "Forge のインストーラーで、配布物と同じサーバーを作る。Minecraft のサーバー本体と依存を取得する"
    dependsOn("prepareTck")
    classpath = installer
    mainClass = "net.minecraftforge.installer.SimpleInstaller"
    javaLauncher = launcher
    workingDir(tckServer)
    args("--installServer", ".")
    onlyIf { !argsFile.get().asFile.exists() && !serverJar.get().asFile.exists() }
    // インストーラーは、ライブラリの取得に失敗しても JAR を残す。残すと、次から導入済みと見て飛ばす
    // shortcut: 途中で強制終了すると残る。そのときは tck/server を手で消す
    isIgnoreExitValue = true
    doLast {
        val result = executionResult.get()
        if (result.exitValue != 0) delete(argsFile, serverJar)
        result.assertNormalExitValue()
    }
}

// 1.17 からのサーバーの起動の仕方は、インストーラーが書いた引数のファイルにある。主クラスが書いてあれば、主クラスの前の行が JVM の引数、あとの行がプログラムの引数
// tckCompat は、API 1 があった 1.12.2 でだけ動く。ワールドと MOD のフォルダだけを分け、サーバーの本体は同じものを使う
for ((name, folder) in listOf("runTckFirstRun" to tckServer, "runTckAfterRestart" to tckServer, "runTckNetworkServer" to tckServer,
        "runTckCompatSave" to tckCompat, "runTckCompatLoad" to tckCompat)) {
    tasks.register<JavaExec>(name) {
        dependsOn(installServer)
        javaLauncher = launcher
        workingDir(folder)
        maxHeapSize = "2G"
        // common.gradle.kts が決めた上限（tckNetwork、tckSoak）を残す
        timeout.convention(Duration.ofMinutes(10))
        systemProperty("crossforge.strict", (name == "runTckAfterRestart").toString())
        if (folder == tckCompat) systemProperty("crossforge.tck.compat", name.removePrefix("runTckCompat").lowercase())
        doFirst {
            if (!argsFile.get().asFile.exists()) {
                // 主クラスを指定しなければ、java -jar になる
                classpath = files(serverJar)
                args("nogui")
                return@doFirst
            }
            val lines = argsFile.get().asFile.readLines().map(String::trim).filter(String::isNotEmpty)
            // 新しい Forge（1.21.1 など）の引数のファイルには主クラスが無く、-jar で起動用の JAR を指定している。1 行に続けて書いてある
            val jar = lines.singleOrNull { "-jar " in it }
            if (jar != null) {
                jvmArgs(jar.substringBefore("-jar ").trim().split(" "))
                classpath = files(tckServer.get().file(jar.substringAfter("-jar ")))
                args("nogui")
                return@doFirst
            }
            val main = lines.indexOfFirst { !it.startsWith("-") }
            jvmArgs(lines.subList(0, main).flatMap { it.split(" ", limit = 2) })
            mainClass.set(lines[main])
            args(lines.drop(main + 1).flatMap { it.split(" ", limit = 2) } + "nogui")
        }
    }
}
