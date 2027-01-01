import org.tomlj.Toml

buildscript {
    repositories { mavenCentral() }
    dependencies { classpath(libs.tomlj) }
}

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

// AllFeaturesTest が読むもの。入力に入れないと、見本の MOD や期待値だけを変えたときに、テストが飛ばされる
tasks.test {
    val folder = rootProject.file("testkit")
    inputs.files(fileTree(folder) { include("crossforge2-tck/features.json", "crossforge2-tck/expected/**", "crossforge2-tck/src/main/java/**", "test-mods/showyard/crossforge.toml", "test-mods/showyard/src/**") })
        .withPropertyName("allFeatures").withPathSensitivity(PathSensitivity.RELATIVE)
    doFirst { systemProperty("tck.folder", folder.resolve("crossforge2-tck").path) }
}

// 生成するビルドが参照する成果物。ランタイムは別のビルドなので、先にターゲットごとに publish しておく
val localRepository = rootProject.layout.buildDirectory.dir("maven")
val publishLibraries = tasks.register("publishLibraries") {
    dependsOn(rootProject.subprojects.filter { it.projectDir.parentFile.name in listOf("api", "lib") }.map { "${it.path}:publish" })
    dependsOn(":crossforge2-spi:publish", ":crossforge2-runtime-common:publish")
    // 共通コードを下げる道具と、その依存。生成する共通コードのビルドが使う
    dependsOn(listOf("downgrader", "verifier", "project", "capability-db").map { ":crossforge-$it:publish" })
}

tasks.run<JavaExec> {
    dependsOn(publishLibraries)
    workingDir = rootDir
    systemProperty("crossforge.repository", localRepository.get().asFile.path)
}

// ランタイムは別のビルドなので、先に publish していないと配布物に入れられない
val runtimeJars = Toml.parse(rootProject.file("gradle/targets.toml").toPath()).getTable("targets")!!.keySet().map { target ->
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
        throw GradleException("$it がありません。先に ./gradlew -p runtime -Ptarget=<ターゲット> publish を実行してください")
    }
}
