dependencies {
    api(project(":crossforge2-core"))
    implementation(project(":crossforge-project"))
    implementation(libs.tomlj)
}

val matrix = rootProject.file("docs/guide/capability-matrix.md")

tasks.register<JavaExec>("writeMatrix") {
    group = "documentation"
    description = "公開用の Capability Matrix を表から作り直す"
    classpath = sourceSets.main.get().runtimeClasspath
    mainClass = "net.reiga7953.crossforge.capability.CapabilityDocument"
    args(providers.gradleProperty("crossforgeApiVersion").get(), matrix.path)
    outputs.file(matrix)
}

// 表と文書のずれをテストで見つける
tasks.test {
    inputs.file(matrix).optional()
    systemProperty("matrix", matrix.path)
    systemProperty("api.version", providers.gradleProperty("crossforgeApiVersion").get())
}
