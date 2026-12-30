package net.reiga7953.crossforge.generator;

import java.util.List;

/** NeoGradle。ModDevGradle が使えない版の NeoForge に使う。開発時の名前がそのまま実行時の名前なので、JAR の変換は無い。
 * runClient と runServer は、書かなくても NeoGradle が作る。 */
record NeoGradle() implements PlatformBuild.Toolchain {
    @Override
    public List<String> settings() {
        return List.of("neoforge");
    }

    @Override
    public String pluginRepository() {
        return "maven(\"https://maven.neoforged.net/releases\")";
    }

    @Override
    public String plugin(ToolVersions versions) {
        return "java\n    id(\"net.neoforged.gradle.userdev\") version \"" + versions.get("neogradle") + "\"";
    }

    @Override
    public String configuration(Generation gen) {
        return Templates.fill("""
                // NeoGradle の道具は Java 21 で動く。クラスファイルは、ゲームの版に合わせる
                java.toolchain.languageVersion.set(JavaLanguageVersion.of(21))
                tasks.withType<JavaCompile>().configureEach {
                    options.release = {{java}}
                }

                dependencies {
                    implementation("net.neoforged:neoforge:{{neoforge}}")
                }
                """,
                "java", gen.javaVersion(),
                "neoforge", PlatformBuild.required(gen, "neoforge"));
    }

    @Override
    public String productionJar() {
        return "tasks.jar.flatMap { it.archiveFile }";
    }

    @Override
    public String runtimeDependency(String notation) {
        return "runtimeOnly(\"" + notation + "\")";
    }
}
