dependencies {
    api(project(":crossforge2-core"))
    implementation(libs.tomlj)
}

// ターゲットの一覧と規則は、ランタイムのビルドと同じファイルを読む
tasks.processResources {
    from(rootProject.file("gradle/targets.toml")) { into("crossforge") }
}
