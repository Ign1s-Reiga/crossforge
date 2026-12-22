val capabilityExporter = configurations.create("capabilityExporter")

dependencies {
    api(project(":crossforge2-spi"))
    api(project(":crossforge2-networking"))
    capabilityExporter(project(":crossforge-capability-db"))
}

// Capability Matrix を、ランタイムが依存なしで読める形（properties）にして同梱する
val exportCapabilities = tasks.register<JavaExec>("exportCapabilities") {
    val output = layout.buildDirectory.dir("generated/capabilities")
    classpath = capabilityExporter
    mainClass = "net.reiga7953.crossforge.capability.CapabilityDb"
    javaLauncher = javaToolchains.launcherFor {
        languageVersion = libs.versions.java.tooling.map(JavaLanguageVersion::of)
    }
    args(providers.gradleProperty("crossforgeApiVersion").get(), output.get().asFile.path)
    outputs.dir(output)
}

sourceSets.main {
    resources.srcDir(exportCapabilities)
}
