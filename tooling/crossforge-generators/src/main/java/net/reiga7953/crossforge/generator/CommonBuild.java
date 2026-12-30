package net.reiga7953.crossforge.generator;

import net.reiga7953.crossforge.project.Diagnostic;
import net.reiga7953.crossforge.project.DiagnosticException;
import net.reiga7953.crossforge.project.ModProject;
import net.reiga7953.crossforge.project.Targets;

import java.io.IOException;
import java.util.Arrays;
import java.util.Map;
import java.util.OptionalInt;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * 共通コードを 1 回だけコンパイルするビルド。クラスパスに Minecraft を置かないことで、型の漏出を javac に検出させる。
 * ターゲットのビルドは複合ビルドとしてこれを参照し、同じクラスファイルを JAR に入れる。
 * 共通コードの Java より古いターゲットには、そこから下げた組を入れる（設計書 25 章の 4 節）。
 */
final class CommonBuild {
    private static final String CLASSES = "build/classes/java/main";
    /** API モジュールと、使えるようになった API の版。 */
    private static final Map<String, String> MODULES = Stream.of("core", "item-data", "events", "registry", "fluids", "block-entity", "structures", "screens", "recipes", "content",
            "networking", "modern", "entities", "mobs", "gear", "projectiles", "equipment", "enchantments", "loot", "world-data", "values").collect(Collectors.toMap(name -> name, name -> "2.0"));

    private CommonBuild() {
    }

    /** 共通コードから下げて作る組の、Java の版。下げずに使えるターゲットなら空。 */
    static OptionalInt downgraded(String target, ToolVersions versions) {
        int java = Math.toIntExact((Long) Targets.rule("java", target));
        return java < Integer.parseInt(versions.get("java.common")) ? OptionalInt.of(java) : OptionalInt.empty();
    }

    /** ターゲットの JAR に入れる組を作るタスク。 */
    static String task(OptionalInt downgraded) {
        return downgraded.isPresent() ? "classesJava" + downgraded.getAsInt() : "classes";
    }

    /** {@link #task} の出力先。 */
    static String classes(OptionalInt downgraded) {
        return downgraded.isPresent() ? "build/classes/java" + downgraded.getAsInt() : CLASSES;
    }

    static void generate(ModProject project, ToolVersions versions, String repository, GeneratedFiles files) throws IOException {
        for (String module : project.modules()) {
            if (!MODULES.containsKey(module)) {
                throw new DiagnosticException(Diagnostic.error("CF1002", "API モジュール '" + module + "' はありません",
                        project.at("\"" + module + "\""), "使えるモジュール: " + MODULES.keySet().stream().sorted().collect(Collectors.joining(", "))));
            }
            String since = MODULES.get(module);
            if (!project.hasApi(since)) {
                throw new DiagnosticException(Diagnostic.error("CF1002", "API モジュール '" + module + "' は API " + since + " から使えます",
                        project.at("\"" + module + "\""), "crossforge.api を \"" + since + "\" にします"));
            }
        }
        files.write("settings.gradle.kts", Templates.fill("""
                // crossforge が生成したファイル。手で編集しない
                plugins {
                    id("org.gradle.toolchains.foojay-resolver-convention") version "{{foojay}}"
                }

                rootProject.name = "common"
                """, "foojay", versions.get("foojay")));
        String build = Templates.fill("""
                // crossforge が生成したファイル。手で編集しない
                plugins {
                    `java-library`
                }

                java {
                    toolchain.languageVersion.set(JavaLanguageVersion.of({{java}}))
                }

                repositories {
                    maven("{{repository}}")
                }

                sourceSets.main {
                    java.setSrcDirs(listOf("../../src/common/java"))
                    resources.setSrcDirs(listOf<String>())
                }

                dependencies {
                {{dependencies}}
                {{exports}}}

                tasks.withType<JavaCompile>().configureEach {
                    options.encoding = "UTF-8"
                }
                """,
                "java", versions.get("java.common"),
                "repository", Templates.kotlin(repository),
                "dependencies", project.modules().stream()
                        .map(module -> "    compileOnly(\"net.reiga7953:crossforge2-" + module + ":" + versions.get("crossforge") + "\")")
                        .collect(Collectors.joining("\n")),
                "exports", project.dependencies().entrySet().stream().map(entry -> exports(entry.getKey(), entry.getValue())).collect(Collectors.joining()));
        int[] downgrades = project.targets().keySet().stream().filter(Targets.ids()::contains)
                .flatMapToInt(target -> downgraded(target, versions).stream()).distinct().sorted().toArray();
        if (downgrades.length > 0) {
            build += downgrade(project, versions, downgrades);
        }
        files.write("build.gradle.kts", build);
    }

