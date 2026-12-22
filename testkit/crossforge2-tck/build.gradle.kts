val contentExporter = configurations.create("contentExporter")

dependencies {
    api(project(":crossforge2-runtime-common"))
    contentExporter(project(":crossforge-content-db"))
}

// コンテンツID対応表を Java 8 から読める形にして同梱し、全行を実際のゲームと照合する
val exportContent = tasks.register<JavaExec>("exportContent") {
    val output = layout.buildDirectory.dir("generated/content")
    classpath = contentExporter
    mainClass = "net.reiga7953.crossforge.content.ContentDb"
    javaLauncher = javaToolchains.launcherFor {
        languageVersion = libs.versions.java.tooling.map(JavaLanguageVersion::of)
    }
    args(output.get().asFile.path)
    outputs.dir(output)
}

sourceSets.main {
    resources.srcDir(exportContent)
}
