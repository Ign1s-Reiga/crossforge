// 共通コードを、Java 17 より古いターゲット向けに下げた組を作る（設計書 25 章の 4 節）。ルートの build.gradle.kts から apply する。
// ゲームに入る各モジュールに、下げた JAR の variant（java8、java16）と、それを本物の JDK で試すテストを足す

import javax.inject.Inject

@CacheableTask
abstract class Downgrade : DefaultTask() {
    @get:Input
    abstract val java: Property<Int>

    @get:Classpath
    abstract val input: RegularFileProperty

    @get:Classpath
    abstract val downgrader: ConfigurableFileCollection

    @get:Classpath
    abstract val stubs: ConfigurableFileCollection

    /** input が使う、下げていない JAR。 */
    @get:Classpath
    abstract val classpath: ConfigurableFileCollection

    /** 実行時にほかから入る、下げた JAR。 */
    @get:Classpath
    abstract val libraries: ConfigurableFileCollection

    @get:Input
    abstract val sources: Property<String>

    @get:Nested
    abstract val launcher: Property<JavaLauncher>

    @get:OutputFile
    abstract val output: RegularFileProperty

    @get:Internal
    abstract val root: DirectoryProperty

    @get:Inject
    abstract val exec: ExecOperations

    @TaskAction
    fun downgrade() {
        exec.javaexec {
            executable = launcher.get().executablePath.asFile.path
            workingDir(root)
            classpath(downgrader)
            mainClass = "net.reiga7953.crossforge.downgrader.Downgrader"
            defaultCharacterEncoding = "UTF-8"
            // JvmDowngrader 2.0.1 は、排他なしの HashSet に並列に書いて、まれに落ちる。作業スレッドは「プロセッサ数 - 1」なので、1 本にする
            jvmArgs("-Dstderr.encoding=UTF-8", "-XX:ActiveProcessorCount=2")
            args(java.get(), input.get(), output.get(), stubs.singleFile, this@Downgrade.classpath.asPath, libraries.asPath, sources.get())
        }
    }
}

val catalog = the<VersionCatalogsExtension>().named("libs")

configure(subprojects.filter { it.projectDir.parentFile.name != "tooling" }) {
    val downgrader = configurations.create("downgrader")
    val stubs = configurations.create("downgraderStubs") { isTransitive = false }
    val isHelpers = name == "crossforge2-jvmdg"
    // 補助クラスは、下げた組だけが使う
    val helpers = configurations.dependencyScope("downgradedApi").get()
    dependencies {
        downgrader(project(":crossforge-downgrader"))
        stubs(catalog.findLibrary("jvmdowngrader-stubs").get())
        if (!isHelpers) helpers(project(":crossforge2-jvmdg"))
    }

    val sourceSets = the<SourceSetContainer>()
    val toolchains = the<JavaToolchainService>()
    val folder = projectDir.relativeTo(rootDir).invariantSeparatorsPath

    val testJar = tasks.register<Jar>("testJar") {
        archiveClassifier = "test"
        from(sourceSets["test"].output)
    }

    for (version in listOf(8, 16)) {
        fun Configuration.runtimeAttributes() = attributes {
            attribute(Usage.USAGE_ATTRIBUTE, objects.named(Usage.JAVA_RUNTIME))
            attribute(Category.CATEGORY_ATTRIBUTE, objects.named(Category.LIBRARY))
            attribute(LibraryElements.LIBRARY_ELEMENTS_ATTRIBUTE, objects.named(LibraryElements.JAR))
            attribute(Bundling.BUNDLING_ATTRIBUTE, objects.named(Bundling.EXTERNAL))
            attribute(TargetJvmVersion.TARGET_JVM_VERSION_ATTRIBUTE, version)
        }

        fun downgrade(name: String, jar: TaskProvider<Jar>, original: FileCollection, runtime: FileCollection, sources: String) = tasks.register<Downgrade>(name) {
            java = version
            input = jar.flatMap { it.archiveFile }
            this.downgrader.from(downgrader)
            this.stubs.from(stubs)
            classpath.from(original)
            libraries.from(runtime)
            this.sources = if (isHelpers) "" else "$folder/$sources"
            launcher = toolchains.launcherFor { languageVersion = JavaLanguageVersion.of(catalog.findVersion("java-tooling").get().requiredVersion) }
            root = rootDir
            output = layout.buildDirectory.file(jar.flatMap { it.archiveFileName }.map { "downgraded/${it.removeSuffix(".jar")}-java$version.jar" })
        }

        val runtime = configurations.resolvable("java${version}RuntimeClasspath") {
            extendsFrom(configurations["implementation"], helpers)
            runtimeAttributes()
        }.get()
        val main = downgrade("downgradeJava$version", tasks.named<Jar>("jar"), sourceSets["main"].runtimeClasspath, runtime, "src/main/java")
        tasks.named("check") { dependsOn(main) }

        // ターゲットのビルドは、依存の Java の版（org.gradle.jvm.version）で選ぶ
        val elements = configurations.consumable("java${version}Elements") {
            extendsFrom(configurations["implementation"], helpers)
            runtimeAttributes()
            outgoing.artifact(main.flatMap { it.output }) { classifier = "java$version" }
        }.get()
        (components["java"] as AdhocComponentWithVariants).addVariantsFromConfiguration(elements) { }

        if (!file("src/test").exists()) continue
        // 既存の単体テストを、下げた組に対して、その版の本物の JDK で動かす
        val testRuntime = configurations.resolvable("java${version}TestRuntimeClasspath") {
            extendsFrom(configurations["testImplementation"], configurations["testRuntimeOnly"], helpers)
            runtimeAttributes()
        }.get()
        val library = files(main.flatMap { it.output }, testRuntime)
        val test = downgrade("downgradeTestJava$version", testJar, sourceSets["test"].runtimeClasspath, library, "src/test/java")
        val testJava = tasks.register<Test>("testJava$version") {
            group = "verification"
            description = "単体テストを、Java $version 向けに下げた組に対して JDK $version で動かす"
            val jar = test.flatMap { it.output }
            testClassesDirs = zipTree(jar)
            classpath = files(jar) + library
            javaLauncher = toolchains.launcherFor { languageVersion = JavaLanguageVersion.of(version) }
        }
        tasks.named("check") { dependsOn(testJava) }
    }
}