    /** 前提の MOD の、下げる前のクラス。exports に無いパッケージを使うと、コンパイルが失敗する。 */
    private static String exports(String mod, ModProject.Dependency dependency) {
        return Templates.fill("""

                    // 前提の MOD が exports に書いたパッケージだけを見せる
                    compileOnly(files(tasks.register<Sync>("{{mod}}Exports") {
                        from("{{classes}}")
                        include({{packages}})
                        into(layout.buildDirectory.dir("exports/{{mod}}"))
                    }))
                """,
                "mod", mod,
                "classes", classesOf(dependency, CLASSES),
                // 1 つも無いときに空にすると、全部を見せてしまう
                "packages", dependency.project().exports().isEmpty() ? "\"none\"" : dependency.project().exports().stream()
                        .map(name -> "\"" + name.replace('.', '/') + "/*.class\"").collect(Collectors.joining(", ")));
    }

    /** 前提の MOD の共通コードのビルドにあるフォルダを、この MOD の共通コードのビルドから数えたもの。 */
    private static String classesOf(ModProject.Dependency dependency, String classes) {
        return "../../" + dependency.path() + "/.crossforge/common/" + classes;
    }

    private static String downgrade(ModProject project, ToolVersions versions, int[] downgrades) {
        return Templates.fill("""

                // 古い Java で動くターゲットの JAR に入れる組。置き換えの無い新しい API を使っていれば、その行を示して止まる
                repositories {
                    mavenCentral()
                }

                val downgrader = configurations.create("downgrader")
                val downgraderStubs = configurations.create("downgraderStubs") { isTransitive = false }
                dependencies {
                    downgrader("net.reiga7953:crossforge-downgrader:{{crossforge}}")
                    downgraderStubs("xyz.wagyourtail.jvmdowngrader:jvmdowngrader-java-api:{{jvmdowngrader}}")
                }

                for (version in listOf({{versions}})) {
                    // 実行時に前提MODから入る、下げた API と補助クラス
                    val libraries = configurations.create("java${version}Libraries") {
                        attributes {
                            attribute(Usage.USAGE_ATTRIBUTE, objects.named(Usage.JAVA_RUNTIME))
                            attribute(TargetJvmVersion.TARGET_JVM_VERSION_ATTRIBUTE, version)
                        }
                    }
                    dependencies {
                {{libraries}}
                    }
                    val downgrade = tasks.register<JavaExec>("downgradeJava$version") {
                        val input = files(tasks.jar)
                        val original = sourceSets.main.get().compileClasspath
                        val output = layout.buildDirectory.file("downgraded/java$version.jar").get().asFile
                        inputs.files(input, downgraderStubs, original, libraries)
                        outputs.file(output)
                        classpath = downgrader
                        mainClass = "net.reiga7953.crossforge.downgrader.Downgrader"
                        javaLauncher = javaToolchains.launcherFor { languageVersion = JavaLanguageVersion.of({{tooling}}) }
                        // 診断の場所は、MOD のフォルダから数える
                        workingDir = file("../..")
                        defaultCharacterEncoding = "UTF-8"
                        // JvmDowngrader 2.0.1 は、排他なしの HashSet に並列に書いて、まれに落ちる。作業スレッドは「プロセッサ数 - 1」なので、1 本にする
                        jvmArgs("-Dstderr.encoding=UTF-8", "-XX:ActiveProcessorCount=2")
                        argumentProviders.add {
                            listOf(version.toString(), input.singleFile.path, output.path, downgraderStubs.singleFile.path,
                                original.asPath, libraries.asPath, "src/common/java")
                        }
                    }
                    tasks.register<Sync>("classesJava$version") {
                        from(zipTree(files(downgrade).elements.map { it.single() }))
                        into(layout.buildDirectory.dir("classes/java$version"))
                    }
                }
                """,
                "crossforge", versions.get("crossforge"),
                "jvmdowngrader", versions.get("jvmdowngrader"),
                "tooling", versions.get("java.tooling"),
                "versions", Arrays.stream(downgrades).mapToObj(String::valueOf).collect(Collectors.joining(", ")),
                "libraries", project.modules().stream()
                        .map(module -> "        libraries(\"net.reiga7953:crossforge2-" + module + ":" + versions.get("crossforge") + "\")")
                        .collect(Collectors.joining("\n"))
                        + project.dependencies().values().stream()
                        .map(dependency -> "\n        libraries(files(\"" + classesOf(dependency, "build/classes/java$version") + "\"))")
                        .collect(Collectors.joining()));
    }
}
