plugins {
    application
}

dependencies {
    implementation(project(":crossforge-project"))
    // MOD をビルドする CLI。別の JVM で、このクラスパスから起動する
    runtimeOnly(project(":crossforge-cli"))
}

application {
    mainClass = "net.reiga7953.crossforge.verify.Verify"
}

tasks.run<JavaExec> {
    description = "選んだターゲットの前提MODと検査用の MOD をビルドし、適合性テストを動かして、結果の表を出す"
    dependsOn(":crossforge-cli:publishLibraries")
    workingDir = rootDir
    // Gradle のデーモンは UTF-8 で読む。日本語の Windows の既定のままだと、表が化ける
    systemProperty("stdout.encoding", "UTF-8")
    systemProperty("stderr.encoding", "UTF-8")
}

// 開発者が ./gradlew で動かすだけなので、配布物を作らない
tasks.distZip { enabled = false }
tasks.distTar { enabled = false }
tasks.startScripts { enabled = false }
