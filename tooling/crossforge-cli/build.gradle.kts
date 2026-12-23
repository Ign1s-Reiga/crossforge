plugins {
    application
}

dependencies {
    implementation(project(":crossforge-generators"))
    implementation(project(":crossforge-verifier"))
    implementation(project(":crossforge-xref"))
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
val publishLibraries = rootProject.subprojects.filter { it.projectDir.parentFile.name in listOf("api", "spi") }.map { "${it.path}:publish" } +
        ":crossforge2-runtime-common:publish"

tasks.run<JavaExec> {
    dependsOn(publishLibraries)
    workingDir = rootDir
    systemProperty("crossforge.repository", localRepository.get().asFile.path)
}

// ランタイムは独立したビルドなので、先に publish していないと配布物に入れられない
val runtimeJars = listOf("forge-1.19.2", "forge-1.19.4", "neoforge-1.21.1", "neoforge-26.2").map { target ->
    localRepository.map { it.file("net/reiga7953/crossforge2-runtime-$target/${project.version}/crossforge2-runtime-$target-${project.version}.jar") }
}

distributions.main {
    distributionBaseName = "crossforge"
    contents {
        // 生成するビルドが参照する成果物。作業用のフォルダには古い版も残っているので、この版だけを入れる
        from(files(localRepository).builtBy(publishLibraries)) {
            include("net/reiga7953/*/${project.version}/**")
            // 他の版しか無い成果物のフォルダを、空のまま残さない
            includeEmptyDirs = false
            into("repo")
        }
        // 利用者が mods フォルダに入れるファイル
        from(runtimeJars) { into("runtime") }
        from(rootProject.file("examples")) {
            exclude("**/.crossforge", "**/.gradle", "**/.idea", "**/build", "**/gradle", "**/gradlew*", "**/settings.gradle.kts")
            into("examples")
        }
        from(rootProject.file("docs/guide")) { into("docs") }
        from(rootProject.tasks.named("apiDocs")) { into("docs/api") }
        from(project(":crossforge-content-db").file("src/main/resources/crossforge/content")) { into("docs/content") }
        from(rootProject.files("LICENSE", "THIRD-PARTY-NOTICES.md"))
    }
}

tasks.withType<Sync>().named("installDist") { checkRuntimes() }
tasks.withType<AbstractArchiveTask>().matching { it.name in listOf("distZip", "distTar") }.configureEach { checkRuntimes() }

// 配布物にはランタイムが要るので、ふだんの build では作らない。作るときは distZip を指定する
tasks.distTar { enabled = false }
tasks.assemble { setDependsOn(listOf(tasks.jar, "sourcesJar")) }

fun Task.checkRuntimes() = doFirst {
    runtimeJars.map { it.get().asFile }.filterNot(File::exists).forEach {
        throw GradleException("$it がありません。先に ./gradlew -p runtime/crossforge2-runtime-<ターゲット> publish を実行してください")
    }
}
