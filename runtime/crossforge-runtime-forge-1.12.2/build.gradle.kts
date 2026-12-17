import com.gtnewhorizons.retrofuturagradle.mcp.ReobfuscatedJar
import com.gtnewhorizons.retrofuturagradle.minecraft.RunMinecraftTask
import com.gtnewhorizons.retrofuturagradle.util.Distribution

plugins {
    alias(libs.plugins.retrofuturagradle)
    `maven-publish`
}

extra["target"] = "forge-1.12.2"
apply(from = "../runtime.gradle.kts")

java {
    toolchain.languageVersion = libs.versions.java.forge1122.map(JavaLanguageVersion::of)
}

minecraft {
    mcVersion = libs.versions.minecraft.forge1122
    injectedTags.put("VERSION", project.version)
}

tasks.injectTags {
    outputClassName = "net.reiga7953.crossforge.runtime.forge1122.Tags"
}

// 実行時は SRG 名なので、配布用の JAR と同じ設定で適合性テストの JAR も変換する
val reobfTckJar = tasks.register<ReobfuscatedJar>("reobfTckJar") {
    val reobfJar = tasks.reobfJar.get()
    setInputJarFromTask(tasks.named<org.gradle.jvm.tasks.Jar>("tckJar"))
    mcVersion = reobfJar.mcVersion
    srg = reobfJar.srg
    fieldCsv = reobfJar.fieldCsv
    methodCsv = reobfJar.methodCsv
    exceptorCfg = reobfJar.exceptorCfg
    recompMcJar = reobfJar.recompMcJar
    referenceClasspath.from(reobfJar.referenceClasspath)
    archiveBaseName = "crossforge-tck-forge-1.12.2"
    destinationDirectory = layout.buildDirectory.dir("tck/reobf")
}

for (name in listOf("prepareTck", "prepareTckClient")) {
    tasks.named<Sync>(name) {
        into("mods") { from(tasks.reobfJar, reobfTckJar) }
    }
}

// 利用者の環境に近づけるため、難読化されたままの Forge サーバーに配布用の JAR を読み込ませる
for (name in listOf("runTckFirstRun", "runTckAfterRestart", "runTckNetworkServer")) {
    tasks.register(name, RunMinecraftTask::class.java, Distribution.DEDICATED_SERVER)
    tasks.named<RunMinecraftTask>(name) {
        val obfServer = tasks.runObfServer.get()
        setup(project)
        dependsOn(obfServer.dependsOn)
        classpath(obfServer.classpath)
        systemProperties(obfServer.systemProperties)
        systemProperty("crossforge.strict", name == "runTckAfterRestart")
        mainClass = obfServer.mainClass
        tweakClasses = listOf()
        setWorkingDir(layout.buildDirectory.dir("tck/server").get().asFile)
    }
}

tasks.register("runTckNetworkClient", RunMinecraftTask::class.java, Distribution.CLIENT)
tasks.named<RunMinecraftTask>("runTckNetworkClient") {
    val obfClient = tasks.runObfClient.get()
    setup(project)
    dependsOn(obfClient.dependsOn)
    classpath(obfClient.classpath)
    systemProperties(obfClient.systemProperties)
    mainClass = obfClient.mainClass
    tweakClasses = obfClient.tweakClasses
    username = "TckPlayer"
    extraArgs = listOf("--server", "127.0.0.1", "--port", "25599")
    setWorkingDir(layout.buildDirectory.dir("tck/client").get().asFile)
}

publishing {
    publications {
        create<MavenPublication>("maven") {
            artifact(tasks.reobfJar)
            // 開発環境（MCP 名）で動かすときに使う
            artifact(tasks.jar) { classifier = "dev" }
        }
    }
}
