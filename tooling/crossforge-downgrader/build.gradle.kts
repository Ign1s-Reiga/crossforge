dependencies {
    implementation(project(":crossforge-verifier"))
    implementation(libs.jvmdowngrader)
    implementation(libs.asm.commons)
}

val stubs = configurations.create("stubs") { isTransitive = false }
dependencies { stubs(libs.jvmdowngrader.stubs) }

// 前提MODに入る補助クラスの形を、組ごとに記録したものと比べる
val helpers = listOf(8, 16).associateWith { version ->
    configurations.create("helpersJava$version") {
        isTransitive = false
        attributes { attribute(TargetJvmVersion.TARGET_JVM_VERSION_ATTRIBUTE, version) }
    }
}
dependencies { helpers.values.forEach { it(project(":crossforge2-jvmdg")) } }

tasks.test {
    // 並列に下げると、まれに落ちる（gradle/downgrade.gradle.kts と同じ理由）
    jvmArgs("-XX:ActiveProcessorCount=2")
    val jars = mapOf("stubs" to stubs.incoming.files) + helpers.map { (version, jar) -> "helpers.java$version" to jar.incoming.files }
    val folder = rootProject.file("api")
    inputs.files(jars.values)
    inputs.files(fileTree(folder) { include("jvmdg-*.txt") })
    doFirst {
        jars.forEach { (name, jar) -> systemProperty(name, jar.asPath) }
        systemProperty("api.folder", folder.path)
    }
}
