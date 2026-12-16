plugins {
    application
}

application {
    mainClass.set("dev.crossforge.cli.Main")
    applicationName = "crossforge"
}

tasks.named<Jar>("jar") {
    manifest {
        attributes("Implementation-Version" to project.version.toString())
    }
}
