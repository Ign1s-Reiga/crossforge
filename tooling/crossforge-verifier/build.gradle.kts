dependencies {
    api(project(":crossforge-project"))
    api(project(":crossforge-capability-db"))
    implementation(libs.asm)

    // @Requires を読むため、API のクラスファイルをクラスパスに置く
    runtimeOnly(project(":crossforge-registry"))
    testImplementation(project(":crossforge-registry"))
}
