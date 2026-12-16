plugins {
    base
}

// ビルド時ツールだけは新しい Java で書いてよい。それ以外（API、SPI、共通ランタイム、テストMODの共通コード）は Java 8 に固定する
val toolingProjects = setOf("crossforge-cli", "crossforge-generators", "crossforge-verifier")

allprojects {
    group = "dev.crossforge"
    version = providers.gradleProperty("crossforgeVersion").get()
}

subprojects {
    apply(plugin = "java-library")

    extensions.configure<JavaPluginExtension> {
        withSourcesJar()
    }

    tasks.withType<JavaCompile>().configureEach {
        options.encoding = "UTF-8"
        options.release.set(if (project.name in toolingProjects) 17 else 8)
        // 新しい JDK で --release 8 を指定したときの「古いリリース」警告を抑える
        options.compilerArgs.add("-Xlint:-options")
    }

    tasks.withType<Jar>().configureEach {
        isPreserveFileTimestamps = false
        isReproducibleFileOrder = true
    }
}
