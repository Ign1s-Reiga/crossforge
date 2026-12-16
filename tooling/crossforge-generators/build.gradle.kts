dependencies {
    api(project(":crossforge-project"))
    implementation(project(":crossforge-content-db"))
    implementation(libs.gson)
}

// 生成するビルドには、バージョンカタログと同じ版を埋め込む
val writeVersions = tasks.register<WriteProperties>("writeVersions") {
    destinationFile = layout.buildDirectory.file("generated/versions/crossforge/generators/versions.properties")
    property("crossforge", project.version)
    val catalog = versionCatalogs.named("libs")
    catalog.versionAliases.forEach { alias ->
        property(alias, catalog.findVersion(alias).get().requiredVersion)
    }
}

sourceSets.main {
    resources.srcDir(files(layout.buildDirectory.dir("generated/versions")).builtBy(writeVersions))
}

// 生成するビルドはそれぞれ自分の wrapper を持つ（設計書 10 章）
tasks.processResources {
    into("crossforge/generators/wrapper") {
        from(rootProject.files("gradlew", "gradlew.bat"))
        into("gradle") {
            from(rootProject.file("gradle")) {
                include("wrapper/**", "gradle-daemon-jvm.properties")
            }
        }
    }
}
