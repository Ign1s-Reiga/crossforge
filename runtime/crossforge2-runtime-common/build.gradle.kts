val capabilityExporter = configurations.create("capabilityExporter")
val groupExporter = configurations.create("groupExporter")

dependencies {
    api(project(":crossforge2-spi"))
    api(project(":crossforge2-networking"))
    api(project(":crossforge2-structures"))
    capabilityExporter(project(":crossforge-capability-db"))
    groupExporter(project(":crossforge-content-db"))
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

// 素材の総称と、バニラのアイテムとブロックなどの対応表も、同じように同梱する
val exportGroups = tasks.register<JavaExec>("exportGroups") {
    val output = layout.buildDirectory.dir("generated/groups")
    classpath = groupExporter
    mainClass = "net.reiga7953.crossforge.content.GroupExport"
    javaLauncher = javaToolchains.launcherFor {
        languageVersion = libs.versions.java.tooling.map(JavaLanguageVersion::of)
    }
    args(output.get().asFile.path)
    outputs.dir(output)
}

sourceSets.main {
    resources.srcDir(exportCapabilities)
    resources.srcDir(exportGroups)
}
