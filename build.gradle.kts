plugins {
    base
    id("jvm-toolchains")
}

val catalog = libs

allprojects {
    group = "net.reiga7953"
    version = providers.gradleProperty("crossforgeVersion").get()
}

subprojects {
    apply(plugin = "java-library")
    apply(plugin = "maven-publish")

    // runtime/ のビルドから使うときは、出力をターゲットごとに分ける。違うターゲットを同時に動かすと、同じフォルダを書き合ってコンパイルが止まる
    gradle.parent?.let { runtime -> layout.buildDirectory = rootDir.resolve("runtime/build/${runtime.extra["target"]}/modules/$name") }

    // ビルド時ツールと、ゲームに入るもの（API、SPI、共通ランタイム、TCK）で版を分けられるようにしてある。いまはどちらも 21
    val javaVersion = if (projectDir.parentFile.name == "tooling") catalog.versions.java.tooling else catalog.versions.java.common

    extensions.configure<JavaPluginExtension> {
        toolchain.languageVersion.set(javaVersion.map(JavaLanguageVersion::of))
        withSourcesJar()
    }

    dependencies {
        "testImplementation"(platform(catalog.junit.bom))
        "testImplementation"(catalog.junit.jupiter)
        "testRuntimeOnly"(catalog.junit.launcher)
    }

    tasks.withType<JavaCompile>().configureEach {
        options.encoding = "UTF-8"
    }

    tasks.withType<Test>().configureEach {
        useJUnitPlatform()
        // 既定の文字コードを OS に依存させない
        systemProperty("file.encoding", "UTF-8")
    }

    tasks.withType<Jar>().configureEach {
        isPreserveFileTimestamps = false
        isReproducibleFileOrder = true
        from(rootProject.file("LICENSE")) { into("META-INF") }
    }

    // 公開先が決まるまでは、MOD のビルドとランタイムのビルドがこのフォルダを Maven リポジトリとして参照する
    extensions.configure<PublishingExtension> {
        repositories {
            maven {
                name = "local"
                url = uri(rootProject.layout.buildDirectory.dir("maven"))
            }
        }
        publications {
            create<MavenPublication>("maven") {
                from(components["java"])
                val library = projectDir.parentFile.name == "lib"
                pom {
                    licenses {
                        license {
                            name = if (library) "LGPL-2.1" else "MIT License"
                            url = if (library) "https://www.gnu.org/licenses/old-licenses/lgpl-2.1.html" else "https://opensource.org/license/mit"
                        }
                    }
                }
            }
        }
    }
}

apply(from = "gradle/downgrade.gradle.kts")

// API の全モジュールをまとめた Javadoc
tasks.register<Javadoc>("apiDocs") {
    group = "documentation"
    description = "公開 API の Javadoc を build/docs/api に作る"
    val api = subprojects.filter { it.projectDir.parentFile.name == "api" }.map { it.the<SourceSetContainer>()["main"] }
    source(api.map { it.allJava })
    // API どうしのほかに依存は無い
    classpath = files()
    destinationDir = layout.buildDirectory.dir("docs/api").get().asFile
    javadocTool = javaToolchains.javadocToolFor {
        languageVersion = catalog.versions.java.tooling.map(JavaLanguageVersion::of)
    }
    (options as StandardJavadocDocletOptions).apply {
        encoding = "UTF-8"
        charSet = "UTF-8"
        docEncoding = "UTF-8"
        locale = "ja"
        windowTitle = "CrossForge API"
        docTitle = "CrossForge API ${providers.gradleProperty("crossforgeApiVersion").get()}"
        noTimestamp(true)
        addStringOption("Xdoclint:all,-missing", "-quiet")
    }
}
