dependencies {
    api(project(":crossforge-project"))
    api(project(":crossforge-capability-db"))
    implementation(libs.asm)

    // @Requires を読むため、API のすべてのモジュールのクラスファイルをクラスパスに置く
    rootProject.subprojects.filter { it.projectDir.parentFile.name == "api" }.forEach { runtimeOnly(project(it.path)) }
    testImplementation(project(":crossforge2-registry"))
}

// api/ のモジュールすべての形を、記録したものと比べる
val apiJars = configurations.create("apiJars") { isTransitive = false }
dependencies {
    rootProject.subprojects.filter { it.projectDir.parentFile.name == "api" }.forEach { add(apiJars.name, project(it.path)) }
}

tasks.test {
    val jars = apiJars.incoming.files
    val folder = rootProject.file("api")
    inputs.files(jars)
    inputs.files(fileTree(folder) { include("api-*.txt") })
    val version = providers.gradleProperty("crossforgeApiVersion").get()
    doFirst {
        systemProperty("api.jars", jars.asPath)
        systemProperty("api.folder", folder.path)
        systemProperty("api.version", version)
    }
}
