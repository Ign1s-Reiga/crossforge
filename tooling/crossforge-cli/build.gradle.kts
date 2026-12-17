plugins {
    application
}

dependencies {
    implementation(project(":crossforge-generators"))
    implementation(project(":crossforge-verifier"))
    implementation(libs.gson)
}

application {
    mainClass = "net.reiga7953.crossforge.cli.Main"
    applicationName = "crossforge"
}

tasks.jar {
    manifest {
        attributes("Implementation-Version" to project.version.toString())
    }
}

// 生成するビルドが参照する成果物。ランタイムは独立したビルドなので、先にそれぞれ publish しておく
val localRepository = rootProject.layout.buildDirectory.dir("maven")
val publishLibraries = listOf("crossforge-core", "crossforge-item-data", "crossforge-events", "crossforge-registry",
        "crossforge-content", "crossforge-spi", "crossforge-runtime-common").map { ":$it:publish" }

tasks.run<JavaExec> {
    dependsOn(publishLibraries)
    workingDir = rootDir
    systemProperty("crossforge.repository", localRepository.get().asFile.path)
}

distributions.main {
    contents {
        from(files(localRepository).builtBy(publishLibraries)) {
            into("repo")
        }
    }
}
