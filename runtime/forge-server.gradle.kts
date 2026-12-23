// Forge 1.19 のターゲットの、適合性テスト用のサーバー。開発環境ではなく、Forge のインストーラーで作った本物のサーバーを
// build/tck/server に置き、配るのと同じ、名前を SRG に変換した JAR を読み込ませる。
// 各ビルドは extra["forgeVersion"]（例: 1.19.2-43.5.2）を決め、runtime.gradle.kts のあとで apply する。

import java.time.Duration

val forgeVersion = extra["forgeVersion"] as String
val tckServer = layout.buildDirectory.dir("tck/server")
val launcher = extensions.getByType<JavaToolchainService>().launcherFor(the<JavaPluginExtension>().toolchain)

val installer = configurations.create("forgeInstaller") { isTransitive = false }
dependencies { installer("net.minecraftforge:forge:$forgeVersion:installer") }

// インストーラーが書いたものは、prepareTck が作り直すたびに消さない。ワールドと MOD だけを作り直す
tasks.named<Sync>("prepareTck") {
    preserve { include("libraries/**", "run.bat", "run.sh", "user_jvm_args.txt") }
}

val argsFile = tckServer.map {
    it.file("libraries/net/minecraftforge/forge/$forgeVersion/" + if (System.getProperty("os.name").startsWith("Windows")) "win_args.txt" else "unix_args.txt")
}

val installServer = tasks.register<JavaExec>("installForgeServer") {
    description = "Forge のインストーラーで、配布物と同じサーバーを作る。Minecraft のサーバー本体と依存を取得する"
    dependsOn("prepareTck")
    classpath = installer
    mainClass = "net.minecraftforge.installer.SimpleInstaller"
    javaLauncher = launcher
    workingDir(tckServer)
    args("--installServer", ".")
    onlyIf { !argsFile.get().asFile.exists() }
}

// サーバーの起動の仕方は、インストーラーが書いた引数のファイルにある。主クラスの前の行が JVM の引数、あとの行がプログラムの引数
for (name in listOf("runTckFirstRun", "runTckAfterRestart", "runTckNetworkServer")) {
    tasks.register<JavaExec>(name) {
        dependsOn(installServer)
        javaLauncher = launcher
        workingDir(tckServer)
        maxHeapSize = "2G"
        timeout = Duration.ofMinutes(5)
        systemProperty("crossforge.strict", (name == "runTckAfterRestart").toString())
        doFirst {
            val lines = argsFile.get().asFile.readLines().map(String::trim).filter(String::isNotEmpty)
            val main = lines.indexOfFirst { !it.startsWith("-") }
            jvmArgs(lines.subList(0, main).flatMap { it.split(" ", limit = 2) })
            mainClass.set(lines[main])
            args(lines.drop(main + 1).flatMap { it.split(" ", limit = 2) } + "nogui")
        }
    }
}
