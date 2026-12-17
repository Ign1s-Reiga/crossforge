package net.reiga7953.crossforge.generator;

import net.reiga7953.crossforge.project.Diagnostic;
import net.reiga7953.crossforge.project.DiagnosticException;
import net.reiga7953.crossforge.project.ModProject;

import java.io.IOException;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 共通コードを 1 回だけコンパイルするビルド。クラスパスに Minecraft を置かないことで、型の漏出を javac に検出させる。
 * ターゲットのビルドは複合ビルドとしてこれを参照し、同じクラスファイルを JAR に入れる。
 */
final class CommonBuild {
    static final String CLASSES = "build/classes/java/main";
    private static final Set<String> MODULES = Set.of("core", "item-data", "events", "registry", "content");

    private CommonBuild() {
    }

    static void generate(ModProject project, ToolVersions versions, String repository, GeneratedFiles files) throws IOException {
        for (String module : project.modules()) {
            if (!MODULES.contains(module)) {
                throw new DiagnosticException(Diagnostic.error("CF1002", "API モジュール '" + module + "' はありません",
                        project.at("\"" + module + "\""), "使えるモジュール: " + MODULES.stream().sorted().collect(Collectors.joining(", "))));
            }
        }
        files.write("settings.gradle.kts", Templates.fill("""
                // crossforge が生成したファイル。手で編集しない
                plugins {
                    id("org.gradle.toolchains.foojay-resolver-convention") version "{{foojay}}"
                }

                rootProject.name = "common"
                """, "foojay", versions.get("foojay")));
        files.write("build.gradle.kts", Templates.fill("""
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
                }

                tasks.withType<JavaCompile>().configureEach {
                    options.encoding = "UTF-8"
                }
                """,
                "java", versions.get("java.common"),
                "repository", Templates.kotlin(repository),
                "dependencies", project.modules().stream()
                        .map(module -> "    compileOnly(\"net.reiga7953:crossforge-" + module + ":" + versions.get("crossforge") + "\")")
                        .collect(Collectors.joining("\n"))));
    }
}
